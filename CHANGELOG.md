# Changelog

## Unreleased

- Preserve Message487's normal webhook behavior and use an explicit HTTPS
  endpoint for text-only notification relay mode.
- Fetch package rules and dismiss only the successfully delivered, still-active
  notification when its package requests clearance.
- Keep the same event ID when an Android notification delivery is retried.
- Optionally log selected Bluetooth links with their original timestamps and
  source models, including while offline. Notification forwarding is not required.
