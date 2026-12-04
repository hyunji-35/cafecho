# ☕ Cafecho

> **카공족을 위한 IoT 센서 기반 실시간 카페 소음 지도 앱**
> ESP32 마이크 센서로 측정한 소음을 Firebase로 모아, 카페별 실시간 소음과 요일·시간대별 평균 소음을 지도 위에 보여 주는 Android 앱

| 기간 | 유형 | 팀 | 담당 |
| --- | --- | --- | --- |
| 2026.03 ~ 2026.06 | 캡스톤디자인 (DX 추진방법론) 팀 프로젝트 | 4명 (QuadH) | 백엔드 (하드웨어, Firebase, 집계 서버) |

<br>

## 📌 프로젝트 소개

카페에서 공부하는 학생들은 조용한 카페를 찾고 싶어도 **카페의 소음 정보를 얻을 방법 자체가 없습니다.**
리뷰에서 소음 이야기를 일일이 찾아야 하고, 직접 가 봤다가 시끄러우면 다른 카페로 다시 옮겨야 합니다.

Cafecho는 센서로 직접 측정한 dB 데이터를 바탕으로, 방문 전에 **"지금 조용한 곳"** 과 **"언제 조용한 곳"** 을 확인할 수 있게 합니다.

<br>

## 🛠 주요 기능

| 기능 | 설명 |
| --- | --- |
| 소음 단계 안내 | 앱 시작 시 색상별 소음 기준(조용·보통·시끄러움)을 안내하고 3초 뒤 지도로 이동 |
| 지도에서 카페 찾기 | 카페를 지도 마커로 표시하고, 카페명과 실시간 dB를 함께 표시 |
| 신호등 색상 | 🟢 조용함(45dB 미만) · 🟠 보통(45~55dB) · 🔴 시끄러움(55dB 이상) |
| 현재 소음 확인 | 마커를 누르면 하단 시트에 카페명, 주소, 실시간 소음, 상태 안내 문구 표시 |
| 요일별 평균 소음 | 월\~일 탭을 고르면 09\~21시 시간대별 평균 소음을 막대그래프로 표시 |

### 📱 앱 화면

| 소음 단계 안내 | 지도 메인 | 카페 상세 · 요일별 그래프 |
| :---: | :---: | :---: |
| <img src="docs/images/intro.png" width="230"> | <img src="docs/images/main.png" width="230"> | <img src="docs/images/detail.png" width="230"> |

<br>

## ⚙️ 시스템 구조

```mermaid
flowchart TD
  A["ESP32 + MAX4466<br/>0.1초 간격 측정 → dB 변환"] --> B["Realtime Database<br/>/cafes/(카페)/noise<br/>최신값 덮어쓰기"]
  A --> C["Cloud Firestore<br/>cafes/(카페)/logs<br/>측정 로그 누적"]
  B --> E["앱 지도 마커<br/>실시간 소음"]
  C --> D["Cloud Functions<br/>3분마다 평균 → Avg_Noise 계산"]
  D --> F["Cafe_avg_noise<br/>(카페)/week/(요일)/hour/(시간)"]
  F --> G["앱 요일·시간대별 그래프"]
```

**저장소를 두 개로 나눈 이유**

| 구분 | Realtime Database | Cloud Firestore |
| --- | --- | --- |
| 저장 방식 | 최신값 1개만 유지 (덮어쓰기) | 측정마다 새 문서 생성 (누적) |
| 저장 데이터 | `noise` (현재 dB) | `noise` + `timestamp` |
| 용도 | 지도 마커의 실시간 소음 | 3분 집계와 요일·시간대 통계 |

<br>

## 🧰 기술 스택

| 분야 | 사용 기술 |
| --- | --- |
| Hardware | ESP32, MAX4466 마이크 모듈, Arduino IDE (C++) |
| Backend | Firebase Realtime Database, Cloud Firestore, Cloud Functions (Python) |
| Android | Java, Kotlin, Google Maps SDK, MPAndroidChart |
| Design | Figma |

<br>

## 🔍 핵심 로직

### 1. 아날로그 신호 → dB 변환 (`arduino/arduino_noise/arduino_noise.ino`)

```
진폭 A = 최댓값 - 최솟값   (20회 샘플링, A < 3 이면 0 처리)
스무딩  = 이전값 × 0.3 + 현재값 × 0.7
dB     = 20 × log10(A / 10 + 1) + 30   (0 ~ 100dB 로 제한)
```

- `+30` 은 보정값입니다. 보정 전에는 값이 실제보다 낮게 나와, 카페 환경에서 기대하는 30~70dB 범위에 맞도록 추가했습니다.

### 2. 요일·시간대별 통계 (`firebase/functions/main.py`)

