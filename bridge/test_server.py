"""Loopback HTTP tests only. No credentials, account or external connection required."""

import contextlib
import http.client
import io
import json
import os
import threading
import unittest
from concurrent.futures import ThreadPoolExecutor
from pathlib import Path
from unittest.mock import patch

from planner import MAX_PLAN, MAX_PROMPT, MAX_RESPONSE, TTL, Agenda, Failure, encode
from server import MAX_BODY, Bridge, Config

DEVICE = "d" * 40
GPT = "g" * 40
API = "fake_test_key"
HOST = "bridge.example.invalid"
SID = "00000000-0000-4000-8000-000000000001"
OTHER = "00000000-0000-4000-8000-000000000002"
SHARE = {"session": SID, "prompt": "Proponi un piano JSON per l’attività di prova."}
CHANGES = [{"op": "new", "kind": "TASK", "title": "Attività", "date": "2027-01-03", "time": "15:00"},
           {"op": "edit", "id": "T1", "time": "18:00"},
           {"op": "move", "id": "T2", "occurrence": "2027-01-01", "date": "2027-01-03"}]


def proposal(changes=CHANGES, session=SID):
    return {"session": session, "plan": encode({"session": session, "changes": changes}).decode()}


def response(plan):
    return encode({"status": "completed", "output": [
        {"type": "message", "role": "assistant", "content": [{"type": "output_text", "text": plan}]}
    ]})


