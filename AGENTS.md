# Notify Relay

## Set up for a user

1. Check `java -version` reports JDK 21 and the SDK contains platform 36 and
   build-tools 36.0.0. Use the wrapper from `app/`.
2. Run `./gradlew :app:testDebugUnitTest :app:assembleDebug` there. The APK is
   `app/build/outputs/apk/debug/app-debug.apk` relative to the Gradle root.
3. Install on the intended Android device. Its user must permit notification
   access. Never disable Android's notification redaction or protections.
4. Have the user configure their own HTTPS receiver in Connection and enable
   notification forwarding. Send a synthetic test; verify an accepted ACK.
5. If it fails, check the URL path, TLS trust and token before phone permissions.
   Verify with synthetic packages and messages, never real content.

## Working in the repo

`app/` is the Gradle root; the Android module is `app/app/`.
Keep this fork's Kotlin changes separate from UI and upstream branding.
Run JVM tests through the wrapper. Only run instrumentation on a disposable
test device because upstream's harness can reset app data.
Use the upstream MIT copyright and license with redistributions.

Do not commit runtime output, APKs, tokens, signing files, addresses or
any notification payload. A successful POST alone never activates a keep rule.
