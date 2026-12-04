package com.example.myapplication;

import android.content.Context;
import android.content.res.Resources;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.github.mikephil.charting.charts.BarChart;
import com.github.mikephil.charting.components.XAxis;
import com.github.mikephil.charting.components.YAxis;
import com.github.mikephil.charting.data.BarData;
import com.github.mikephil.charting.data.BarDataSet;
import com.github.mikephil.charting.data.BarEntry;
import com.github.mikephil.charting.formatter.ValueFormatter;
import com.google.android.gms.maps.*;
import com.google.android.gms.maps.model.*;
import com.google.android.material.bottomsheet.BottomSheetBehavior;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.*;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Locale;

import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import java.util.Collections;

public class MainActivity extends AppCompatActivity implements OnMapReadyCallback {
    GoogleMap mMap;
    FirebaseAuth auth;

    private BottomSheetBehavior<LinearLayout> sheetBehavior;
    private TextView detailTitle, detailAddress, detailNoise, detailRecommend;

    private BarChart barChart;
    private String currentCafeKey;

    /** 마커에 연결하는 카페 정보 */
    class CafeInfo {
        String name;
        float noise;
        String key;
        String address;

        CafeInfo(String name, float noise, String key, String address) {
            this.name = name;
            this.noise = noise;
            this.key = key;
            this.address = address;
        }
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        LinearLayout bottomSheet = findViewById(R.id.bottom_sheet);
        sheetBehavior = BottomSheetBehavior.from(bottomSheet);
        detailTitle = findViewById(R.id.detail_title);
        detailAddress = findViewById(R.id.detail_address);
        detailNoise = findViewById(R.id.detail_noise);
        detailRecommend = findViewById(R.id.detail_recommend);

        barChart = findViewById(R.id.noise_bar_chart);

        sheetBehavior.setState(BottomSheetBehavior.STATE_HIDDEN);
        setupDayButtons();
        SupportMapFragment mapFragment = (SupportMapFragment)
                getSupportFragmentManager()
                        .findFragmentById(R.id.map);
        if (mapFragment != null) {
            mapFragment.getMapAsync(this);
        }

        auth = FirebaseAuth.getInstance();
        auth.signInAnonymously();
    }

    /** 요일 버튼을 누르면 해당 요일의 시간대별 평균 소음 그래프를 다시 그린다. */
    private void setupDayButtons() {
        int[] buttonIds = {R.id.btn_mon, R.id.btn_tue, R.id.btn_wed, R.id.btn_thu, R.id.btn_fri, R.id.btn_sat, R.id.btn_sun};
        String[] days = {"Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday"};

        for (int i = 0; i < buttonIds.length; i++) {
            final int index = i;
            findViewById(buttonIds[i]).setOnClickListener(v -> {
                if (currentCafeKey == null) return;

                for (int id : buttonIds) {
                    ((android.widget.Button)findViewById(id)).setTextColor(Color.parseColor("#A0A0A0"));
                    ((android.widget.Button)findViewById(id)).setTypeface(null, android.graphics.Typeface.NORMAL);
                }
                ((android.widget.Button)v).setTextColor(Color.parseColor("#673AB7"));
                ((android.widget.Button)v).setTypeface(null, android.graphics.Typeface.BOLD);

                drawNoiseChart(currentCafeKey, days[index]);
            });
        }
    }

