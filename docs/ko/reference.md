# Notify Relay 참고 문서

[README](https://github.com/elfenomenokim/notify-relay/blob/main/README.ko.md) · [English](https://github.com/elfenomenokim/notify-relay/blob/main/docs/reference.md)

## 동작 방식

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="https://raw.githubusercontent.com/elfenomenokim/notify-relay/main/docs/diagrams/relay-flow.ko.dark.png">
  <img src="https://raw.githubusercontent.com/elfenomenokim/notify-relay/main/docs/diagrams/relay-flow.ko.light.png" width="560" alt="알림은 수신기가 받을 때까지 암호화해 폰에 둡니다. 수신기는 한 번만 저장하고 받았다고 답합니다. 지우라는 규칙이 있으면 그 알림만 지우고, 규칙이 없거나 전송에 실패하면 남깁니다.">
</picture>

웹훅 주소가 HTTPS이고 경로가 정확히 `/webhook/notify-relay`면 릴레이 방식으로 동작합니다. **Sources**에서 고른 앱이 없어도 모든 앱의 알림을 보냅니다. 다른 주소로 연결하면 Message487처럼 고른 앱의 알림만 보내고 아무것도 지우지 않습니다.

## 수신기

두 요청 모두 같은 주소와 `Authorization: Bearer <토큰>`을 씁니다. 앱은 리디렉션을 따라가지 않습니다. [`examples/receiver.py`](https://github.com/elfenomenokim/notify-relay/blob/main/examples/receiver.py)가 둘 다 구현합니다.

- `POST`는 알림 하나를 JSON으로 보냅니다: `event_id`, `source`(패키지 이름), `source_name`, `title`, `text`, `occurred_at`, `device_id`, `device_code`, `message_type`. `event_id`로 저장하고, 저장했거나 이미 있을 때만 `{"status":"accepted","event_id":"…"}`로 답하세요. 다시 보낼 때도 ID는 같습니다.
- `GET`은 `{"version":1,"rules":{"org.example.app":"clear"}}`를 돌려줍니다. 값은 `clear` 또는 `keep`이고, 규칙이 없는 앱은 남깁니다. 폰은 약 15분이 지난 뒤 다음 전달 때 다시 묻습니다. 요청이 실패하면 아무것도 지우지 않습니다. 응답은 64KiB 이하입니다.

전달했던 바로 그 알림일 때만 지웁니다. 진행 중 알림과 묶음 요약은 보내기는 해도 지우지 않습니다. 받은 내용을 얼마나 보관할지는 수신기 쪽 책임입니다.

## 에뮬레이터에서 시험하기

알림 접근을 허용한 뒤 시험 기기에 가짜 알림을 띄우세요. 안드로이드 에뮬레이터에서는 `emulator-5554`를 해당 기기의 ADB 일련번호로 바꿔 아래 명령을 실행하면 됩니다.

```sh
adb -s emulator-5554 shell 'cmd notification post -t "Relay example" relay-first-use "Synthetic notification"'
```

수신기에 `stored notification from Shell`이 찍히고 `examples/events.jsonl`에 `source`가 `com.android.shell`인 알림이 저장됩니다. **Journal**에서는 **Accepted by webhook**으로 표시됩니다.

## 블루투스 기록

`GET` 응답의 `rules` 옆에 `"bluetooth_devices":["예시 오디오"]`를 넣습니다. 이름이 정확히 같은 기기가 연결되거나 끊기면 `{"type":"bt","event":"connected","device_name":"…","at":"…","source_device":"…","event_id":"…","device_id":"…"}`를 보냅니다. 앱은 근처 기기 권한을 요청하며 블루투스 주소는 보내지 않습니다. 마지막으로 받은 목록을 기억해 두어 오프라인에서도 대기열에 쌓입니다. 알림 전달을 꺼도 동작합니다. 예제 수신기는 이 목록을 보내지 않으니 필요하면 직접 추가하세요.

## 릴리스 빌드

릴리스 APK에는 내 서명 키가 필요합니다. `MESSAGE487_KEYSTORE_PATH`, `MESSAGE487_KEYSTORE_PASSWORD`, `MESSAGE487_KEY_ALIAS`, `MESSAGE487_KEY_PASSWORD`를 지정하고 `app/`에서 `./gradlew :app:assembleRelease`를 실행합니다. 키는 보관하세요. 다른 키로 서명한 APK는 설치된 앱을 업데이트하지 못합니다. 릴리스 빌드는 HTTPS 주소만 받습니다.

## 한계

- 예제 수신기는 TLS가 없고 이 컴퓨터에서만 접속을 받으며, 1MB까지의 글자 알림을 `events.jsonl`에 암호화하지 않고 씁니다.
- 릴레이 방식에서는 알림을 글자만 보냅니다. 이미지는 보내지 않습니다.
- 전송은 안드로이드의 백그라운드 작업으로 돌아서 늦어질 수 있습니다. 응답이 유실되면 같은 알림이 두 번 갈 수 있습니다.
- SMS 전달을 켜도 문자는 폰에서 지우지 않습니다.
- 자동 테스트는 단위 테스트를 돌리고 디버그 APK를 빌드합니다. 폰에서 실행해 보지는 않습니다.

## 다른 도구

- [Message487](https://github.com/andre487/AndroidMessage487): 이 앱의 원본입니다. 알림과 SMS를 n8n이나 웹훅으로 보내고, 아무것도 지우지 않습니다.
- [SmsForwarder](https://github.com/pppscn/SmsForwarder): SMS, 통화, 알림을 규칙에 따라 여러 서비스로 보냅니다. 문서는 주로 중국어입니다.
- [KDE Connect](https://github.com/KDE/kdeconnect-android): 같은 네트워크의 컴퓨터에서 폰 알림을 보고 답장합니다.

이 포크는 Message487 커밋 `eab80f37e9f4e968db6e67a6509ee3d5f19b856d`를 바탕으로 하며 화면, 대기열, 이름을 그대로 둡니다.
