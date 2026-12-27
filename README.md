<div align="center">

# 📺 Samsung Home

### 삼성 TV 느낌의 스틱 홈 화면 — Android TV Launcher

샤오미 TV 스틱을 꽂은 삼성 TV에, **처음부터 그 TV의 것이었던 듯한** 가벼운 홈

![버전: 1.0](docs/images/badges/version.svg)
![플랫폼: Android TV 11](docs/images/badges/platform.svg)
![테스트: 8 passed](docs/images/badges/tests.svg)
![저장소: public](docs/images/badges/repository.svg)

![Kotlin: 2.1](docs/images/badges/kotlin.svg)
![Android View: Android View](docs/images/badges/ui.svg)
![Gradle: 8.14](docs/images/badges/gradle.svg)
![라이브러리: 0](docs/images/badges/libraries.svg)
![APK: 8.2MB](docs/images/badges/apk.svg)

<img src="docs/images/home.jpg" alt="Samsung Home 홈 화면" width="92%">

<sub>샤오미 TV 스틱 4K에서 찍은 화면입니다.</sub>

</div>

---

## 📌 한눈에 보기

| | |
|---|---|
| **무엇인가요** | 샤오미 TV 스틱 4K(Android 11)의 기본 홈을 대신하는 런처입니다. |
| **왜 만들었나요** | 원래 홈은 무겁고 복잡했습니다. 삼성 TV(UN32N4020)에 꽂아 쓰는 만큼, TV와 어울리는 홈이 필요했습니다. |
| **무엇이 다른가요** | 큰 시계, 자주 쓰는 앱 한 줄, 상단 메뉴가 전부입니다. **광고와 추천이 없습니다.** |
| **얼마나 가볍나요** | 메모리 약 **50MB**. 원래 홈은 같은 스틱에서 약 263MB를 썼습니다. |

> **Samsung, Xiaomi의 공식 앱이 아닙니다.** 특정 스틱 한 대에 맞춘 비상업 개인 프로젝트입니다. 화면은 1920×1080 기준으로 배치했습니다.

---

## 🖼️ 화면 둘러보기

<table>
<tr>
<td width="50%"><b>홈</b><br>시계, 인사말, 날씨, 자주 쓰는 앱 최대 9개<br><img src="docs/images/home.jpg" alt="홈 화면"></td>
<td width="50%"><b>모든 앱</b><br>길게 누르면 홈에 추가하거나 뺌<br><img src="docs/images/all-apps.jpg" alt="모든 앱"></td>
</tr>
</table>

---

## ✨ 주요 기능

### 🧭 한눈에 들어오는 배치
- **앱 한 줄**: 자주 쓰는 앱을 9개까지 놓습니다. 수가 적으면 가운데로 모입니다.
- **상단 메뉴**: 화면 보호기 · 홈 · 모든 앱 · Wi-Fi · 설정. 글자 없이 아이콘만 두었습니다.
- **모든 앱**: 설치하거나 지운 앱이 바로 반영됩니다. 설정과 겹치는 항목은 숨깁니다.

### 🎨 앱마다 맞춘 아이콘
- 자주 쓰는 앱 16개는 아이콘을 **같은 모양의 둥근 사각형**으로 새로 맞췄습니다.
- 그 밖의 앱은 원래 아이콘을 같은 모양으로 다듬어 함께 놓아도 어색하지 않습니다.

### 🌗 하루를 따라가는 배경
네 장의 배경은 **셰이더로 직접 그린 것**입니다([design/wall.html](design/wall.html)). 시간이 바뀌면 2.5초 동안 부드럽게 넘어갑니다.

<img src="docs/images/light.jpg" alt="아침, 낮, 저녁, 밤 배경" width="80%">

### 🏔️ 시간과 날씨를 따라가는 화면 보호기
산 뒤로 시계가 걸린 호수 풍경입니다. 해 뜨는 시각과 지는 시각, 지금 날씨에 맞춰 **열 가지 장면**으로 바뀝니다.

<img src="docs/images/lake-night.jpg" alt="밤의 호수 화면 보호기" width="80%">

- 구름과 물안개가 흐르고, 물결이 일고, 별이 반짝이고, 눈과 비가 내립니다. 달은 **그날의 실제 모양**입니다.
- 풍경은 사진이 아니라 [design/lake.html](design/lake.html)의 셰이더로 그린 것입니다. 미리 구워 두고, 스틱은 움직이는 부분만 그립니다.

