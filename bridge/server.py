"""Private ARCANUM bridge. Run one instance, behind a trusted TLS proxy."""

import hmac
import os
import re
import threading
import time
from collections import deque
from dataclasses import dataclass
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
from pathlib import Path
from urllib.parse import parse_qs, urlsplit

from planner import Agenda, Failure, ask, check, decode, encode

MAX_BODY = 160 * 1024
ROUTES = {
    "/device/share": ("POST", "DELETE"),
    "/device/plan": ("GET",),
    "/device/ask": ("POST",),
    "/agenda": ("GET",),
    "/propose": ("POST",),
    "/mcp": ("POST",),
}


def secret(name):
    value = os.getenv(name)
    path = os.getenv(name + "_FILE")
    if path:
        if value is not None:
            raise ValueError("ambiguous secret")
        value = Path(path).read_text(encoding="utf-8").strip()
    return value or ""


@dataclass(frozen=True, repr=False)
class Config:
    device: str
    gpt: str
    key: str = ""
    model: str = "gpt-4.1-mini"
    host: str = ""
    mcp: bool = False

    def __post_init__(self):
        if not all(re.fullmatch(r"[a-zA-Z0-9._~-]{32,256}", value) for value in (self.device, self.gpt)):
            raise ValueError("invalid credential")
        if len({self.device, self.gpt, self.key}) != 3:
            raise ValueError("distinct credentials required")
        if not re.fullmatch(r"[!-~]*", self.key) or not re.fullmatch(r"[a-zA-Z0-9._:-]{1,150}", self.model):
            raise ValueError("invalid provider settings")
        if self.mcp and not self.host:
            raise ValueError("host required for MCP")

    @classmethod
    def load(cls):
        return cls(secret("DEVICE_TOKEN"), secret("GPT_TOKEN"), secret("OPENAI_API_KEY"),
                   os.getenv("OPENAI_MODEL", cls.model), os.getenv("BRIDGE_HOST", ""),
                   os.getenv("ENABLE_MCP") == "1")


class Limits:
    """Fixed number of bounded queues shared by all connections to this process."""

    def __init__(self):
        self.buckets = {"ask": (6, deque()), "device": (120, deque()), "gpt": (60, deque())}
        self.lock = threading.Lock()

    def charge(self, name):
        with self.lock:
            maximum, queue = self.buckets[name]
            now = time.monotonic()
            while queue and queue[0] <= now - 60:
                queue.popleft()
            check(len(queue) < maximum, 429, "rate_limit")
            queue.append(now)


class Bridge(ThreadingHTTPServer):
    request_queue_size = 16

    def __init__(self, address, config):
        self.config = config
        self.agenda = Agenda()
        self.limits = Limits()
        self.slots = threading.BoundedSemaphore(16)
        super().__init__(address, Handler)

    def service_actions(self):
        self.agenda.collect()  # Clear even when no device polls the session.

    def handle_error(self, request, client_address):
        pass  # Never print a traceback containing HTTP details.

    def process_request(self, request, client_address):
        request.settimeout(10)
        if not self.slots.acquire(blocking=False):
            self.shutdown_request(request)
            return
        try:
            super().process_request(request, client_address)
        except Exception:
            self.slots.release()
            raise

    def process_request_thread(self, request, client_address):
        try:
            super().process_request_thread(request, client_address)
        finally:
            self.slots.release()


