"""What the app checks: the acknowledgement, the rules answer and the token."""
import json
import tempfile
import threading
import unittest
import urllib.error
import urllib.request
from pathlib import Path

from receiver import PATH, make_server


class ReceiverTest(unittest.TestCase):
    def setUp(self):
        self.folder = tempfile.TemporaryDirectory()
        self.addCleanup(self.folder.cleanup)
        self.server = make_server("t0ken", self.folder.name, port=0)
        threading.Thread(target=self.server.serve_forever, daemon=True).start()
        self.addCleanup(self.server.server_close)
        self.addCleanup(self.server.shutdown)

    def call(self, body=None, token="t0ken"):
        request = urllib.request.Request(
            f"http://127.0.0.1:{self.server.server_port}{PATH}",
            data=None if body is None else json.dumps(body).encode(),
            headers={"Authorization": f"Bearer {token}"},
        )
        try:
            with urllib.request.urlopen(request, timeout=5) as response:
                return response.status, json.load(response)
        except urllib.error.HTTPError as error:
            return error.code, json.load(error)

    def test_an_event_is_stored_once_and_acknowledged_each_time(self):
        event = {"event_id": "a1", "message_type": "test", "source_name": "Example"}
        for _ in range(2):
            self.assertEqual(self.call(event), (200, {"status": "accepted", "event_id": "a1"}))
        self.assertEqual(len(Path(self.folder.name, "events.jsonl").read_text().splitlines()), 1)

    def test_rules_are_empty_until_a_file_names_some(self):
        self.assertEqual(self.call(), (200, {"version": 1, "rules": {}}))
        Path(self.folder.name, "rules.json").write_text('{"com.example.shop": "clear"}')
        self.assertEqual(self.call()[1]["rules"], {"com.example.shop": "clear"})

    def test_a_wrong_token_stores_nothing(self):
        self.assertEqual(self.call({"event_id": "a2"}, token="other")[0], 401)
        self.assertFalse(Path(self.folder.name, "events.jsonl").exists())


if __name__ == "__main__":
    unittest.main()