    /** 지도 스타일을 적용하고 카페 마커를 추가한다. */
    @Override
    public void onMapReady(GoogleMap googleMap) {
        mMap = googleMap;
        mMap.getUiSettings().setZoomControlsEnabled(true);
        mMap.getUiSettings().setMapToolbarEnabled(false);

        try {
            mMap.setMapStyle(MapStyleOptions.loadRawResourceStyle(this, R.raw.map_style));
        } catch (Resources.NotFoundException e) {
            Log.e("MapStyle", "스타일 파일 없음", e);
        }

        mMap.setOnMarkerClickListener(marker -> {
            CafeInfo info = (CafeInfo) marker.getTag();
            if (info != null) {
                updateBottomSheet(info);
            }
            return false;
        });

        String[] cafeAddresses = {"서울 성동구 마조로9길 18 1", "서울 성동구 마조로9길 6-3", "서울 성동구 왕십리광장로 17", "서울 성동구 마조로 15-11"};
        double[][] cafeLocations = {{37.5612979, 127.0395274}, {37.5614105, 127.0408262}, {37.562, 127.038}, {37.5589437, 127.0404079}};
        String[] cafeNames = {"어질 인 왕십리역", "어거스트 칠사일", "콜렉티보 왕십리역", "갈십리"};
        String[] cafeKeys = {"Uhjilin", "August741", "Collectivo", "Galsimni"};

        for (int i = 0; i < cafeLocations.length; i++) {
            LatLng location = new LatLng(cafeLocations[i][0], cafeLocations[i][1]);
            Marker marker = mMap.addMarker(new MarkerOptions().position(location));
            readData(marker, cafeNames[i], cafeKeys[i], cafeAddresses[i]);
        }

        LatLng center = new LatLng(37.5615, 127.0390);
        mMap.moveCamera(CameraUpdateFactory.newCameraPosition(new
                CameraPosition.Builder().target(center).zoom(17.5f).tilt(45.0f).build()));
    }