<img src="docs/images/lake-scenes.jpg" alt="새벽, 낮, 노을, 흐림, 눈, 비 장면" width="80%">

<sub>스틱에서 장면을 하나씩 지정해 찍었습니다. 그래서 시계와 날씨 글자는 장면과 다릅니다.</sub>

### 🔌 TV 전원을 따라 쉬는 스틱
HDMI-CEC가 없는 TV에서는 리모컨의 전원 단추가 TV만 끄고 켭니다. 그래서 이 런처는 **HDMI의 복사 방지 연결(HDCP)** 이 끊기고 이어지는 것을 보고 TV가 꺼지고 켜진 것을 압니다.

- TV를 끄면 약 10초 뒤 재생을 멈추고 검은 화면으로 쉽니다. 쉬는 동안 소리를 내는 앱이 있으면 다시 멈춥니다. TV를 켜면 홈 화면이 나옵니다.
- 스틱이 실제로 잠드는 것은 아니어서, TV가 꺼져 있는 동안에도 전기를 조금 씁니다.
- HDCP를 쓰지 않는 TV에서는 아무 일도 하지 않습니다.

### 👋 시간에 맞는 인사말과 날씨
- 시간대 7개와 주말 문장이 있고, 같은 문장을 연달아 쓰지 않습니다. [greetings.json](app/src/main/assets/greetings.json)에서 이름과 문장을 바꿀 수 있습니다.
- 날씨는 30분에 한 번만 새로 받고, 3시간이 넘은 값은 보여 주지 않습니다.

---

## 🪶 가벼움

실제 스틱에서 잰 값입니다.

| 항목 | 결과 |
|---|---|
| 메모리 | 약 50MB (원래 홈 약 263MB) |
| 앱 줄과 메뉴 이동 | 끊김이 거의 없음 |
| 모든 앱 여닫기 | 프레임의 약 7%가 늦음 |
| 화면 보호기 | 초당 30장, 눈과 비 장면에서 각각 4초 동안 늦은 프레임 0 |
| 화면 보호기 메모리 | 켜져 있을 때 약 60MB, 닫으면 0 |

| 방법 | 효과 |
|---|---|
| 배경의 어두운 부분까지 **한 장으로 미리 구움** | 실시간 흐림 효과가 없음 |
| 그림을 **GPU 메모리**에 바로 올림 | 애니메이션 중에 그림을 옮기지 않음 |
| 앱 목록, 배경, 날씨를 **따로 읽음** | 느린 것이 화면을 붙잡지 않음 |
| 화면 보호기를 **다른 프로세스**로 나눔 | 닫으면 그림이 메모리에 남지 않음 |
| 모든 앱 화면을 **미리 채워 둠** | 여는 순간 기다리지 않음 |

---

## 🏗️ 구조

```mermaid
flowchart LR
    A["📦 설치된 앱"] --> M
    G["👋 greetings.json"] --> M
    W["🌤️ Open-Meteo<br/>30분마다"] --> K["Weather.kt"] --> M
    L["Logic.kt<br/>시간대 · 날씨 코드 · 앱 순서"] --> M["MainActivity.kt<br/>홈 화면 · 모든 앱"]
    M --> V["Views.kt<br/>시계 · 아이콘 · 메뉴 단추"]
    K --> D["Lake.kt<br/>화면 보호기"]
    L --> D
    S["assets/lake<br/>구운 풍경 · 셰이더"] --> D
```

| 파일 | 내용 |
|---|---|
| [`MainActivity.kt`](app/src/main/java/dev/home/samsungtv/MainActivity.kt) | 화면 배치, 배경, 앱 줄, 모든 앱 |
| [`Views.kt`](app/src/main/java/dev/home/samsungtv/Views.kt) | 시계, 앱 아이콘, 메뉴 단추 |
| [`Lake.kt`](app/src/main/java/dev/home/samsungtv/Lake.kt) | 화면 보호기 |
| [`Rest.kt`](app/src/main/java/dev/home/samsungtv/Rest.kt) | TV 전원 감지, 쉬는 동안의 검은 화면 |
| [`Weather.kt`](app/src/main/java/dev/home/samsungtv/Weather.kt) | 날씨 받기와 보관 |
| [`Logic.kt`](app/src/main/java/dev/home/samsungtv/Logic.kt) | 인사말, 시간대, 날씨 코드, 앱 순서, 화면 보호기 장면, 달 모양, TV 전원 판단 (테스트 대상) |
| [`design/`](design) | 배경과 호수 풍경을 그리는 셰이더 |

