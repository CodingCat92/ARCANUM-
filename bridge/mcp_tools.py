"""Optional stateless Streamable HTTP adapter. No subscriptions, SSE or arbitrary tools."""

from planner import Failure, check, encode

VERSIONS = ("2025-11-25", "2025-06-18", "2025-03-26")
TOOLS = [
    {
        "name": "read_agenda",
        "description": "Legge la sessione condivisa dal dispositivo e le istruzioni per la proposta.",
        "inputSchema": {"type": "object", "properties": {}, "additionalProperties": False},
        "annotations": {"readOnlyHint": True, "openWorldHint": False},
    },
    {
        "name": "propose_plan",
        "description": "Conferma una proposta per la sessione letta. Il dispositivo deciderà se applicarla.",
        "inputSchema": {
            "type": "object", "additionalProperties": False, "required": ["session", "plan"],
            "properties": {
                "session": {"type": "string", "format": "uuid"},
                "plan": {"type": "string", "maxLength": 16000,
                         "description": "Una stringa JSON con la stessa session e al massimo 20 changes."},
            },
        },
        "annotations": {"readOnlyHint": False, "destructiveHint": False,
                        "idempotentHint": True, "openWorldHint": False},
    },
]


def dispatch(agenda, message, version):
    check(version is None or version in VERSIONS)
    request_id = message.get("id")
    reply = {"jsonrpc": "2.0", "id": request_id if type(request_id) in (str, int) else None}

    def error(code, detail):
        return {**reply, "error": {"code": code, "message": detail}}

    method = message.get("method")
    if message.get("jsonrpc") != "2.0" or not isinstance(method, str):
        return error(-32600, "Invalid Request")
    if "id" not in message:
        # Never execute calls embedded in notifications.
        return None
    if reply["id"] is None:
        return error(-32600, "Invalid Request")
    params = message.get("params", {})
    if not isinstance(params, dict):
        return error(-32602, "Invalid params")
    if method == "initialize":
        requested = params.get("protocolVersion")
        value = {"protocolVersion": requested if requested in VERSIONS else VERSIONS[0],
                 "serverInfo": {"name": "arcanum", "version": "0.3.0"},
                 "capabilities": {"tools": {"listChanged": False}}}
    elif method == "ping":
        value = {}
    elif method == "tools/list":
        value = {"tools": TOOLS}
    elif method == "tools/call":
        args = params.get("arguments", {})
        name = params.get("name")
        if not isinstance(args, dict) or name not in ("read_agenda", "propose_plan"):
            return error(-32602, "Invalid params")
        try:
            if name == "read_agenda":
                check(not args)
                data = agenda.read()
            else:
                data = agenda.propose(args)
            value = {"content": [{"type": "text", "text": encode(data).decode()}], "isError": False}
        except Failure as exc:
            value = {"content": [{"type": "text", "text": exc.code}], "isError": True}
    else:
        return error(-32601, "Method not found")
    return {**reply, "result": value}
