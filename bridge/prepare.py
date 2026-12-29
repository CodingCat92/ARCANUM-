"""Prepare one private bridge locally. Never deploy or contact external services."""
from pathlib import Path
import json
import os
import re
import secrets
import sys
import tempfile


def prepare(host: str, root: Path) -> Path:
    labels = host.split(".")
    if len(host) > 253 or len(labels) < 2 or not labels[-1].isalpha() or not all(
        re.fullmatch(r"[a-z0-9](?:[a-z0-9-]{0,61}[a-z0-9])?", label)
        for label in labels
    ):
        raise ValueError("Indica il dominio DNS in minuscolo, senza https, percorso o porta.")
    dest = root / "secrets"
    if dest.exists():
        raise FileExistsError("Configurazione già presente. Le credenziali esistenti sono state conservate.")
    schema = json.loads((root / "openapi.json").read_text(encoding="utf-8"))
    schema["servers"][0]["url"] = "https://" + host
    # 0700 on the host. Mount only the two individual read-only files for UID 65532.
    with tempfile.TemporaryDirectory(dir=root) as folder:
        staging = Path(folder) / "secrets"
        staging.mkdir(mode=0o700)
        for name in ("device", "gpt"):
            path = staging / name
            path.write_text(secrets.token_urlsafe(32), encoding="ascii")
            path.chmod(0o444)
        (staging / "bridge.env").write_text("BRIDGE_HOST=" + host + "\n", encoding="ascii")
        (staging / "azioni.json").write_text(
            json.dumps(schema, ensure_ascii=False, indent=2) + "\n", encoding="utf-8"
        )
        os.rename(staging, dest)
    return dest


if __name__ == "__main__":
    if len(sys.argv) != 2:
        raise SystemExit("Uso: python3 prepare.py dominio-del-servizio")
    try:
        prepare(sys.argv[1], Path(__file__).resolve().parent)
    except (ValueError, FileExistsError) as error:
        raise SystemExit(str(error)) from None
    print("Configurazione creata nella cartella privata secrets. Nessun servizio avviato.")
    print("Segui il README. Importa solo azioni.json. Conserva device e gpt separatamente.")