class Handler(BaseHTTPRequestHandler):
    protocol_version = "HTTP/1.1"

    def log_message(self, *_):
        pass

    def send_error(self, code, message=None, explain=None):
        self._reply(code, {"error": "invalid_request"})

    def handle_expect_100(self):
        self.send_error(417)
        return False

    def _reply(self, status, value):
        data = b"" if value is None else encode(value)
        self.close_connection = True
        self.send_response_only(status)
        self.send_header("Content-Type", "application/json; charset=utf-8")
        self.send_header("Cache-Control", "no-store")
        self.send_header("X-Content-Type-Options", "nosniff")
        self.send_header("Content-Length", str(len(data)))
        self.send_header("Connection", "close")
        if status == 401:
            self.send_header("WWW-Authenticate", "Bearer")
        elif status == 429:
            self.send_header("Retry-After", "60")
        elif status == 405:
            self.send_header("Allow", ", ".join(ROUTES.get(self.path.split("?")[0], ())))
        self.end_headers()
        if self.command != "HEAD":
            self.wfile.write(data)

    def _body(self):
        check("Transfer-Encoding" not in self.headers and "Content-Encoding" not in self.headers)
        lengths = self.headers.get_all("Content-Length", [])
        check(len(lengths) <= 1)
        raw = lengths[0] if lengths else "0"
        check(re.fullmatch(r"[0-9]{1,10}", raw))
        size = int(raw)
        check(size <= MAX_BODY, 413, "too_large")
        if self.command != "POST":
            check(size == 0)
            return None
        check(size > 0)
        check(len(self.headers.get_all("Content-Type", [])) == 1 and
              self.headers.get_content_type() == "application/json", 415, "json_required")
        data = self.rfile.read(size)
        check(len(data) == size)
        return decode(data)

    def _handle(self):
        config = self.server.config
        check(len(self.headers.get_all("Host", [])) == 1)
        check(not config.host or self.headers["Host"].lower() == config.host.lower(), 403, "host_denied")
        check("Origin" not in self.headers, 403, "browser_denied")
        check(len(self.path) <= 512 and self.path.startswith("/") and "#" not in self.path)
        url = urlsplit(self.path)
        route = url.path
        check(route in ROUTES and (route != "/mcp" or config.mcp), 404, "not_found")
        device = route.startswith("/device/")
        token = config.device if device else config.gpt
        auth = self.headers.get_all("Authorization", [])
        check(len(auth) == 1 and auth[0].isascii(), 401, "unauthorized")
        scheme, _, supplied = auth[0].partition(" ")
        check(scheme.lower() == "bearer" and hmac.compare_digest(supplied, token), 401, "unauthorized")
        check(self.command in ROUTES[route], 405, "method_not_allowed")
        self.server.limits.charge("device" if device else "gpt")
        agenda = self.server.agenda
        if device and self.command in ("GET", "DELETE"):
            check(re.fullmatch(r"session=[a-fA-F0-9-]{36}", url.query))
            session = parse_qs(url.query)["session"][0]
            self._body()
            return agenda.fetch(session) if self.command == "GET" else agenda.revoke(session)
        check(not url.query)
        data = self._body()
        if route == "/device/share":
            return agenda.share(data)
        if route == "/device/ask":
            self.server.limits.charge("ask")
            return ask(data, config.key, config.model)
        if route == "/agenda":
            return agenda.read()
        if route == "/propose":
            return agenda.propose(data)
        from mcp_tools import dispatch
        return dispatch(agenda, data, self.headers.get("MCP-Protocol-Version"))

    def _serve(self):
        try:
            data = self._handle()
        except Failure as exc:
            self._reply(exc.status, {"error": exc.code})
        except TimeoutError:
            self._reply(408, {"error": "timeout"})
        except Exception:
            self._reply(500, {"error": "internal_error"})
        else:
            self._reply(202 if data is None else 200, data)

    do_GET = do_POST = do_DELETE = _serve


if __name__ == "__main__":
    try:
        config = Config.load()
        address = (os.getenv("BRIDGE_BIND", "127.0.0.1"), int(os.getenv("BRIDGE_PORT", "8000")))
        with Bridge(address, config) as server:
            server.serve_forever()
    except (ValueError, OSError, OverflowError):
        raise SystemExit("Configurazione o indirizzo non validi. Controlla il README del bridge.") from None
    except KeyboardInterrupt:
        pass
