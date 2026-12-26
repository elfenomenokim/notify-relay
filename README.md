<div align="center">

<img src="https://raw.githubusercontent.com/elfenomenokim/notify-relay/main/docs/logo.svg" width="96" height="96" alt="Notify Relay logo: a bell with an arrow leaving the phone">

# Notify Relay

**Send your phone's notifications to your own server, and clear them only after it has them.**

[한국어](https://github.com/elfenomenokim/notify-relay/blob/main/README.ko.md) · [Install](#install) · [First use](#first-use) · [Reference](https://github.com/elfenomenokim/notify-relay/blob/main/docs/reference.md)

[![tests](https://github.com/elfenomenokim/notify-relay/actions/workflows/tests.yml/badge.svg)](https://github.com/elfenomenokim/notify-relay/actions/workflows/tests.yml) [![license](https://img.shields.io/github/license/elfenomenokim/notify-relay)](https://github.com/elfenomenokim/notify-relay/blob/main/LICENSE)

</div>

<p align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="https://raw.githubusercontent.com/elfenomenokim/notify-relay/main/docs/screenshots/connection-dark.png">
    <img src="https://raw.githubusercontent.com/elfenomenokim/notify-relay/main/docs/screenshots/connection-light.png" width="250" alt="Connection screen with an example HTTPS webhook address and a hidden token">
  </picture>
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="https://raw.githubusercontent.com/elfenomenokim/notify-relay/main/docs/screenshots/sources-dark.png">
    <img src="https://raw.githubusercontent.com/elfenomenokim/notify-relay/main/docs/screenshots/sources-light.png" width="250" alt="Sources screen explaining that relay mode sends every notification, with Notifications on and SMS off">
  </picture>
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="https://raw.githubusercontent.com/elfenomenokim/notify-relay/main/docs/screenshots/journal-dark.png">
    <img src="https://raw.githubusercontent.com/elfenomenokim/notify-relay/main/docs/screenshots/journal-light.png" width="250" alt="Journal screen with sample events marked Accepted by webhook">
  </picture>
  <br>
  <sub>Real screens with a made-up address, token and notifications.</sub>
</p>

Notify Relay is an Android app that posts your notifications to a server you run. That server also says which apps' notifications the phone may clear once they have arrived.

Use it to:

- read a spare or car phone's notifications somewhere else;
- clear noisy notifications, but only after your server has them;
- log when your phone connects to a Bluetooth device you name.

## Why use it

- **Clears only what arrived.** If sending fails, or there is no rule for an app, its notification stays on the phone.
- **Your server decides.** Change a rule there; the phone picks it up within about 15 minutes.
- **It waits out bad networks.** Unsent events sit encrypted on the phone and are retried.
- **You can try it today.** A receiver is included: one Python file, no packages.

Only need forwarding? Use [Message487](https://github.com/andre487/AndroidMessage487), the app this is built on. [Other choices](https://github.com/elfenomenokim/notify-relay/blob/main/docs/reference.md#other-tools).

## Install

You build the app yourself. You need git, Python 3, JDK 21, the Android SDK (platform 36 and build-tools 36.0.0; `adb` is in its `platform-tools` folder), and a phone with Android 8 or later and [USB debugging](https://developer.android.com/studio/debug/dev-options) on.

```sh
git clone https://github.com/elfenomenokim/notify-relay
cd notify-relay/app
./gradlew :app:assembleDebug
adb install app/build/outputs/apk/debug/app-debug.apk
```

If Gradle cannot find the SDK, set `ANDROID_HOME` to its folder. On the phone the app is called **Message487**, the name of the app it is built on.

## First use

**1. Install it** as above.

**2. Start the receiver.** On your computer, run this from `notify-relay/app`. Keep the generated token for step 4.

```sh
cd ../examples
export RELAY_TOKEN=$(python3 -c "import secrets; print(secrets.token_urlsafe(24))")
echo $RELAY_TOKEN
python3 receiver.py
```

In PowerShell, use these instead of the last three lines:

```powershell
$env:RELAY_TOKEN = python -c "import secrets; print(secrets.token_urlsafe(24))"
echo $env:RELAY_TOKEN
python receiver.py
```

**3. Give it an HTTPS address.** For a first test, run this in another terminal with [cloudflared](https://developers.cloudflare.com/tunnel/downloads/). It prints a temporary public `https://…trycloudflare.com` address.

```sh
cloudflared tunnel --url http://127.0.0.1:8787
```

**4. Connect the app.** On **Connection**, replace the webhook URL with the HTTPS address from step 3 followed by `/webhook/notify-relay`. Enter the token without `Bearer` and leave **n8n confirmation** on. Scroll to **Test message** and tap **Save and send test event**. Check for `stored test` in the receiver terminal and **Accepted by webhook** in **Journal**.

**5. Turn it on.** From now on every notification goes to the server, one-time codes and private messages too. For the public tunnel, use a device without personal notifications. On **Sources**, switch on **Notifications**. In Android settings, open **Message487**, switch on **Allow notification access**, and confirm **Allow**. Return to the app and [post a test notification](https://github.com/elfenomenokim/notify-relay/blob/main/docs/reference.md#emulator-check). The receiver logs `stored notification` and saves it to `examples/events.jsonl`. Without a rule, it stays on the device.

**6. Let one app's notifications clear.** Find its package name in the event's `source` field and write `examples/rules.json` like `{"com.example.shop": "clear"}`. The phone checks for updated rules on the next delivery after the cached rules expire (about 15 minutes). It clears matching new notifications only after the receiver accepts them.

## Before you use it

- **It forwards every notification Android hands it,** even from apps you did not pick on Sources. Use it on your own phone, or with the owner's consent.
- **The tunnel above is for testing.** It is public, and Cloudflare can read what passes through. For daily use put your own HTTPS in front.
- **Keep "n8n confirmation" on.** With it off, any success answer counts as arrived, so a notification can be cleared although the server did not store it.
- **Android may hide or delay** some notifications.
- **This is a debug build,** signed by your computer. For long-term use [build and sign a release](https://github.com/elfenomenokim/notify-relay/blob/main/docs/reference.md#release-build).

[Receiver protocol, Bluetooth, release build and limits](https://github.com/elfenomenokim/notify-relay/blob/main/docs/reference.md) · [Privacy](https://github.com/elfenomenokim/notify-relay/blob/main/app/PRIVACY.md) · [Changes](https://github.com/elfenomenokim/notify-relay/blob/main/CHANGELOG.md) · [Contributing](https://github.com/elfenomenokim/notify-relay/blob/main/CONTRIBUTING.md)

---

If your notifications now arrive where you want them, a star helps others find the app. Something missing? [Open an issue](https://github.com/elfenomenokim/notify-relay/issues).

[MIT](https://github.com/elfenomenokim/notify-relay/blob/main/LICENSE)
