<div align="center">

<img src="https://raw.githubusercontent.com/elfenomenokim/notify-relay/main/docs/logo.svg" width="96" height="96" alt="Notify Relay 로고: 폰 밖으로 화살표가 나가는 종">

# Notify Relay

**폰 알림을 내 서버로 보내고, 서버가 받은 것만 폰에서 지웁니다.**

[English](https://github.com/elfenomenokim/notify-relay/blob/main/README.md) · [설치](#설치) · [처음 쓰기](#처음-쓰기) · [참고 문서](https://github.com/elfenomenokim/notify-relay/blob/main/docs/ko/reference.md)

[![tests](https://github.com/elfenomenokim/notify-relay/actions/workflows/tests.yml/badge.svg)](https://github.com/elfenomenokim/notify-relay/actions/workflows/tests.yml) [![license](https://img.shields.io/github/license/elfenomenokim/notify-relay)](https://github.com/elfenomenokim/notify-relay/blob/main/LICENSE)

</div>

<p align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="https://raw.githubusercontent.com/elfenomenokim/notify-relay/main/docs/screenshots/connection-dark.png">
    <img src="https://raw.githubusercontent.com/elfenomenokim/notify-relay/main/docs/screenshots/connection-light.png" width="250" alt="예시 HTTPS 웹훅 주소와 가려진 토큰이 있는 Connection 화면">
  </picture>
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="https://raw.githubusercontent.com/elfenomenokim/notify-relay/main/docs/screenshots/sources-dark.png">
    <img src="https://raw.githubusercontent.com/elfenomenokim/notify-relay/main/docs/screenshots/sources-light.png" width="250" alt="릴레이 방식에서는 모든 알림을 보낸다는 안내가 있는 Sources 화면. 알림은 켜고 SMS는 끈 상태">
  </picture>
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="https://raw.githubusercontent.com/elfenomenokim/notify-relay/main/docs/screenshots/journal-dark.png">
    <img src="https://raw.githubusercontent.com/elfenomenokim/notify-relay/main/docs/screenshots/journal-light.png" width="250" alt="시험 알림과 테스트 이벤트에 Accepted by webhook이 표시된 Journal 화면">
  </picture>
  <br>
  <sub>실제 화면입니다. 주소, 토큰, 알림은 지어낸 것입니다.</sub>
</p>

Notify Relay는 폰에 온 알림을 내가 운영하는 서버로 보내는 안드로이드 앱입니다. 어떤 앱의 알림을 지워도 되는지는 서버가 정하고, 폰은 서버가 받은 뒤에만 지웁니다.

이럴 때 씁니다.

- 서랍 속 공기계나 차에 둔 폰의 알림을 다른 곳에서 보고 싶을 때
- 쌓이는 알림을 지우되, 서버에 남은 것만 지우고 싶을 때
- 정해 둔 블루투스 기기에 폰이 연결된 시각을 기록할 때

## 왜 쓰나

- **서버가 받은 알림만 지웁니다.** 전송에 실패했거나 그 앱의 규칙이 없으면 알림은 폰에 그대로 남습니다.
- **규칙은 서버에서 바꿉니다.** 폰을 만지지 않아도 15분쯤 안에 반영됩니다.
- **통신이 끊기면 보관했다가 다시 보냅니다.** 못 보낸 알림은 암호화해 폰에 둡니다.
- **바로 시험할 수 있습니다.** 패키지 설치가 필요 없는 파이썬 파일 하나짜리 수신기가 들어 있습니다.

전달만 필요하면 이 앱의 바탕인 [Message487](https://github.com/andre487/AndroidMessage487)을 쓰세요. [다른 선택지](https://github.com/elfenomenokim/notify-relay/blob/main/docs/ko/reference.md#다른-도구)도 있습니다.

## 설치

앱은 직접 빌드합니다. git, Python 3, JDK 21, Android SDK(platform 36, build-tools 36.0.0. `adb`는 SDK의 `platform-tools` 폴더에 있습니다), 그리고 [USB 디버깅](https://developer.android.com/studio/debug/dev-options)을 켠 안드로이드 8 이상 폰이 필요합니다.

```sh
git clone https://github.com/elfenomenokim/notify-relay
cd notify-relay/app
./gradlew :app:assembleDebug
adb install app/build/outputs/apk/debug/app-debug.apk
```

Gradle이 SDK를 못 찾으면 `ANDROID_HOME`에 SDK 폴더를 지정하세요. 폰에는 원본 앱의 이름인 **Message487**로 표시됩니다.

## 처음 쓰기

**1. 위처럼 설치합니다.**

**2. 수신기를 켭니다.** 컴퓨터의 `notify-relay/app` 폴더에서 아래 명령을 실행하세요. 화면에 나온 토큰은 4단계에서 씁니다.

```sh
cd ../examples
export RELAY_TOKEN=$(python3 -c "import secrets; print(secrets.token_urlsafe(24))")
echo $RELAY_TOKEN
python3 receiver.py
```

PowerShell에서는 마지막 세 줄 대신 이렇게 실행합니다.

```powershell
$env:RELAY_TOKEN = python -c "import secrets; print(secrets.token_urlsafe(24))"
echo $env:RELAY_TOKEN
python receiver.py
```

**3. HTTPS 주소를 만듭니다.** 시험용으로는 [cloudflared](https://developers.cloudflare.com/tunnel/downloads/)를 다른 터미널에서 실행하면 됩니다. 잠깐 쓰는 공개 주소 `https://…trycloudflare.com`이 나옵니다.

```sh
cloudflared tunnel --url http://127.0.0.1:8787
```

**4. 앱을 연결합니다.** **Connection**에서 기존 웹훅 주소를 지우고 3단계의 HTTPS 주소 뒤에 `/webhook/notify-relay`를 붙여 넣으세요. 토큰 앞에 `Bearer`는 붙이지 말고, **n8n confirmation**은 켜 둡니다. 아래로 내려 **Test message**의 **Save and send test event**를 누르세요. 수신기에 `stored test`가 찍히고 **Journal**에 **Accepted by webhook**이 뜨면 연결된 겁니다.

**5. 전달을 켭니다.** 이때부터 인증번호와 개인 메시지를 포함한 모든 알림이 서버로 갑니다. 공개 터널로 시험할 때는 개인 알림이 없는 기기를 쓰세요. **Sources**에서 **Notifications**를 켭니다. 안드로이드 설정에서 **Message487**을 열고 **알림 접근 허용**을 켠 뒤 **허용**을 누르세요. 앱으로 돌아와 [시험 알림을 띄우세요](https://github.com/elfenomenokim/notify-relay/blob/main/docs/ko/reference.md#에뮬레이터에서-시험하기). 수신기에 `stored notification`이 찍히고 `examples/events.jsonl`에 알림이 저장됩니다. 규칙이 없으면 기기의 알림은 그대로 남습니다.

**6. 앱 하나를 지우도록 정합니다.** 저장된 알림의 `source`가 앱의 패키지 이름입니다. `examples/rules.json`에 `{"com.example.shop": "clear"}`처럼 적으세요. 폰은 기존 규칙을 약 15분 동안 쓰고 그 뒤 처음 알림을 보낼 때 새 규칙을 확인합니다. 규칙에 맞는 새 알림은 수신기가 받았다고 답한 뒤에만 지웁니다.

## 알아 둘 것

- **안드로이드가 앱에 건네는 알림은 모두 보냅니다.** Sources에서 고르지 않은 앱의 알림까지 갑니다. 내 폰이나 주인이 동의한 폰에서만 쓰세요.
- **위의 터널은 시험용입니다.** 누구나 접근할 수 있는 주소이고, 지나가는 내용을 Cloudflare가 볼 수 있습니다. 계속 쓰려면 직접 관리하는 HTTPS 주소를 쓰세요.
- **"n8n confirmation"은 켜 두세요.** 끄면 서버가 저장하지 않았어도 성공 응답만으로 알림을 지울 수 있습니다.
- **안드로이드가 일부 알림을 가리거나 늦출 수 있습니다.**
- **이 방법은 디버그 빌드입니다.** 오래 쓰려면 [릴리스 빌드에 서명](https://github.com/elfenomenokim/notify-relay/blob/main/docs/ko/reference.md#릴리스-빌드)하세요.

[수신기 규약, 블루투스, 릴리스 빌드, 한계](https://github.com/elfenomenokim/notify-relay/blob/main/docs/ko/reference.md) · [개인정보 처리(영문)](https://github.com/elfenomenokim/notify-relay/blob/main/app/PRIVACY.md) · [변경 내역](https://github.com/elfenomenokim/notify-relay/blob/main/CHANGELOG.md) · [기여하기](https://github.com/elfenomenokim/notify-relay/blob/main/CONTRIBUTING.md)

---

원하는 곳에서 알림을 받게 됐다면 별을 눌러 주세요. 다른 사람이 찾는 데 도움이 됩니다. 아쉬운 점은 [이슈로 알려 주세요](https://github.com/elfenomenokim/notify-relay/issues).

[MIT](https://github.com/elfenomenokim/notify-relay/blob/main/LICENSE)
