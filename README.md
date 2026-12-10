<div align="center">

# Notify Relay

Android notification forwarding with receiver-controlled dismissal after delivery.

[한국어](README.ko.md) · Kotlin · Android 8+

[![MIT license](https://img.shields.io/github/license/elfenomenokim/notify-relay)](LICENSE)

[Install](#install) · [Quick start](#quick-start) · [Receiver](#receiver)

</div>

Notify Relay is an unofficial fork of [Message487](https://github.com/andre487/AndroidMessage487), based on commit
`eab80f37e9f4e968db6e67a6509ee3d5f19b856d`. It keeps Message487's UI and
retry queue. Ordinary webhook URLs keep the original forwarding settings.

## Install

Use JDK 21, Android SDK platform 36 and build-tools 36.0.0.

```sh
cd app
./gradlew :app:assembleDebug
adb install app/build/outputs/apk/debug/app-debug.apk
```

Build and sign your own release APK for long-term use. APKs signed by someone
else do not replace an existing installation without the original signing key.

## Quick start

1. Set the existing Connection screen's URL to your own **HTTPS**
   `/webhook/notify-relay` endpoint and set its bearer token.
2. Save, grant Android's Notification access when prompted, and turn on
   Notification forwarding under Sources. This dedicated endpoint forwards all
   notification callbacks Android delivers, irrespective of the app selection
   list. It sends text only.
3. Use Connection → Send test. Then post a harmless notification. Verify a
   `keep` notification remains visible before testing a `clear` rule.

Only use this on your own device or one whose user knowingly opts in. Use an
access-restricted receiver you control: notification titles and text can contain
private messages. Standard Android notification access, pause and revocation
controls still apply. Android can redact or withhold some notifications.
Non-clearable notifications and group summaries remain visible.

## Receiver

Use the same endpoint and bearer token for both requests:

- `POST /webhook/notify-relay` consumes Message487's JSON (including
  `source`, `title`, `text`, `occurred_at` and `event_id`).
  Persist by `event_id` and return `{"status":"accepted","event_id":"…"}`
  only on successful storage or an already stored ID.
- `GET /webhook/notify-relay` returns
  `{"version":1,"rules":{"org.example.app":"clear"}}`. Missing rules and failed
  refreshes mean keep. The in-memory cache refreshes within the next WorkManager
  interval (nominally 15 minutes), or when needed on delivery. Once a matching
  notification is successfully delivered, only that posted instance is a
  dismissal candidate. No usable rule or failed delivery means no dismissal.

### Optional Bluetooth state logging

Add an optional `"bluetooth_devices":["Example stereo"]` field to the GET
response, alongside `rules`. Exact names match ACL connect/disconnect events.
Grant Android's Nearby Devices permission when prompted. A missing or empty
list disables Bluetooth capture; the last successful list for this receiver
is cached so events can be queued even without a network connection.
Notification forwarding and SMS can both stay off on a Bluetooth-only device.

Bluetooth POSTs use `type: "bt"`, `event: "connected" | "disconnected"`,
`device_name`, `at` (original UTC timestamp), and `source_device` (Android model),
plus `event_id` and `device_id`. They use the same ACK and encrypted retry queue
as notifications. The app never sends the Bluetooth address.

The queued copy remains encrypted on the phone until successful delivery. The
receiver is responsible for its own storage and retention.

## Development

Run `cd app && ./gradlew :app:testDebugUnitTest :app:assembleDebug`. See
[CONTRIBUTING.md](CONTRIBUTING.md). The upstream MIT terms and copyright
notice are in [LICENSE](LICENSE).