class BridgeTest(unittest.TestCase):
    def setUp(self):
        self.config = Config(DEVICE, GPT, API, "fake-model", HOST, True)
        self.server = Bridge(("127.0.0.1", 0), self.config)
        self.now = 30.0
        self.server.agenda = Agenda(lambda: self.now)
        self.thread = threading.Thread(target=self.server.serve_forever, args=(.01,), daemon=True)
        self.thread.start()
        self.addCleanup(self.server.server_close)
        self.addCleanup(self.thread.join, 2)
        self.addCleanup(self.server.shutdown)
        # Disallow a real outbound connection in every test.
        mock = patch("planner.http.client.HTTPSConnection")
        self.https = mock.start()
        self.addCleanup(mock.stop)

    def call(self, method, path, token, body=None, status=200, **extra):
        headers = {"Host": HOST, "Content-Type": "application/json; charset=utf-8"}
        if token:
            headers["Authorization"] = "Bearer " + token
        headers.update(extra)
        if body is not None and not isinstance(body, bytes):
            body = encode(body)
        conn = http.client.HTTPConnection(*self.server.server_address, timeout=3)
        try:
            conn.request(method, path, body=body, headers=headers)
            result = conn.getresponse()
            self.assertEqual(status, result.status)
            self.assertEqual("no-store", result.getheader("Cache-Control"))
            data = result.read()
            return json.loads(data) if data else None
        finally:
            conn.close()

    def share(self):
        self.assertEqual({"ok": True}, self.call("POST", "/device/share", DEVICE, SHARE))

    def test_share_propose_fetch_and_revoke(self):
        self.share()
        self.assertEqual(SHARE, self.call("GET", "/agenda", GPT))
        get = "/device/plan?session=" + SID
        self.assertEqual({"plan": None}, self.call("GET", get, DEVICE))
        for _ in range(2):
            self.assertEqual({"ok": True}, self.call("POST", "/propose", GPT, proposal()))
        self.call("POST", "/propose", GPT, proposal(CHANGES[:1]), 409)
        self.assertEqual(proposal()["plan"], self.call("GET", get, DEVICE)["plan"])
        for _ in range(2):
            self.call("DELETE", "/device/share?session=" + SID, DEVICE)
        self.call("GET", get, DEVICE, status=404)
        self.call("GET", "/agenda", GPT, status=404)
        self.call("POST", "/propose", GPT, proposal(), 404)
        self.https.assert_not_called()

    def test_expiry_runs_in_idle_server_and_retry_does_not_extend_it(self):
        self.share()
        self.now += TTL - 1
        self.share()
        self.assertEqual(SHARE, self.call("GET", "/agenda", GPT))
        self.now += 1
        self.server.service_actions()
        self.assertIsNone(self.server.agenda.prompt)
        self.call("GET", "/agenda", GPT, status=404)
        self.call("POST", "/propose", GPT, proposal(), 404)

    def test_stale_session_cannot_write_or_revoke_new_slot(self):
        self.share()
        self.call("POST", "/device/share", DEVICE, dict(SHARE, prompt="Diverso"), 409)
        current = dict(SHARE, session=OTHER)
        self.call("POST", "/device/share", DEVICE, current)
        self.call("DELETE", "/device/share?session=" + SID, DEVICE)
        self.call("POST", "/propose", GPT, proposal(), 404)
        self.call("POST", "/propose", GPT, dict(proposal(), session=OTHER), 400)
        self.assertEqual(current, self.call("GET", "/agenda", GPT))

    def test_concurrent_proposals_cannot_overwrite_one_another(self):
        self.share()

        def submit(data):
            try:
                self.server.agenda.propose(data)
                return 200
            except Failure as exc:
                return exc.status

        with ThreadPoolExecutor(2) as pool:
            outcomes = pool.map(submit, [proposal(), proposal(CHANGES[:1])])
        self.assertEqual([200, 409], sorted(outcomes))

    def test_distinct_tokens_no_browser_no_logs(self):
        errors = io.StringIO()
        with contextlib.redirect_stderr(errors):
            self.share()
            for bad in (None, DEVICE, API):
                self.call("GET", "/agenda", bad, status=401)
            self.call("POST", "/device/share", GPT, SHARE, 401)
            self.call("POST", "/device/ask", GPT, SHARE, 401)
            self.call("GET", "/device/plan?session=" + SID, GPT, status=401)
            self.call("POST", "/propose", DEVICE, proposal(), 401)
            self.call("GET", "/agenda", GPT, status=403, Origin="https://example.invalid")
            self.call("GET", "/agenda", GPT, status=403, Host="other.example.invalid")
            self.call("DELETE", "/agenda", GPT, status=405)
            self.call("GET", "/agenda?session=" + SID, GPT, status=400)
        self.assertEqual("", errors.getvalue())
        self.https.assert_not_called()

    def test_limits_and_strict_decoding(self):
        for body in (b'{"session":1,"session":2}', b'{"a":NaN}', b'[]', bytes([255]),
                     dict(SHARE, session=SID.replace("-4000-", "-3000-")), dict(SHARE, model="other")):
            self.call("POST", "/device/share", DEVICE, body, 400)
        self.call("POST", "/device/share", DEVICE, SHARE, 415, **{"Content-Type": "text/plain"})
        self.call("POST", "/device/share", DEVICE, b"x" * (MAX_BODY + 1), 413)
        self.call("POST", "/device/share", DEVICE, dict(SHARE, prompt="è" * (MAX_PROMPT // 2 + 1)), 413)
        self.call("POST", "/device/share", DEVICE, dict(SHARE, prompt="è" * (MAX_PROMPT // 2)))
        self.call("POST", "/propose", GPT, dict(proposal(), plan="è" * (MAX_PLAN // 2 + 1)), 413)

    def test_rejects_malformed_or_unauthorized_changes(self):
        self.share()
        for bad in ({"op": "delete", "id": "T1"}, {"op": "edit", "id": "T1", "kind": "TASK"},
                    {"op": "new", "kind": "TASK", "title": "X", "grace": True},
                    {"op": "edit", "id": "T1", "priority": 4}, {"op": "edit", "id": "T0", "title": "X"},
                    dict(CHANGES[0], date="2027-02-29"), dict(CHANGES[1], time="25:00"),
                    dict(CHANGES[2], binding=True), {"op": "move", "date": "2027-01-03", "id": "T1"}):
            self.call("POST", "/propose", GPT, proposal([bad]), 400)
        self.call("POST", "/propose", GPT, proposal([CHANGES[0]] * 21), 400)
        self.call("POST", "/propose", GPT, dict(proposal(), plan={"session": SID, "changes": []}), 400)
        self.assertIsNone(self.server.agenda.plan)

    def test_android_plan_constraints_and_utf16_lengths(self):
        self.share()
        habit = dict(CHANGES[0], kind="HABIT", title="📚" * 75, goal=1_000_000, unit="pagine",
                     binding=True, grace=1440, reminders=[0, 1, 20, 60, 10_080], project="x" * 100)
        event = dict(CHANGES[0], kind="EVENT", duration=1440)
        for bad in (dict(habit, goal=1_000_001), dict(habit, grace=1441), dict(habit, binding=False),
                    dict(habit, reminders=[10_081]), dict(habit, reminders=[0] * 6), dict(habit, duration=5),
                    dict(habit, title="📚" * 76), dict(habit, title="a\u202eb"), dict(habit, unit="u" * 41),
                    dict(event, duration=0), dict(event, duration=1441), dict(event, goal=1),
                    dict(event, project="x" * 101), dict(CHANGES[1], id="T31"),
                    {"op": "new", "kind": "HABIT", "title": "X"}):
            self.call("POST", "/propose", GPT, proposal([bad]), 400)
        self.call("POST", "/propose", GPT, proposal([CHANGES[1], dict(CHANGES[2], id="T1")]), 400)
        self.call("POST", "/propose", GPT, proposal([habit, event, dict(CHANGES[1], id="T30")]))

    def test_direct_ask_is_ephemeral_and_uses_server_config(self):
        provider = self.https.return_value
        result = provider.getresponse.return_value
        result.status = 200
        result.read.return_value = response(proposal()["plan"])
        actual = self.call("POST", "/device/ask", DEVICE, SHARE)
        self.assertEqual({"plan": proposal()["plan"]}, actual)
        self.https.assert_called_once_with("api.openai.com", timeout=40)
        req = provider.request.call_args
        self.assertEqual(("POST", "/v1/responses"), req.args)
        self.assertEqual("Bearer " + API, req.kwargs["headers"]["Authorization"])
        body = json.loads(req.kwargs["body"])
        self.assertFalse(body["store"])
        self.assertEqual(self.config.model, body["model"])
        self.assertEqual(SHARE["prompt"], body["input"])
        self.assertNotIn("tools", body)
        self.assertIsNone(self.server.agenda.session)
        provider.close.assert_called_once()

    def test_provider_errors_are_redacted_and_output_is_validated(self):
        provider = self.https.return_value
        result = provider.getresponse.return_value
        for code in (302, 401, 429, 500):
            result.status = code
            result.read.return_value = SHARE["prompt"].encode()
            error = self.call("POST", "/device/ask", DEVICE, SHARE, 429 if code == 429 else 502)
            self.assertNotIn(SHARE["prompt"], str(error))
        result.status = 200
        for raw in (response(proposal(session=OTHER)["plan"]), b"x" * (MAX_RESPONSE + 1)):
            result.read.return_value = raw
            self.call("POST", "/device/ask", DEVICE, SHARE, 502)
        self.call("POST", "/device/ask", DEVICE, SHARE, 429)
        self.assertEqual(6, provider.request.call_count)

    def test_no_provider_key_or_timeout(self):
        self.server.config = Config(DEVICE, GPT)
        self.call("POST", "/device/ask", DEVICE, SHARE, 503)
        self.https.assert_not_called()
        self.server.config = self.config
        self.https.return_value.request.side_effect = TimeoutError()
        self.call("POST", "/device/ask", DEVICE, SHARE, 504)

    def test_configuration_rejects_reuse_or_weak_tokens(self):
        for args in [(GPT, GPT), ("short", GPT), (DEVICE, GPT, GPT), ("", GPT)]:
            with self.assertRaises(ValueError):
                Config(*args)
        with patch.dict(os.environ, {"DEVICE_TOKEN": DEVICE, "GPT_TOKEN": GPT}, clear=True):
            self.assertFalse(Config.load().mcp)

    def test_provider_refusal_is_never_an_action(self):
        reply = self.https.return_value.getresponse.return_value
        reply.status = 200
        reply.read.return_value = encode({"status": "completed", "output": [
            {"type": "message", "role": "assistant", "content": [{"type": "refusal", "refusal": "test"}]}
        ]})
        self.assertEqual({"error": "invalid_provider_output"},
                         self.call("POST", "/device/ask", DEVICE, SHARE, 502))
        self.assertIsNone(self.server.agenda.plan)

    def test_gpt_rate_limit_does_not_prevent_device_revocation(self):
        self.share()
        for _ in range(60):
            self.call("GET", "/agenda", GPT)
        self.call("GET", "/agenda", GPT, status=429)
        self.call("DELETE", "/device/share?session=" + SID, DEVICE)
        self.assertIsNone(self.server.agenda.prompt)

    def test_mcp_notifications_cannot_deposit_a_proposal(self):
        self.share()
        message = {"jsonrpc": "2.0", "method": "tools/call",
                   "params": {"name": "propose_plan", "arguments": proposal()}}
        self.call("POST", "/mcp", GPT, message, 202)
        self.call("POST", "/mcp", GPT, dict(message, id=1), 400,
                  **{"MCP-Protocol-Version": "unsupported"})
        self.assertIsNone(self.server.agenda.plan)

    def test_mcp_tools_use_the_same_agenda_and_authentication(self):
        self.share()

        def rpc(method, params=None, status=200, token=GPT):
            return self.call("POST", "/mcp", token,
                             {"id": 1, "jsonrpc": "2.0", "method": method, "params": params or {}}, status)

        rpc("initialize", token=DEVICE, status=401)
        self.assertIn("tools", rpc("initialize")["result"]["capabilities"])
        self.call("POST", "/mcp", GPT, {"jsonrpc": "2.0", "method": "notifications/initialized"}, 202)
        self.assertEqual(2, len(rpc("tools/list")["result"]["tools"]))
        read = rpc("tools/call", {"name": "read_agenda"})["result"]
        self.assertEqual(SHARE, json.loads(read["content"][0]["text"]))
        propose = rpc("tools/call", {"name": "propose_plan", "arguments": proposal()})["result"]
        self.assertFalse(propose["isError"])
        self.assertEqual(proposal()["plan"], self.server.agenda.fetch(SID)["plan"])
        self.assertIn("error", rpc("tools/call", {"name": "delete"}))
        self.server.config = Config(DEVICE, GPT)
        rpc("initialize", status=404)

    def test_openapi_only_exposes_gpt_operations(self):
        schema = json.loads(Path(__file__).with_name("openapi.json").read_text(encoding="utf-8"))
        self.assertEqual("3.1.0", schema["openapi"])
        self.assertEqual({"/agenda", "/propose"}, set(schema["paths"]))
        self.assertTrue(schema["paths"]["/propose"]["post"]["x-openai-isConsequential"])
        example = schema["components"]["schemas"]["Proposal"]["properties"]["plan"]["example"]
        self.share()
        self.call("POST", "/propose", GPT, {"session": SID, "plan": example})


if __name__ == "__main__":
    unittest.main()