```
Avg_Noise = 최근 3분 평균 × 0.3 + 기존 값 × 0.7   (첫 데이터는 평균값 그대로 저장)
```

- 3분마다 실행되며, 한국 시간 09:00~21:00에만 집계합니다.
- 결과는 `Cafe_avg_noise/{카페}/week/{요일}/hour/{시간}` 에 `Avg_Noise, Cafe, Week, Hour, Time` 으로 저장합니다.

<br>

## 🧪 테스트

- 수업 중이나 각자 집에서 카페 소음 영상·음악을 크게 틀어 놓고 반복 측정하며 코드를 개선했습니다.
- 결과가 안정된 뒤, 점심시간 대형 프랜차이즈 카페(50~60dB 수준)에서 휴대폰 데시벨 측정 앱과 동시에 측정해 비교했습니다.
- **결과: 휴대폰 데시벨 측정 앱 대비 약 2~3dB 차이**

<br>

## 👩‍💻 담당 역할 (백엔드)

| 단계 | 직접 수행 | 팀과 함께한 일 |
| --- | --- | --- |
| 하드웨어 구성 | 부품 선정, 실물 테스트, 보조배터리 전원 구성 | 측정 방식 논의 |
| dB 변환 | 아날로그 신호의 dB 변환, dB 계산식과 +30 보정값 적용 | 샘플링·스무딩 처리, 소음 기준 논의 |
| 데이터 구조 | Realtime Database · Firestore 분리 설계 | 앱 화면에 필요한 데이터 항목 정리 |
| 집계 서버 | 집계 시간대(09~21시) 제안, Avg_Noise 계산식 설계, `Cafe_avg_noise` 저장 구조 설계 | Cloud Functions 3분 주기 함수 구현 및 배포 |
| 앱 연동 | Android 앱 Firebase 연동, 팀 개발 환경 설정 문서 정리 | 지도 마커 연결, UI 반영, 통합 테스트 |

<br>

## 📁 폴더 구조

```
cafecho/
├── arduino/
│   └── arduino_noise/
│       ├── arduino_noise.ino      # 소음 측정 → dB 변환 → Firebase 전송
│       └── secrets.example.h      # Wi-Fi·Firebase 정보 예시 (secrets.h 로 복사해 사용)
├── firebase/
│   ├── firebase.json
│   └── functions/
│       ├── main.py                # 3분 주기 소음 집계 함수
│       └── requirements.txt
├── android/                       # Android Studio 프로젝트
│   └── app/src/main/...
└── docs/images/                   # README 용 앱 화면 캡처
```

<br>

## ▶️ 실행 방법

> 보안을 위해 API 키와 계정 정보는 저장소에 포함하지 않았습니다. 실행하려면 아래 파일을 직접 만들어야 합니다.

**Arduino**
1. `arduino/arduino_noise/secrets.example.h` 를 복사해 `secrets.h` 로 저장하고 값을 채웁니다.
2. Arduino IDE에서 ESP32 보드와 `Firebase ESP Client` 라이브러리를 설치한 뒤 업로드합니다.

**Firebase Functions**
1. `firebase/functions` 에서 `pip install -r requirements.txt`
2. `firebase deploy --only functions` (스케줄 함수는 Blaze 요금제 필요)

**Android**
1. Firebase 콘솔에서 받은 `google-services.json` 을 `android/app/` 에 넣습니다.
2. `android/local.properties` 에 `MAPS_API_KEY=발급받은_지도_키` 한 줄을 추가합니다.
3. Android Studio로 `android` 폴더를 열고 실행합니다.

<br>

## 💭 한계와 개선 방향

- **집계 방식:** 같은 시간대 문서가 3분마다 갱신되어 사실상 최근 측정일 값에 가까워집니다. 누적 평균(합계와 횟수 저장)으로 바꿔 여러 주의 패턴을 반영할 계획입니다.
- **저장 비용:** 측정마다 로그를 1건씩 저장해 테스트 기간에만 약 2만 건이 쌓였고, Firestore 요금제를 올려야 했습니다. 저장 주기 조정과 묶음 저장이 필요합니다.
- **보안:** 현재 Realtime Database 규칙은 `auth != null` 입니다. 센서 기기만 쓰고 앱은 읽기만 하도록 권한을 나눌 계획입니다.
- **소음 지표:** dB만으로는 사용자가 소음 수준을 바로 판단하기 어려워, 점수나 단계 같은 직관적인 지표로 바꿀 계획입니다.
- **하드웨어 설치:** 실제 카페 설치를 앞두고 점주 동의, 설치 위치, 전원, 2.4GHz Wi-Fi 제약을 검토했습니다.
