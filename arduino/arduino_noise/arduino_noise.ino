// Cafecho - ESP32 + MAX4466 소음 측정
// 마이크 신호를 dB로 변환해 Firestore(로그 누적)와 Realtime Database(최신값)에 전송한다.
// Wi-Fi·Firebase 정보는 secrets.h 에 둔다 (secrets.example.h 참고).

#include <WiFi.h>
#include <Firebase_ESP_Client.h>
#include <time.h>
#include "secrets.h"

FirebaseData fbdo;
FirebaseAuth auth;
FirebaseConfig config;

const int micPin = 34;
float prevSmoothed = 0;

// 현재 시각을 Firestore timestamp 형식(ISO 8601, UTC)으로 반환
String getCurrentTimestamp() {
  time_t now;
  struct tm timeinfo;
  time(&now);
  gmtime_r(&now, &timeinfo);
  char isoTimestamp[30];
  strftime(isoTimestamp, sizeof(isoTimestamp), "%Y-%m-%dT%H:%M:%SZ", &timeinfo);
  return String(isoTimestamp);
}

void setup() {
  Serial.begin(115200);

  WiFi.begin(WIFI_SSID, WIFI_PASSWORD);
  while (WiFi.status() != WL_CONNECTED) {
    delay(500);
    Serial.print(".");
  }
  Serial.println("\nWiFi 연결 완료!");

  // NTP 서버로 시각 동기화
  configTime(0, 0, "pool.ntp.org", "time.nist.gov");

  while (time(nullptr) < 100000) {
    delay(500);
    Serial.print(".");
  }

  config.api_key = API_KEY;
  config.database_url = DATABASE_URL;
  auth.user.email = USER_EMAIL;
  auth.user.password = USER_PASSWORD;

  Firebase.begin(&config, &auth);
  Firebase.reconnectWiFi(true);
}

void loop() {
  // 20회 샘플링해 진폭(최댓값 - 최솟값) 계산
  const int samples = 20;
  int signalMax = 0;
  int signalMin = 4095;

  for (int i = 0; i < samples; i++) {
    int val = analogRead(micPin);

    if (val > signalMax) signalMax = val;
    if (val < signalMin) signalMin = val;
  }

  float peakToPeak = signalMax - signalMin;

  if (peakToPeak < 3) peakToPeak = 0;  // 미세 노이즈 제거

  // 스무딩: 이전값 30% + 현재값 70%
  float smoothed = (prevSmoothed * 0.3) + (peakToPeak * 0.7);
  prevSmoothed = smoothed;

  // dB 변환: 20 * log10(A / 10 + 1) + 30  (+30은 카페 소음 범위 보정값)
  float scaled = smoothed / 10.0;

  int dB = 20 * log10(scaled + 1) + 30;

  if (dB < 0) dB = 0;
  if (dB > 100) dB = 100;

  Serial.print("dB: "); Serial.println(dB);

  String timestamp = getCurrentTimestamp();

  FirebaseJson content;
  content.set("fields/noise/integerValue", String(dB));
  content.set("fields/timestamp/timestampValue", timestamp);

  // Firestore: 측정마다 로그 문서 추가 (통계 집계용)
  Firebase.Firestore.createDocument(&fbdo, FIREBASE_PROJECT_ID, "", "cafes/Galsimni/logs", content.raw());
  // Realtime Database: 최신 소음값 덮어쓰기 (지도 실시간 표시용)
  Firebase.RTDB.setInt(&fbdo, "/cafes/Galsimni/noise", dB);

  delay(100);  // 0.1초 간격
}