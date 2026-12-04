# ============================================================
# [코드 역할]
# (1) 3분마다 자동으로 실행되어, 모든 카페의 소음 로그를 수집한다.
# (2) 영업시간(09:00 ~ 21:00) 내의 데이터만 필터링하여 처리한다.
# (3) 최근 3분간의 소음 평균을 구한 뒤, Avg_Noise 계산식을 적용한다.
#     => 요일별/시간별 누적 통계 데이터(Cafe_avg_noise)를 갱신한다.
# ============================================================
from firebase_functions import scheduler_fn
from firebase_admin import initialize_app, firestore
from datetime import datetime, timedelta
import pytz

# ------------------------------------------------------------
# [STEP 1] Firebase 앱 초기화 및 전역 설정
# ------------------------------------------------------------
initialize_app()

# Avg_Noise 계산용 가중치
# ALPHA = 0.3 => 최근 3분 평균 30%, 기존 값 70% 반영
ALPHA = 0.3


# ------------------------------------------------------------
# [STEP 2] 3분 주기로 자동 실행되는 스케줄러 함수
# (Crontab 표현식: "*/3 * * * *" -> 매 3분마다 실행)
# ------------------------------------------------------------
@scheduler_fn.on_schedule(schedule="*/3 * * * *")
def aggregate_noise_data(event):
    db = firestore.client()

    # 1) UTC 기준 시각 -> 한국 표준시(KST) 변환
    now_utc = datetime.now(pytz.utc)
    kst = pytz.timezone("Asia/Seoul")
    now_kst = now_utc.astimezone(kst)

    # 2) 영업시간 필터링 (09시 ~ 21시 사이만 집계)
    current_hour = now_kst.hour
    if not (9 <= current_hour <= 21):
        print("집계 시간 아님")
        return

    # 3) 등록된 모든 카페 목록
    cafes = db.collection("cafes").list_documents()

    # --------------------------------------------------------
    # [STEP 3] 카페별 최근 3분간의 소음 데이터 집계
    # --------------------------------------------------------
    for cafe in cafes:
        cafe_name = cafe.id
        logs = cafe.collection("logs")  # 아두이노가 측정값을 쌓는 로그 컬렉션

        three_minutes_ago = datetime.now(pytz.utc) - timedelta(minutes=3)
        recent_logs = logs.where("timestamp", ">=", three_minutes_ago).stream()

        total_noise = 0
        count = 0
        for log in recent_logs:
            data = log.to_dict()
            total_noise += int(data.get("noise", 0))
            count += 1

        # ----------------------------------------------------
        # [STEP 4] Avg_Noise 계산 및 저장
        # ----------------------------------------------------
        if count > 0:
            new_avg = round(total_noise / count, 0)

            current_week = now_kst.strftime("%A")      # 예: "Monday"
            hour = f"{now_kst.strftime('%H')}h"         # 예: "14h"

            doc_ref = (
                db.collection("Cafe_avg_noise")
                .document(cafe_name)
                .collection("week")
                .document(current_week)
                .collection("hour")
                .document(hour)
            )
            doc = doc_ref.get()

            if doc.exists:
                prev_avg = doc.to_dict().get("Avg_Noise") or new_avg
                # Avg_Noise = 최근 3분 평균 * 0.3 + 기존 값 * 0.7
                ema_noise = round(ALPHA * new_avg + (1 - ALPHA) * prev_avg, 1)
            else:
                # 처음 저장되는 값은 그대로 사용
                ema_noise = new_avg

            doc_ref.set({
                "Cafe": cafe_name,
                "Week": current_week,
                "Hour": hour,
                "Avg_Noise": ema_noise,
                "Time": firestore.SERVER_TIMESTAMP,
            })
