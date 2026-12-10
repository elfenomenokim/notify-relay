# Contributing

## Before you start

Use an issue to discuss changes to the receiver contract or notification
selection. Report security problems privately as described in [SECURITY.md](SECURITY.md).

## Build and test

Use JDK 21, Android SDK platform 36 and build-tools 36.0.0.

```sh
cd app
./gradlew :app:testDebugUnitTest :app:assembleDebug
```

Only use a disposable test device for instrumentation. Use fake packages and
synthetic payloads in tests and examples.

## A good patch

Keep changes small. Explain how the patch affects the upstream and relay
webhook modes. For behavior changes, include a deterministic JVM check and
say what you verified on Android. Keep original copyright notices intact.
