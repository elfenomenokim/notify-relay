# Changelog

## Unreleased

- Refresh the light and dark app screenshots and show how to verify a first notification with the example receiver.

- The Sources screen now says that relay mode sends every notification from every app. It used to say "Selected apps only", which is true only for other webhook addresses.
- Add `examples/receiver.py`, a small receiver for a first try, with tests.
- README rewritten for a first-time user in English and Korean; the receiver protocol, Bluetooth, release build and limits moved to `docs/reference.md` and `docs/ko/reference.md`.

- Preserve Message487's normal webhook behavior and use an explicit HTTPS
  endpoint for text-only notification relay mode.
- Fetch package rules and dismiss only the successfully delivered, still-active
  notification when its package requests clearance.
- Keep the same event ID when an Android notification delivery is retried.
- Optionally log selected Bluetooth links with their original timestamps and
  source models, including while offline. Notification forwarding is not required.
