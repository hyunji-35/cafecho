<div align="center">

# Cafecho (카페 소음 지도 앱)

**IoT 센서 기반 실시간 카페 소음 지도 Android 앱**

카페에 가 보기 전에 지금 얼마나 시끄러운지, 언제 조용한지를 지도에서 확인할 수 있도록 만들었습니다.<br>
4인 팀 프로젝트에서 백엔드(하드웨어, Firebase 데이터 설계, 집계 서버)를 맡았습니다.

![Android](https://img.shields.io/badge/Android-3DDC84?logo=android&logoColor=white)
![Java](https://img.shields.io/badge/Java-ED8B00?logo=openjdk&logoColor=white)
![ESP32](https://img.shields.io/badge/ESP32-E7352C?logo=espressif&logoColor=white)
![Arduino](https://img.shields.io/badge/Arduino-00878F?logo=arduino&logoColor=white)
![Realtime Database](https://img.shields.io/badge/Realtime_Database-FFCA28?logo=firebase&logoColor=black)
![Cloud Firestore](https://img.shields.io/badge/Cloud_Firestore-FFCA28?logo=firebase&logoColor=black)
![Cloud Functions](https://img.shields.io/badge/Cloud_Functions-FFCA28?logo=firebase&logoColor=black)
![Python](https://img.shields.io/badge/Python-3776AB?logo=python&logoColor=white)

<br>

| 소음 단계 안내 | 지도 · 실시간 소음 | 카페 상세 · 요일별 그래프 |
|:---:|:---:|:---:|
| <img src="docs/images/intro.png" width="230" alt="소음 단계 안내 화면"> | <img src="docs/images/main.png" width="230" alt="지도 메인 화면"> | <img src="docs/images/detail.png" width="230" alt="카페 상세 화면"> |

</div>

---

## 프로젝트 소개

카페에서 공부할 곳을 찾을 때 소음 정보를 얻을 방법 자체가 없었습니다. 리뷰에서 소음 이야기를 일일이 찾아야 했고, 직접 가 봤다가 시끄러우면 다른 카페로 다시 옮겨야 했습니다. 이 불편을 줄이기 위해 기획했습니다.

| 구분 | 내용 |
|---|---|
| 기간 | 2026.03 \~ 2026.06 |
| 유형 | 캡스톤디자인 (DX 추진방법론) 팀 프로젝트 (4인, QuadH) |
| 담당 | 백엔드: 하드웨어, Firebase 데이터 설계, 집계 서버 |
| 대상 | 카페에서 공부하는 대학생과 취업 준비생 |

| 구분 | 기존 방식 | Cafecho |
|---|---|---|
| 소음 정보 | 지도·카페 앱에 소음 정보 없음 | 센서로 측정한 dB 값을 카페별로 제공 |
| 확인 방법 | 리뷰에서 소음 이야기를 일일이 검색 | 지도 마커 색상과 수치로 한눈에 확인 |
| 방문 실패 | 가 봤다가 시끄러우면 다시 이동 | 방문 전에 현재 소음 확인 |
| 시간대 정보 | 알 수 없음 | 요일·시간대별 평균 소음 그래프 |

**개발 목표**

- 아두이노 소음 센서로 카페 소음을 실시간 측정
- Firebase로 센서와 앱 사이의 데이터를 실시간 연동
- 측정 데이터를 누적·집계해 요일·시간대별 소음 패턴 제공
- 지도 위 신호등 색상(초록·주황·빨강)으로 소음 수준을 직관적으로 표시

---

## 핵심 성과

| 항목 | 내용 |
|---|---|
| 측정 정확도 | 카페 현장 테스트에서 휴대폰 데시벨 측정 앱 대비 약 **±2\~3dB** |
| 저비용 측정 장치 | ESP32 + MAX4466 마이크 모듈(약 3,000원) + 보조배터리 전원 |
| 저장소 분리 설계 | 실시간 표시는 Realtime Database, 누적 분석은 Cloud Firestore |
| 자동 집계 | Cloud Functions가 **3분마다** 요일·시간대별 평균 소음(Avg_Noise) 갱신 |
| 데이터 파이프라인 | 센서 측정 → Firebase 저장 → 서버 집계 → 앱 지도·그래프 표시 |

처음에는 Realtime Database의 값 하나만 덮어쓰는 구조여서 "지금 소음"만 보여 줄 수 있었습니다. 시간대별 패턴을 제공하기 위해 **Firestore에 로그를 누적하고 서버에서 주기적으로 집계하는 구조**로 확장했고, 같은 데이터라도 실시간 표시와 누적 분석은 요구 사항이 달라 저장소를 나눠야 한다는 것을 확인했습니다.

---

## 내가 맡은 일

4인 팀 프로젝트에서 백엔드를 맡았습니다.

| 단계 | 직접 수행 | 팀과 함께한 일 |
|---|---|---|
| 하드웨어 구성 | ESP32·MAX4466 선정, 실물 테스트, 보조배터리 전원 구성 | 측정 방식 논의 |
| dB 변환 | 아날로그 신호의 dB 변환, dB 계산식과 +30 보정값 적용 | 샘플링·스무딩 처리, 소음 기준 논의 |
| 데이터 구조 | Realtime Database · Firestore 분리 설계 | 앱 화면에 필요한 데이터 항목 정리 |
| 집계 서버 | 집계 시간대(09\~21시) 제안, Avg_Noise 계산식 설계, `Cafe_avg_noise` 저장 구조 설계 | Cloud Functions 3분 주기 함수 구현 및 배포 |
| 앱 연동 | Android 앱 Firebase 연동, 팀 개발 환경 설정 문서 정리 | 지도 마커 연결, UI 반영, 통합 테스트 |

---

## 시스템 구조

ESP32가 측정한 소음을 Firebase의 두 저장소로 동시에 보내고, Cloud Functions가 누적 로그를 주기적으로 집계해 앱에 전달하는 구조입니다.

```mermaid
flowchart LR
    S["ESP32 + MAX4466<br/>0.1초 간격 측정 → dB 변환"] -->|"최신값 덮어쓰기"| RT[("Realtime Database<br/>cafes/(카페)/noise")]
    S -->|"측정마다 로그 추가"| FS[("Cloud Firestore<br/>cafes/(카페)/logs")]
    FS --> CF["Cloud Functions<br/>3분마다 평균 → Avg_Noise"]
    CF --> AG[("Cloud Firestore<br/>Cafe_avg_noise")]
    RT -->|"실시간 리스너"| M["앱 지도 마커<br/>색상 + dB"]
    AG -->|"요일 선택 시 조회"| G["앱 요일·시간대별 그래프"]
```

**설계 포인트**

- **저장소 분리**: "지금 이 순간" 값은 Realtime Database, 통계용 로그는 Firestore에 저장해 서로 영향을 주지 않게 구성
- **서버 집계**: 원본 로그를 앱에서 직접 계산하지 않고, 서버에서 3분마다 집계해 앱은 최종 통계만 조회
- **집계 시간대**: 카페 이용이 많은 한국 시간 09:00\~21:00만 집계
- **보안**: Wi-Fi 정보와 Firebase 키는 `secrets.h`로 분리, Realtime Database 규칙은 로그인한 사용자만 읽고 쓰도록(`auth != null`) 설정

---

## 데이터 모델

| 경로 | 저장소 | 내용 | 쓰는 주체 | 읽는 주체 |
|---|---|---|---|---|
| `cafes/{카페}/noise` | Realtime Database | 현재 dB (최신값 1개, 덮어쓰기) | ESP32 | Android 앱 |
| `cafes/{카페}/logs` | Cloud Firestore | `noise`, `timestamp` (측정마다 새 문서) | ESP32 | Cloud Functions |
| `Cafe_avg_noise/{카페}/week/{요일}/hour/{시간}` | Cloud Firestore | `Avg_Noise`, `Cafe`, `Week`, `Hour`, `Time` | Cloud Functions | Android 앱 |

**dB 변환** (`arduino/arduino_noise/arduino_noise.ino`)

```text
진폭 A = 최댓값 - 최솟값      (20회 샘플링, A < 3 이면 0)
스무딩 = 이전값 × 0.3 + 현재값 × 0.7
dB     = 20 × log10(A / 10 + 1) + 30   (0 ~ 100dB 로 제한)
```

**Avg_Noise 계산** (`firebase/functions/main.py`)

```text
Avg_Noise = 최근 3분 평균 × 0.3 + 기존 값 × 0.7   (첫 데이터는 평균값 그대로 저장)
```

- `+30`은 보정값입니다. 보정 전에는 값이 실제보다 낮게 나와, 카페 환경에서 기대하는 30\~70dB 범위에 맞도록 추가했습니다.

---

## 주요 기능

| 기능 | 내용 |
|---|---|
| 소음 단계 안내 | 앱 시작 시 색상별 소음 기준(조용 · 보통 · 시끄러움)을 안내하고 3초 뒤 지도로 이동 |
| 지도에서 카페 찾기 | 카페를 지도 마커로 표시하고, 마커에 카페명과 실시간 dB를 함께 표시 |
| 신호등 색상 | 🟢 조용(45dB 미만) · 🟠 보통(45\~55dB) · 🔴 시끄러움(55dB 이상), 데이터가 없으면 회색 "No Data" |
| 현재 소음 확인 | 마커를 누르면 하단 시트에 카페명, 주소, 실시간 소음, 상태 안내 문구 표시 |
| 요일별 평균 소음 | 월\~일 버튼으로 요일을 고르면 09\~21시 시간대별 평균 소음을 막대그래프로 표시 |

---

## 문제 해결

| 문제 | 원인 | 해결 / 개선 방안 | 결과 |
|---|---|---|---|
| 측정값이 크게 튀거나 0만 나옴 | 시작 시 측정한 기준값과의 차이를 평균 내는 방식이라 기준값이 어긋나면 결과 전체가 0 근처로 떨어짐 | 진폭(최댓값 - 최솟값) 방식으로 변경, 스무딩 조정, +30 보정값 추가 후 카페 소음 영상·음악으로 반복 테스트 | 카페 현장 테스트에서 휴대폰 측정 앱 대비 약 2\~3dB |
| 실시간 값 하나로는 시간대별 통계를 낼 수 없음 | Realtime Database는 단일 값 갱신에 적합하지만 누적 저장과 기간 조건 집계에는 부적합 | Firestore에 로그를 누적하고, 실시간 표시와 통계로 저장소 분리 | 실시간 소음과 요일·시간대별 통계를 함께 제공 |
| 원본 로그를 앱에서 직접 처리하기 무거움 | 계속 쌓이는 로그를 앱이 매번 불러와 계산해야 함 | Cloud Functions에서 3분 단위로 집계해 요일·시간대 문서에 저장 | 앱은 요일 하나만 조회해 그래프 표시 |
| (한계 분석) 테스트만으로 로그 약 2만 건, 요금제 상향 | 측정값 1개당 문서 1건을 바로 쓰는 구조 | 저장 주기 조정, 여러 측정값을 모아 한 번에 저장 | 개선 방안 정의 (미적용) |

---

## 한계와 향후 계획

**한계**

- 같은 시간대 문서가 3분마다 갱신되어, 통계가 사실상 가장 최근 측정일 값에 가까워짐
- 측정마다 로그를 저장해 카페 수와 운영 시간에 비례해 쓰기 비용이 늘어남
- Realtime Database 규칙이 `auth != null`이라 로그인한 사용자 누구나 쓸 수 있음
- dB 수치만으로는 사용자가 소음 수준을 바로 판단하기 어려움
- 실제 카페 설치를 앞두고 점주 동의, 설치 위치, 장기간 전원, 2.4GHz Wi-Fi 제약이 남아 있음

**향후 계획**

- 집계 방식: 새 값의 가중치를 낮추거나, 요일·시간대별 누적 평균(합계와 횟수 저장)으로 바꿔 여러 주의 패턴 반영
- 저장 비용: 저장 주기 조정과 묶음 저장, 집계가 끝난 원본 로그 보관 정책 마련
- 보안: 센서 기기 계정만 쓰고 앱은 읽기만 하도록 권한 분리, 기기별로 자기 카페 경로에만 쓰기 허용
- 소음 지표: "집중 점수"처럼 직관적인 점수나 단계로 제공
- 확장: 지도 API와 위치 검색으로 성동구 카페 전체 표시, 센서가 없는 카페는 사용자 제보로 보완

---

## 기술 스택

| 구분 | 기술 |
|---|---|
| 하드웨어 | ESP32, MAX4466 마이크 모듈, Arduino IDE (C++) |
| 데이터베이스 | Firebase Realtime Database, Cloud Firestore |
| 서버 | Firebase Cloud Functions (Python, 3분 주기 스케줄) |
| Android | Java, Kotlin, Google Maps SDK, MPAndroidChart, Material Components |
| 디자인 | Figma |
| 최소 / 대상 SDK | minSdk 24 / targetSdk 34 |

---

## 저장소 구조

```text
cafecho/
├─ README.md
├─ docs/images/                       # README에 쓰는 앱 화면 이미지
├─ arduino/arduino_noise/
│  ├─ arduino_noise.ino               # 소음 측정 → dB 변환 → Firebase 전송
│  └─ secrets.example.h               # Wi-Fi·Firebase 정보 예시
├─ firebase/
│  ├─ firebase.json
│  └─ functions/
│     ├─ main.py                      # 3분 주기 Avg_Noise 집계
│     └─ requirements.txt
└─ android/                           # Android Studio 프로젝트
   └─ app/src/main/java/com/example/myapplication/
      ├─ SplashActivity.kt            # 시작 화면
      ├─ IntroActivity.kt             # 소음 단계 안내
      └─ MainActivity.java            # 지도, 마커, 하단 시트, 그래프
```

주요 파일

| 파일 | 역할 |
|---|---|
| `arduino_noise.ino` | 20회 샘플링 → 진폭 → 스무딩 → dB 변환, Firestore 로그 추가와 Realtime Database 최신값 갱신 |
| `main.py` | 09\~21시에 3분마다 카페별 최근 로그 평균을 내고 Avg_Noise를 `Cafe_avg_noise`에 저장 |
| `MainActivity.java` | Realtime Database 구독으로 마커 색상·수치 갱신, Firestore에서 요일별 Avg_Noise를 읽어 막대그래프 표시 |

---

## 실행 방법

> Firebase 설정 파일(`google-services.json`), API 키, 계정 정보는 보안상 저장소에 포함하지 않았습니다. 직접 실행하려면 본인의 Firebase 프로젝트가 필요합니다.

1. **사전 준비**: Arduino IDE, Android Studio, ESP32 보드와 MAX4466 마이크 모듈, Android 기기 또는 에뮬레이터 (API 24 이상)
2. **Firebase 설정**
   - Firebase 콘솔에서 프로젝트를 만들고 Android 앱을 등록 (패키지 이름 `com.example.myapplication`)
   - **Realtime Database**와 **Cloud Firestore** 생성
   - **Authentication → 로그인 방법**에서 이메일/비밀번호(ESP32용)와 익명 로그인(앱용) 사용 설정
3. **Arduino**
   - `arduino/arduino_noise/secrets.example.h`를 복사해 `secrets.h`로 저장하고 값을 채움 (Wi-Fi는 2.4GHz만 가능)
   - 보드 매니저에서 ESP32, 라이브러리 매니저에서 `Firebase ESP Client` 설치 후 업로드
4. **Cloud Functions**
   - `firebase/functions`에서 `pip install -r requirements.txt`
   - `firebase deploy --only functions` (스케줄 함수는 Blaze 요금제 필요)
5. **Android**
   - 내려받은 `google-services.json`을 `android/app/`에 배치
   - `android/local.properties`에 `MAPS_API_KEY=발급받은_지도_키` 추가
   - Android Studio에서 `android` 폴더를 열고 Gradle 동기화 후 `app` 실행

---

## 팀과 라이선스

- 4인 팀 프로젝트 (QuadH), 백엔드 담당
- 센서는 수업과 집에서 카페 소음 영상·음악으로 반복 테스트한 뒤, 실제 카페에서 최종 검증했습니다.
- 저장소의 코드와 문서는 포트폴리오 열람용입니다. 재사용이 필요하면 아래로 문의해 주세요.
- 문의: hjlee1604@naver.com
