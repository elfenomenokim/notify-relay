<div align="center">

<img src="https://raw.githubusercontent.com/elfenomenokim/notify-relay/main/docs/logo.svg" width="96" height="96" alt="A notification bell with an arrow leaving the phone">

# Notify Relay

Android notification forwarding with receiver-controlled dismissal after delivery.

[한국어](README.ko.md) · Kotlin · Android 8+

[![MIT license](https://img.shields.io/github/license/elfenomenokim/notify-relay)](LICENSE)

[Install](#install) · [Quick start](#quick-start) · [Why](#why) · [Receiver](#receiver)

</div>

<p align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="https://raw.githubusercontent.com/elfenomenokim/notify-relay/main/docs/screenshots/connection-dark.png">
    <img src="https://raw.githubusercontent.com/elfenomenokim/notify-relay/main/docs/screenshots/connection-light.png" width="270" alt="Connection screen with an example HTTPS webhook URL and a hidden token">
  </picture>
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="https://raw.githubusercontent.com/elfenomenokim/notify-relay/main/docs/screenshots/sources-dark.png">
    <img src="https://raw.githubusercontent.com/elfenomenokim/notify-relay/main/docs/screenshots/sources-light.png" width="270" alt="Sources screen with notification forwarding switched on and SMS off">
  </picture>
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="https://raw.githubusercontent.com/elfenomenokim/notify-relay/main/docs/screenshots/journal-dark.png">
    <img src="https://raw.githubusercontent.com/elfenomenokim/notify-relay/main/docs/screenshots/journal-light.png" width="270" alt="Journal screen listing three notifications accepted by the webhook">
  </picture>
</p>

<p align="center"><sub>Connection, Sources and Journal on a real device. The address, the token and the three notifications are made up; a local test receiver accepted them. The app keeps its upstream name, Message487.</sub></p>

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
   **Notifications** under Sources. This dedicated endpoint forwards all
   notification callbacks Android delivers, irrespective of the app selection
   list. It sends text only.
3. Use Connection → **Save and send test event**. Then post a harmless notification. Verify a
   `keep` notification remains visible before testing a `clear` rule.

Only use this on your own device or one whose user knowingly opts in. Use an
access-restricted receiver you control: notification titles and text can contain
private messages. Standard Android notification access, pause and revocation
controls still apply. Android can redact or withhold some notifications.
Non-clearable notifications and group summaries remain visible.

## Why

Notify Relay is a fork of [Message487](https://github.com/andre487/AndroidMessage487), not an app written from scratch. Message487 already forwards notifications to a webhook, encrypts its queue and retries. If forwarding is all you need, use the original.

Forwarding leaves every notification on the phone, so you read it twice: once where you sent it and once in the shade. Clearing it blindly is worse, because a failed delivery would then lose it. This fork lets your receiver decide per app, and the phone clears a notification only after the receiver has accepted that exact one.

| | Message487 | Notify Relay |
| --- | --- | --- |
| Forward to your webhook, encrypted queue, retries | yes | yes, unchanged |
| Clear the notification on the phone | no | per app, after an accepted delivery |
| Who sets the rule | — | your receiver, in its `GET` response |
| Receiver down or no rule | — | the notification stays |
| Bluetooth connect and disconnect log | no | optional, for device names you list |
| Other webhook URLs | your app selection | the same behaviour as Message487 |

<p align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="https://raw.githubusercontent.com/elfenomenokim/notify-relay/main/docs/diagrams/relay-flow.dark.png">
    <img src="https://raw.githubusercontent.com/elfenomenokim/notify-relay/main/docs/diagrams/relay-flow.light.png" width="560" alt="A notification arrives on your Android phone and waits there encrypted until your receiver has taken it. The receiver stores it once and answers accepted. With a clear rule only that notification is removed from the phone. Without a rule, or when sending fails, it stays.">
  </picture>
</p>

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
