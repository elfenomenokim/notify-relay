#!/usr/bin/env python3
"""A small Notify Relay receiver: store each event once and tell the app it arrived.

    RELAY_TOKEN=your-token python3 receiver.py

It listens on 127.0.0.1:8787 without TLS. The app needs HTTPS, so put a reverse proxy or a tunnel
in front of it. Events go to events.jsonl; the rules the app asks for come from rules.json, if you
write one, for example {"com.example.shop": "clear"}. Without it every notification stays on the phone.
"""

import hmac
import json
import os
import sys
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
from pathlib import Path
from threading import Lock

PATH = "/webhook/notify-relay"
MAX_BODY = 1_000_000


def make_server(token, folder=".", port=8787):
    events, rules = Path(folder, "events.jsonl"), Path(folder, "rules.json")
    seen, lock = set(), Lock()
    if events.exists():
        seen.update(json.loads(line)["event_id"] for line in events.read_text(encoding="utf-8").splitlines() if line)

    class Handler(BaseHTTPRequestHandler):
        def reply(self, status, body):
            data = json.dumps(body).encode()
            self.send_response(status)
            self.send_header("Content-Type", "application/json")
            self.send_header("Content-Length", str(len(data)))
            self.end_headers()
            self.wfile.write(data)

        def refused(self):
            sent = self.headers.get("Authorization", "").encode()
            if self.path != PATH:
                self.reply(404, {"error": "not found"})
            elif not hmac.compare_digest(sent, f"Bearer {token}".encode()):
                self.reply(401, {"error": "wrong token"})
            else:
                return False
            return True

        def do_GET(self):
            if self.refused():
                return
            try:
                chosen = json.loads(rules.read_text(encoding="utf-8")) if rules.exists() else {}
            except ValueError:
                return self.reply(500, {"error": "rules.json is not valid JSON"})
            self.reply(200, {"version": 1, "rules": chosen})

        def do_POST(self):
            if self.refused():
                return
            length = int(self.headers.get("Content-Length") or 0)
            if not 0 < length <= MAX_BODY:
                return self.reply(413, {"error": "body size"})
            try:
                event = json.loads(self.rfile.read(length))
                event_id = event["event_id"]
                if not isinstance(event_id, str):
                    raise ValueError
            except (ValueError, TypeError, KeyError):
                return self.reply(400, {"error": "no event_id"})
            with lock:
                if event_id not in seen:
                    with events.open("a", encoding="utf-8") as out:
                        out.write(json.dumps(event, ensure_ascii=False) + "\n")
                    seen.add(event_id)
                    print("stored", event.get("message_type") or event.get("type"), "from", event.get("source_name") or event.get("device_name"), flush=True)
            self.reply(200, {"status": "accepted", "event_id": event_id})

        def log_message(self, *args):
            pass

    return ThreadingHTTPServer(("127.0.0.1", port), Handler)


if __name__ == "__main__":
    secret = os.environ.get("RELAY_TOKEN", "")
    if not secret:
        sys.exit("Set RELAY_TOKEN to the token you type into the app.")
    server = make_server(secret)
    print(f"Listening on http://127.0.0.1:8787{PATH}", flush=True)
    try:
        server.serve_forever()
    except KeyboardInterrupt:
        pass
