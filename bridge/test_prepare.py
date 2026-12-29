from pathlib import Path
import json
import shutil
import tempfile
import unittest

from prepare import prepare


class PrivateSetupTest(unittest.TestCase):
    def test_setup_offline_is_private_and_never_replaces_tokens(self):
        with tempfile.TemporaryDirectory() as folder:
            root = Path(folder)
            shutil.copy(Path(__file__).with_name("openapi.json"), root)
            dest = prepare("prova.example.invalid", root)
            self.assertEqual(0, dest.stat().st_mode & 0o077)
            device, gpt = ((dest / name).read_text() for name in ("device", "gpt"))
            self.assertNotEqual(device, gpt)
            schema = (dest / "azioni.json").read_text()
            self.assertEqual("https://prova.example.invalid", json.loads(schema)["servers"][0]["url"])
            for token in (device, gpt):
                self.assertRegex(token, "^[a-zA-Z0-9_-]{43}$")
                self.assertNotIn(token, schema)
            with self.assertRaises(FileExistsError):
                prepare("altro.example.invalid", root)
            self.assertEqual(device, (dest / "device").read_text())

    def test_rejects_credentials_paths_and_bad_hosts(self):
        with tempfile.TemporaryDirectory() as folder:
            root = Path(folder)
            for invalid in ("https://altro.test", "nome:token@host.it", "localhost", "a.it\nX=1",
                            "a.b:443", "127.0.0.1", "host.test/x", "-uno.it", "uno..it"):
                with self.assertRaises(ValueError):
                    prepare(invalid, root)
            self.assertFalse((root / "secrets").exists())
