<div align="center">

<img src="https://raw.githubusercontent.com/elfenomenokim/notify-relay/main/docs/logo.svg" width="96" height="96" alt="폰 밖으로 화살표가 나가는 알림 종 아이콘">

# Notify Relay

안드로이드 알림을 전달하고, 전달에 성공한 알림 중 지정한 앱의 알림만 지웁니다.

[English](README.md) · Kotlin · Android 8+

[![MIT 라이선스](https://img.shields.io/github/license/elfenomenokim/notify-relay)](LICENSE)

[설치](#설치) · [설정](#설정) · [왜 필요한가](#왜-필요한가) · [수신기](#수신기)

</div>

<p align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="https://raw.githubusercontent.com/elfenomenokim/notify-relay/main/docs/screenshots/connection-dark.png">
    <img src="https://raw.githubusercontent.com/elfenomenokim/notify-relay/main/docs/screenshots/connection-light.png" width="270" alt="예시 HTTPS 웹훅 주소와 가려진 토큰이 있는 Connection 화면">
  </picture>
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="https://raw.githubusercontent.com/elfenomenokim/notify-relay/main/docs/screenshots/sources-dark.png">
    <img src="https://raw.githubusercontent.com/elfenomenokim/notify-relay/main/docs/screenshots/sources-light.png" width="270" alt="알림 전달은 켜고 SMS는 끈 Sources 화면">
  </picture>
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="https://raw.githubusercontent.com/elfenomenokim/notify-relay/main/docs/screenshots/journal-dark.png">
    <img src="https://raw.githubusercontent.com/elfenomenokim/notify-relay/main/docs/screenshots/journal-light.png" width="270" alt="웹훅이 받은 알림 세 건을 보여 주는 Journal 화면">
  </picture>
</p>

<p align="center"><sub>실제 기기에서 찍은 Connection, Sources, Journal 화면입니다. 주소와 토큰, 알림 세 건은 모두 예시이고 로컬 테스트 수신기가 받았습니다. 앱 이름은 원작 그대로 Message487로 표시됩니다.</sub></p>

[Message487](https://github.com/andre487/AndroidMessage487)의 비공식 포크입니다. 화면과 재전송 대기열은 그대로 사용합니다.
기존 웹훅 주소를 쓰면 원래 전달 설정도 바뀌지 않습니다.

## 설치

JDK 21, Android SDK 플랫폼 36, build-tools 36.0.0이 필요합니다.

```sh
cd app
./gradlew :app:assembleDebug
adb install app/build/outputs/apk/debug/app-debug.apk
```

계속 사용할 앱이라면 릴리스 APK를 직접 서명하세요. 이미 설치한 앱을
업데이트할 때는 같은 서명 키가 필요합니다.

## 설정

1. Connection 화면에서 직접 관리하는 HTTPS 주소를 입력하세요. 경로는
   `/webhook/notify-relay`이며, 수신기의 토큰도 함께 입력합니다.
2. 저장한 다음 안드로이드의 알림 접근을 허용하고 Sources에서 **Notifications**를
   켭니다. 이 전용 경로는 앱 선택 목록과 관계없이 안드로이드에서 전달받은
   모든 알림의 텍스트를 보냅니다.
3. Connection의 **Save and send test event**로 연결을 확인하세요. 무해한 알림으로
   `keep`과 `clear`를 각각 확인하세요.

알림에는 사적인 메시지가 포함될 수 있습니다. 본인 기기나 사용자가 동의한
기기에서만 쓰고, 수신기는 허용된 사람만 접근할 수 있게 두세요. 안드로이드가
내용을 가리거나 전달하지 않는 알림은 앱이 가져오지 못합니다. 시스템이
지우지 못하게 한 알림과 그룹 요약 알림은 그대로 남습니다.

## 왜 필요한가

Notify Relay는 처음부터 새로 만든 앱이 아니라 [Message487](https://github.com/andre487/AndroidMessage487)을 포크한 앱입니다. 알림을 웹훅으로 보내고, 대기열을 암호화하고, 실패하면 다시 보내는 기능은 원작에 이미 있습니다. 전달만 필요하면 원작을 쓰세요.

전달만 하면 알림이 폰에도 그대로 남아 같은 내용을 두 번 보게 됩니다. 그렇다고 무조건 지우면 전달에 실패했을 때 알림을 잃습니다. 이 포크에서는 앱별로 지울지 말지를 수신기가 정하고, 폰은 수신기가 받았다고 답한 바로 그 알림만 지웁니다.

| | Message487 | Notify Relay |
| --- | --- | --- |
| 웹훅 전달, 암호화 대기열, 재전송 | 있음 | 원작 그대로 |
| 폰의 알림 지우기 | 없음 | 전달에 성공한 뒤 앱별로 |
| 규칙을 정하는 곳 | — | 수신기의 `GET` 응답 |
| 수신기가 멈췄거나 규칙이 없을 때 | — | 알림을 그대로 둠 |
| 블루투스 연결·해제 기록 | 없음 | 선택 사항, 지정한 기기 이름만 |
| 다른 웹훅 주소를 쓸 때 | 앱 선택 목록대로 | Message487과 같음 |

<p align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="https://raw.githubusercontent.com/elfenomenokim/notify-relay/main/docs/diagrams/relay-flow.ko.dark.png">
    <img src="https://raw.githubusercontent.com/elfenomenokim/notify-relay/main/docs/diagrams/relay-flow.ko.light.png" width="560" alt="안드로이드 폰에 온 알림은 수신기가 받을 때까지 폰에서 암호화해 대기합니다. 수신기는 한 번만 저장하고 accepted로 답합니다. 규칙이 clear면 폰에서 그 알림 하나만 지우고, 규칙이 없거나 전송에 실패하면 그대로 둡니다.">
  </picture>
</p>

## 수신기

같은 주소와 토큰으로 POST와 GET을 받습니다.

- POST: `source`, `title`, `text`, `occurred_at`, `event_id`를 읽습니다.
  저장에 성공했거나 같은 ID가 이미 있을 때만
  `{"status":"accepted","event_id":"…"}`를 반환합니다.
- GET: `{"version":1,"rules":{"org.example.app":"clear"}}`처럼 돌려줍니다.
  규칙이 없거나 새로 받아오지 못했으면 알림을 지우지 않습니다.
  갱신 주기는 약 15분이고, 전달에 성공한 경우에만 해당 알림을 지웁니다.

### 블루투스 연결 기록

GET 응답에 `"bluetooth_devices":["Example stereo"]`를 추가하면 이름이 정확히
일치하는 기기의 연결·해제를 기록합니다. 안드로이드가 묻는 경우 주변 기기
접근을 허용하세요. 목록이 없거나 비어 있으면 블루투스 기록은 꺼집니다.
연결이 끊겨도 마지막으로 받은 목록을 사용하며, 인터넷이 돌아오면 연결 당시
시각을 담아 전송합니다. 이 기능만 쓸 기기에서는 알림과 SMS 전달을 꺼 두면
됩니다. 블루투스 주소는 보내지 않습니다.

테스트는 `cd app && ./gradlew :app:testDebugUnitTest`로 실행합니다.
원작의 저작권과 MIT 라이선스는 [LICENSE](LICENSE)에 있습니다.
