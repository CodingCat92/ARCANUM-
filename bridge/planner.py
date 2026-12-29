"""One private ARCANUM agenda, kept in memory only. Python standard library."""

import http.client
import json
import re
import threading
import time
from datetime import date

TTL = 30 * 60
MAX_PROMPT = 24_000
MAX_PLAN = 16_000
MAX_RESPONSE = 256 * 1024
SESSION = re.compile(r"[0-9a-f]{8}-[0-9a-f]{4}-4[0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}", re.I)
FIELDS = {
    "title", "date", "time", "duration", "repeat", "goal", "unit", "priority",
    "reminders", "binding", "grace", "project",
}


class Failure(Exception):
    def __init__(self, status, code):
        super().__init__(code)
        self.status = status
        self.code = code


def check(ok, status=400, code="invalid_request"):
    if not ok:
        raise Failure(status, code)


def encode(value):
    return json.dumps(value, ensure_ascii=False, allow_nan=False, separators=(",", ":")).encode("utf-8")


def _unique(items):
    result = {}
    for key, value in items:
        check(key not in result)
        result[key] = value
    return result


def _invalid_constant(_):
    raise Failure(400, "invalid_json")


def decode(raw):
    try:
        value = json.loads(raw.decode("utf-8"), object_pairs_hook=_unique, parse_constant=_invalid_constant)
        check(isinstance(value, dict))
        encode(value)  # Reject unpaired Unicode surrogates and infinite numbers.
        return value
    except (ValueError, RecursionError):
        raise Failure(400, "invalid_json") from None


def session_id(value):
    check(isinstance(value, str) and SESSION.fullmatch(value))
    return value


def text(value, maximum):
    check(isinstance(value, str) and value.strip())
    check(len(value.encode("utf-8")) <= maximum, 413, "too_large")
    return value


def request_fields(data):
    check(set(data) == {"session", "prompt"})
    return session_id(data["session"]), text(data["prompt"], MAX_PROMPT)


def _day(value):
    check(isinstance(value, str) and re.fullmatch(r"[0-9]{4}-[0-9]{2}-[0-9]{2}", value))
    try:
        date.fromisoformat(value)
    except ValueError:
        raise Failure(400, "invalid_date") from None


def _integer(value, low, high):
    check(type(value) is int and low <= value <= high)


def _label(value, limit, blank=False):
    check(isinstance(value, str))
    label = value.strip()
    # Kotlin String.length counts UTF-16 code units.
    check((blank or label) and len(label.encode("utf-16-le")) <= 2 * limit)
    check(not re.search(r"[\x00-\x1f\x7f-\x9f\u202a-\u202e\u2066-\u2069]", label))


def _change(change, seen):
    check(isinstance(change, dict))
    op = change.get("op")
    check(op in ("new", "edit", "move"))
    if op == "new":
        check(set(change) <= FIELDS | {"op", "kind"} and {"title", "date"} <= set(change))
        kind = change.get("kind")
        check(kind in ("TASK", "HABIT", "EVENT"))
        check(kind == "HABIT" or not {"goal", "unit"}.intersection(change))
        check(kind == "EVENT" or "duration" not in change)
        check("time" in change or not (change.get("binding") or change.get("reminders")))
    else:
        ref = change.get("id")
        check(isinstance(ref, str) and re.fullmatch(r"T(?:[1-9]|[12][0-9]|30)", ref))
        check(ref not in seen)
        seen.add(ref)
        if op == "move":
            check(set(change) == {"op", "id", "occurrence", "date"})
            _day(change["occurrence"])
            _day(change["date"])
            return
        check(set(change) <= FIELDS | {"op", "id"} and len(change) > 2)
    if "date" in change:
        _day(change["date"])
    if "time" in change:
        clock = change["time"]
        check(isinstance(clock, str) and re.fullmatch(r"(?:[01][0-9]|2[0-3]):[0-5][0-9]", clock))
    for field, limit in (("project", 100), ("title", 150), ("unit", 40)):
        if field in change:
            _label(change[field], limit, blank=field == "project")
    if "repeat" in change:
        check(change["repeat"] in ("NONE", "DAILY", "WEEKLY", "MONTHLY"))
    if "binding" in change:
        check(type(change["binding"]) is bool)
    for field, low, high in (("duration", 1, 1440), ("grace", 0, 1440),
                             ("goal", 1, 1_000_000), ("priority", 0, 3)):
        if field in change:
            _integer(change[field], low, high)
    check(not change.get("grace") or change.get("binding", op == "edit"))
    if "reminders" in change:
        check(isinstance(change["reminders"], list) and len(change["reminders"]) <= 5)
        for minutes in change["reminders"]:
            _integer(minutes, 0, 10_080)