    /** Realtime Database의 실시간 소음 값을 구독해 마커 색상과 수치를 갱신한다. */
    private void readData(Marker marker, String cafeName, String cafeKey, String address) {
        DatabaseReference ref = FirebaseDatabase.getInstance().getReference("cafes").child(cafeKey).child("noise");
        ref.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                Float noise = snapshot.getValue(Float.class);
                if (noise == null) noise = 0.0f;

                marker.setTag(new CafeInfo(cafeName, noise, cafeKey, address));

                View markerView = LayoutInflater.from(MainActivity.this).inflate(R.layout.custom_marker, null);
                TextView tv_cafeName = markerView.findViewById(R.id.marker_cafe_name);
                TextView tv_noise = markerView.findViewById(R.id.marker_text);
                LinearLayout bg = markerView.findViewById(R.id.marker_background);

                tv_cafeName.setText(cafeName);
                GradientDrawable shape = new GradientDrawable();
                shape.setShape(GradientDrawable.RECTANGLE);
                shape.setCornerRadius(40f);

                // 45dB 미만 조용 · 55dB 미만 보통 · 그 이상 시끄러움
                if (noise > 0) {
                    tv_noise.setText(noise + " dB");
                    if (noise < 45) shape.setColor(Color.parseColor("#4CAF50"));
                    else if (noise < 55) shape.setColor(Color.parseColor("#FF9800"));
                    else shape.setColor(Color.parseColor("#F44336"));
                } else {
                    tv_noise.setText("No Data");
                    shape.setColor(Color.GRAY);
                }
                bg.setBackground(shape);

                Bitmap bitmap = createDrawableFromView(MainActivity.this, markerView);
                marker.setIcon(BitmapDescriptorFactory.fromBitmap(bitmap));
            }
            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Log.e("FirebaseError", error.getMessage());
            }
        });
    }

    /** 하단 시트에 카페 상세 정보를 표시하고 오늘 요일 그래프를 그린다. */
    private void updateBottomSheet(CafeInfo info) {
        currentCafeKey = info.key;

        detailTitle.setText(info.name);
        detailAddress.setText(info.address);
        detailNoise.setText("현재 실시간 소음: " + info.noise + " dB");

        if (info.noise < 45) {
            detailRecommend.setText("🌱 매우 조용합니다. 카공이나 집중 독서에 최적이에요!");
            detailRecommend.setTextColor(Color.parseColor("#2E7D32"));
        } else if (info.noise < 55) {
            detailRecommend.setText("☕ 적당한 소음이 있어요. 일상적인 대화나 작업에 좋아요.");
            detailRecommend.setTextColor(Color.parseColor("#EF6C00"));
        } else {
            detailRecommend.setText("📢 현재 소음이 큽니다. 활기찬 대화 분위기를 원하신다면 추천!");
            detailRecommend.setTextColor(Color.parseColor("#C62828"));
        }

        Calendar calendar = Calendar.getInstance();
        String currentDay = calendar.getDisplayName(Calendar.DAY_OF_WEEK, Calendar.LONG, Locale.ENGLISH);

        drawNoiseChart(info.key, currentDay);
        sheetBehavior.setState(BottomSheetBehavior.STATE_EXPANDED);
    }

    /** Firestore의 Cafe_avg_noise에서 선택한 요일의 시간대별 Avg_Noise를 읽어 온다. */
    private void drawNoiseChart(String cafeKey, String selectedDay) {
        FirebaseFirestore db = FirebaseFirestore.getInstance();
        db.collection("Cafe_avg_noise").document(cafeKey)
                .collection("week").document(selectedDay)
                .collection("hour").get()
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful() && task.getResult() != null) {
                        ArrayList<BarEntry> entries = new ArrayList<>();
                        for (int i = 9; i <= 21; i++) entries.add(new BarEntry(i, 0f));

                        for (QueryDocumentSnapshot document : task.getResult()) {
                            try {
                                String docId = document.getId();
                                int hour = Integer.parseInt(docId.replaceAll("[^0-9]", ""));

                                Double avgNoise = document.getDouble("Avg_Noise");

                                if (avgNoise != null && hour >= 9 && hour <= 21) {
                                    for (int i = 0; i < entries.size(); i++) {
                                        if (entries.get(i).getX() == hour) {
                                            entries.set(i, new BarEntry((float) hour, avgNoise.floatValue()));
                                            break;
                                        }
                                    }
                                }
                            } catch (Exception e) {
                                Log.e("ChartError", "ID: " + document.getId(), e);
                            }
                        }
                        Collections.sort(entries, (e1, e2) -> Float.compare(e1.getX(), e2.getX()));
                        applyChartData(entries);
                    }
                });
    }

    /** 09~21시 막대그래프를 3시간 간격 눈금으로 표시한다. */
    private void applyChartData(ArrayList<BarEntry> entries) {
        BarDataSet dataSet = new BarDataSet(entries, "평균 소음");
        dataSet.setColor(Color.parseColor("#4E5983"));
        dataSet.setDrawValues(false);

        BarData barData = new BarData(dataSet);
        barData.setBarWidth(0.6f);
        barChart.setData(barData);

        barChart.getDescription().setEnabled(false);
        barChart.getLegend().setEnabled(false);
        barChart.setExtraOffsets(10f, 10f, 30f, 40f);

        XAxis xAxis = barChart.getXAxis();
        xAxis.setPosition(XAxis.XAxisPosition.BOTTOM);
        xAxis.setTextSize(9f);
        xAxis.setLabelRotationAngle(-35f);
        xAxis.setDrawGridLines(false);
        xAxis.setAxisMinimum(7.5f);
        xAxis.setAxisMaximum(22.5f);
        xAxis.setGranularity(3f);
        xAxis.setGranularityEnabled(true);
        xAxis.setAvoidFirstLastClipping(false);

        xAxis.setValueFormatter(new ValueFormatter() {
            @Override
            public String getFormattedValue(float value) {
                int h = Math.round(value);
                if (h == 9 || h == 12 || h == 15 || h == 18 || h == 21) return h + "시";
                return "";
            }
        });

        YAxis leftAxis = barChart.getAxisLeft();
        leftAxis.setAxisMinimum(0f);
        leftAxis.setAxisMaximum(100f);
        leftAxis.setLabelCount(6, true);
        leftAxis.setGridColor(Color.parseColor("#E0E0E0"));
        leftAxis.setDrawAxisLine(false);

        barChart.getAxisRight().setEnabled(false);
        barChart.notifyDataSetChanged();
        barChart.animateY(800);
        barChart.invalidate();
    }

    /** 지도 마커는 이미지만 받을 수 있어, 커스텀 마커 View를 Bitmap으로 변환한다. */
    private Bitmap createDrawableFromView(Context context, View view) {
        view.measure(View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED), View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
        view.layout(0, 0, view.getMeasuredWidth(), view.getMeasuredHeight());
        Bitmap bitmap = Bitmap.createBitmap(
                view.getMeasuredWidth(),
                view.getMeasuredHeight(),
                Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);
        view.draw(canvas);
        return bitmap;
    }
}