---

## 🚀 설치

### 요구 사항
- JDK 17 이상, Android SDK 36
- Android TV 11 이상이고 **ADB 디버깅을 켠** 스틱이나 TV

### 빌드와 테스트

```bash
./gradlew :app:testDebugUnitTest :app:assembleRelease
```

### 스틱에 설치

```bash
adb connect <스틱 주소>:5555
```

```bash
adb install -r app/build/outputs/apk/release/app-release.apk
```

설치만 하면 앱 목록의 **Samsung Home**에서 열어 볼 수 있습니다. 원래 홈은 그대로입니다.

날씨를 보려면 대략적인 위치 권한이 필요합니다. 없으면 날씨만 빠집니다.

```bash
adb shell pm grant dev.home.samsungtv android.permission.ACCESS_COARSE_LOCATION
```

화면 보호기를 이 호수로 바꿉니다. 켜지는 시간과 잠드는 시간은 바뀌지 않습니다. 바꾸기 전에 첫 명령으로 원래 값을 적어 두면 되돌릴 수 있습니다.

```bash
adb shell settings get secure screensaver_components
```

```bash
adb shell settings put secure screensaver_components dev.home.samsungtv/.LakeDream
```

TV가 꺼졌을 때 다른 앱 위에 검은 화면을 띄우려면 이 권한이 필요합니다.

```bash
adb shell cmd appops set dev.home.samsungtv SYSTEM_ALERT_WINDOW allow
```

스틱이 스스로 잠들면 전원 단추로 깨울 수 없으므로, 자동 잠자기를 끕니다. 첫 명령으로 원래 값을 적어 두면 되돌릴 수 있습니다.

```bash
adb shell settings get secure sleep_timeout
```

```bash
adb shell settings put secure sleep_timeout -1
```

<details>
<summary><b>기본 홈으로 바꾸기와 되돌리기</b></summary>

<br>

> 이 스틱은 Google 홈을 항상 우선하므로, Google 홈을 꺼야 홈 단추가 이 런처를 엽니다. 시스템 업데이트 뒤에는 Google 홈이 다시 켜질 수 있습니다.

**바꾸기**

```bash
adb shell cmd package set-home-activity dev.home.samsungtv/.MainActivity
```

```bash
adb shell pm disable-user --user 0 com.google.android.tvlauncher
```

**되돌리기**

```bash
adb shell pm enable com.google.android.tvlauncher
```

```bash
adb shell cmd package set-home-activity com.google.android.tvlauncher/.MainActivity
```

</details>

---

## 🔒 개인정보

- 인터넷은 **날씨에만** 씁니다. 위치는 **약 10km 단위로 줄여** Open-Meteo에만 보냅니다.
- 권한은 인터넷, 연결 상태, 대략적인 위치, 그리고 TV 전원을 따라 쉬는 데 필요한 세 가지(백그라운드 실행, 화면 켜기, 다른 앱 위에 표시)뿐입니다. 사용 기록을 모으거나 보내지 않습니다.

**아직 확인하지 않은 것**: 스틱에서 본 아침·낮·저녁 배경.

---

## 🙏 출처

| 항목 | 출처 |
|---|---|
| 글꼴 | [SUIT](docs/OFL-SUIT.txt) (SIL OFL 1.1) |
| 날씨 | [Open-Meteo](https://open-meteo.com/) (CC BY 4.0) |

Samsung과 각 앱의 이름·로고는 해당 회사의 상표입니다. 이 프로젝트는 개인이 만든 것으로 Samsung, Xiaomi, Google과 관계가 없습니다.

소스 코드에는 별도의 라이선스를 두지 않았습니다. 글꼴은 위 라이선스를 따릅니다.

---

<div align="center">
<sub>Samsung Home · Xiaomi TV Stick 4K × Samsung UN32N4020 · 형제 프로젝트: <a href="https://github.com/Gnho-UOU/kef-edition-launcher">KEF Edition</a></sub>
</div>
