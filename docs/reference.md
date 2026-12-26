# Notify Relay reference

[README](https://github.com/elfenomenokim/notify-relay/blob/main/README.md) · [한국어](https://github.com/elfenomenokim/notify-relay/blob/main/docs/ko/reference.md)

## How it works

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="https://raw.githubusercontent.com/elfenomenokim/notify-relay/main/docs/diagrams/relay-flow.dark.png">
  <img src="https://raw.githubusercontent.com/elfenomenokim/notify-relay/main/docs/diagrams/relay-flow.light.png" width="560" alt="A notification waits encrypted on the phone until your receiver has taken it. The receiver stores it once and answers accepted. With a clear rule only that notification is removed. Without a rule, or when sending fails, it stays.">
</picture>

Relay mode requires an HTTPS webhook whose path is exactly `/webhook/notify-relay`. It forwards notifications from every app, even with nothing selected on **Sources**. Any other address behaves as in Message487: it forwards the apps you select and clears nothing.

## Receiver

Both requests use the same address and `Authorization: Bearer <token>`. The app does not follow redirects. [`examples/receiver.py`](https://github.com/elfenomenokim/notify-relay/blob/main/examples/receiver.py) implements both.

- `POST` carries one event as JSON: `event_id`, `source` (the package name), `source_name`, `title`, `text`, `occurred_at`, `device_id`, `device_code`, `message_type`. Store it by `event_id` and answer `{"status":"accepted","event_id":"…"}` only when it is stored, or already was. A retry uses the same ID.
- `GET` returns `{"version":1,"rules":{"org.example.app":"clear"}}`. Values are `clear` or `keep`; an app with no rule is kept. The phone asks again after about 15 minutes, when it next delivers; if the request fails, nothing is cleared. The answer is at most 64 KiB.

A notification is cleared only if it is still the same one that was delivered. Ongoing notifications and group summaries are forwarded but never cleared. Your receiver is responsible for how long it keeps what it stores.

## Emulator check

After granting notification access, post a made-up notification on your test device. On an Android emulator, replace `emulator-5554` with its ADB serial and run:

```sh
adb -s emulator-5554 shell 'cmd notification post -t "Relay example" relay-first-use "Synthetic notification"'
```

The example receiver logs `stored notification from Shell`, and `examples/events.jsonl` gets a notification with `source` set to `com.android.shell`. In **Journal** it appears as **Accepted by webhook**.

## Bluetooth log

Add `"bluetooth_devices":["Example stereo"]` to the `GET` answer, next to `rules`. Connecting or disconnecting a device with exactly that name sends `{"type":"bt","event":"connected","device_name":"…","at":"…","source_device":"…","event_id":"…","device_id":"…"}`. The app asks for the Nearby devices permission and never sends the Bluetooth address. The last list received is kept, so events queue while offline. It works with notification forwarding off. The example receiver does not send this list; add it to your own.

## Release build

A release APK needs your own signing key, given through `MESSAGE487_KEYSTORE_PATH`, `MESSAGE487_KEYSTORE_PASSWORD`, `MESSAGE487_KEY_ALIAS` and `MESSAGE487_KEY_PASSWORD`, then `./gradlew :app:assembleRelease` in `app/`. Keep the key: an APK signed with another key cannot update an installed one. A release build accepts HTTPS addresses only.

## Limits

- The included receiver has no TLS, listens on this computer only, takes text events up to 1 MB and writes them unencrypted to `events.jsonl`.
- In relay mode notifications go as text only, without images.
- Delivery runs in Android's background scheduler and can be delayed. A lost answer can deliver an event twice.
- SMS forwarding, if you switch it on, is never cleared from the phone.
- The automated tests run the app's unit tests and build the debug APK. They do not run on a phone.

## Other tools

- [Message487](https://github.com/andre487/AndroidMessage487): the app this is a fork of. Forwards notifications and SMS to n8n or a webhook. It clears nothing.
- [SmsForwarder](https://github.com/pppscn/SmsForwarder): forwards SMS, calls and notifications by rules to many services. Documented mainly in Chinese.
- [KDE Connect](https://github.com/KDE/kdeconnect-android): shows and answers phone notifications on a computer on your network.

This fork is based on Message487 commit `eab80f37e9f4e968db6e67a6509ee3d5f19b856d` and keeps its screens, queue and name.