def validated_plan(session, raw):
    plan = decode(text(raw, MAX_PLAN).encode("utf-8"))
    check(set(plan) == {"session", "changes"} and plan["session"] == session)
    changes = plan["changes"]
    check(isinstance(changes, list) and len(changes) <= 20)
    seen = set()
    for item in changes:
        _change(item, seen)
    compact = encode(plan).decode("utf-8")
    check(compact.count("{") + compact.count("[") <= 100)
    return compact


class Agenda:
    """A single expiring slot. Never extend its lifetime on reads or retries."""

    def __init__(self, clock=time.monotonic):
        self.clock = clock
        self.lock = threading.Lock()
        self._clear()

    def _clear(self):
        self.session = self.prompt = self.plan = None
        self.expires = 0

    def _expire(self):
        if self.session and self.clock() >= self.expires:
            self._clear()

    def collect(self):
        with self.lock:
            self._expire()

    def share(self, data):
        session, prompt = request_fields(data)
        with self.lock:
            self._expire()
            if session == self.session:
                check(self.prompt == prompt, 409, "active_session")
            else:
                self.session, self.prompt, self.plan = session, prompt, None
                self.expires = self.clock() + TTL
        return {"ok": True}

    def read(self):
        with self.lock:
            self._expire()
            check(self.session is not None, 404, "inactive_session")
            return {"session": self.session, "prompt": self.prompt}

    def propose(self, data):
        check(set(data) == {"session", "plan"})
        session = session_id(data["session"])
        plan = validated_plan(session, data["plan"])
        with self.lock:
            self._expire()
            check(self.session == session, 404, "inactive_session")
            check(self.plan is None or self.plan == plan, 409, "already_proposed")
            self.plan = plan
        return {"ok": True}

    def fetch(self, session):
        with self.lock:
            self._expire()
            check(self.session == session_id(session), 404, "inactive_session")
            return {"plan": self.plan}

    def revoke(self, session):
        with self.lock:
            self._expire()
            if self.session == session_id(session):
                self._clear()
        return {"ok": True}


def ask(data, key, model):
    """Direct mode is independent of the shared slot. No tools or custom URLs."""
    session, prompt = request_fields(data)
    check(key, 503, "provider_not_configured")
    content = encode({
        "model": model, "store": False, "input": prompt,
        "max_output_tokens": 6_000, "text": {"format": {"type": "json_object"}},
    })
    conn = http.client.HTTPSConnection("api.openai.com", timeout=40)
    try:
        conn.request("POST", "/v1/responses", body=content, headers={
            "Content-Type": "application/json", "Authorization": "Bearer " + key,
        })
        result = conn.getresponse()
        if result.status == 429:
            raise Failure(429, "provider_busy")
        check(result.status == 200, 502, "provider_error")
        raw = result.read(MAX_RESPONSE + 1)
        check(len(raw) <= MAX_RESPONSE, 502, "provider_error")
    except TimeoutError:
        raise Failure(504, "provider_timeout") from None
    except (OSError, http.client.HTTPException):
        raise Failure(502, "provider_error") from None
    finally:
        conn.close()
    try:
        response = decode(raw)
        check(response["status"] == "completed")
        messages = [obj for obj in response["output"] if obj["type"] == "message"]
        check(len(messages) == 1 and messages[0]["role"] == "assistant")
        parts = messages[0]["content"]
        check(len(parts) == 1 and parts[0]["type"] == "output_text")
        return {"plan": validated_plan(session, parts[0]["text"])}
    except (Failure, KeyError, TypeError, IndexError):
        raise Failure(502, "invalid_provider_output") from None
