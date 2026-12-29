package com.example.tabletimer;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.media.AudioManager;
import android.media.ToneGenerator;
import android.os.Build;
import android.os.CountDownTimer;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

public class OverlayTimerService extends Service {
    private WindowManager wm;
    private View miniView;
    private View popupView;
    private CountDownTimer timer;
    private String selectedMode = "뼈";
    private long remainingMs = 4 * 60 * 1000L;

    @Override
    public void onCreate() {
        super.onCreate();
        try {
            startForegroundNoti();
            wm = (WindowManager) getSystemService(WINDOW_SERVICE);
            showMiniTimer();
        } catch (Throwable t) {
            Toast.makeText(this, "서비스 에러: " + t.toString(), Toast.LENGTH_LONG).show();
        }
    }

    private void startForegroundNoti() {
        String chId = "timer_ch";
        Notification.Builder builder;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel ch = new NotificationChannel(chId, "타이머", NotificationManager.IMPORTANCE_LOW);
            NotificationManager nm = getSystemService(NotificationManager.class);
            if (nm != null) nm.createNotificationChannel(ch);
            builder = new Notification.Builder(this, chId);
        } else {
            builder = new Notification.Builder(this);
        }

        Notification noti = builder
                .setContentTitle("테이블 타이머 실행 중")
                .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
                .build();

        startForeground(1, noti);
    }

    private void showMiniTimer() {
        if (miniView != null) return;

        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.HORIZONTAL);
        box.setBackgroundColor(Color.parseColor("#CC0F172A"));
        box.setPadding(28, 18, 28, 18);

        TextView tv = new TextView(this);
        tv.setText("4분 타이머");
        tv.setTextColor(Color.WHITE);
        tv.setTextSize(16f);
        box.addView(tv);

        int overlayType = (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
                ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                : WindowManager.LayoutParams.TYPE_PHONE;

        WindowManager.LayoutParams params = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                overlayType,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
                PixelFormat.TRANSLUCENT
        );
        params.gravity = Gravity.TOP | Gravity.START;
        params.x = 30;
        params.y = 250;

        final int[] downX = new int[1];
        final int[] downY = new int[1];
        final int[] startX = new int[1];
        final int[] startY = new int[1];
        final boolean[] moved = new boolean[1];

        box.setOnTouchListener((v, e) -> {
            switch (e.getAction()) {
                case MotionEvent.ACTION_DOWN:
                    downX[0] = (int) e.getRawX();
                    downY[0] = (int) e.getRawY();
                    startX[0] = params.x;
                    startY[0] = params.y;
                    moved[0] = false;
                    return true;
                case MotionEvent.ACTION_MOVE:
                    int dx = (int) e.getRawX() - downX[0];
                    int dy = (int) e.getRawY() - downY[0];
                    if (Math.abs(dx) > 12 || Math.abs(dy) > 12) moved[0] = true;
                    params.x = startX[0] + dx;
                    params.y = startY[0] + dy;
                    wm.updateViewLayout(box, params);
                    return true;
                case MotionEvent.ACTION_UP:
                    if (!moved[0]) openControlDialog(tv);
                    return true;
            }
            return false;
        });

        miniView = box;
        wm.addView(miniView, params);
    }

    private void openControlDialog(TextView miniTv) {
        if (popupView != null) return;

        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setBackgroundColor(Color.parseColor("#F20F172A"));
        panel.setPadding(36, 36, 36, 36);

        TextView timeTv = new TextView(this);
        timeTv.setText(formatMs(remainingMs));
        timeTv.setTextColor(Color.WHITE);
        timeTv.setTextSize(34f);
        timeTv.setGravity(Gravity.CENTER);
        panel.addView(timeTv);

        Button boneBtn = new Button(this);
        boneBtn.setText("[뼈] 선택");
        boneBtn.setOnClickListener(v -> selectedMode = "뼈");
        panel.addView(boneBtn);

        Button bonelessBtn = new Button(this);
        bonelessBtn.setText("[순살] 선택");
        bonelessBtn.setOnClickListener(v -> selectedMode = "순살");
        panel.addView(bonelessBtn);

        Button startBtn = new Button(this);
        startBtn.setText("시작 (4분)");
        startBtn.setOnClickListener(v -> {
            startFourMin(miniTv, timeTv);
            closePopup();
        });
        panel.addView(startBtn);

        Button resetBtn = new Button(this);
        resetBtn.setText("초기화 (00:00)");
        resetBtn.setOnClickListener(v -> {
            if (timer != null) timer.cancel();
            remainingMs = 0;
            timeTv.setText("00:00");
            miniTv.setText("00:00");
        });
        panel.addView(resetBtn);

        Button closeBtn = new Button(this);
        closeBtn.setText("닫기");
        closeBtn.setOnClickListener(v -> closePopup());
        panel.addView(closeBtn);

        int overlayType = (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
                ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                : WindowManager.LayoutParams.TYPE_PHONE;

        WindowManager.LayoutParams params = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                overlayType,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
                PixelFormat.TRANSLUCENT
        );
        params.gravity = Gravity.CENTER;
        popupView = panel;
        wm.addView(popupView, params);
    }

    private void closePopup() {
        if (popupView != null) {
            try { wm.removeView(popupView); } catch (Exception ignored) {}
            popupView = null;
        }
    }

    private void startFourMin(TextView miniTv, TextView panelTv) {
        if (timer != null) timer.cancel();
        remainingMs = 4 * 60 * 1000L;
        timer = new CountDownTimer(remainingMs, 1000) {
            @Override
            public void onTick(long millisUntilFinished) {
                remainingMs = millisUntilFinished;
                String s = formatMs(remainingMs);
                miniTv.setText(s);
                panelTv.setText(s);
            }

            @Override
            public void onFinish() {
                remainingMs = 0;
                miniTv.setText("00:00");
                showAlertPopup5Sec();
            }
        }.start();
    }

    private void showAlertPopup5Sec() {
        try {
            ToneGenerator tg = new ToneGenerator(AudioManager.STREAM_ALARM, 100);
            tg.startTone(ToneGenerator.TONE_CDMA_ALERT_CALL_GUARD, 1200);
        } catch (Exception ignored) {}

        String msg = "뼈".equals(selectedMode)
                ? "다리와 날개는 나중에 드셔야 간이베고 맛있습니다"
                : "천천히 졸이시면서 드셔야 맛있게 드실 수 있습니다";

        TextView alertTv = new TextView(this);
        alertTv.setText(msg);
        alertTv.setTextColor(Color.parseColor("#FCD34D"));
        alertTv.setTextSize(26f);
        alertTv.setBackgroundColor(Color.parseColor("#F5111827"));
        alertTv.setPadding(48, 48, 48, 48);
        alertTv.setGravity(Gravity.CENTER);

        int overlayType = (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
                ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                : WindowManager.LayoutParams.TYPE_PHONE;

        WindowManager.LayoutParams params = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                overlayType,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
                PixelFormat.TRANSLUCENT
        );
        params.gravity = Gravity.CENTER;
        wm.addView(alertTv, params);

        new Handler(Looper.getMainLooper()).postDelayed(() -> {
            try { wm.removeView(alertTv); } catch (Exception ignored) {}
        }, 5000);
    }

    private String formatMs(long ms) {
        long sec = Math.max(0, ms / 1000);
        return String.format("%02d:%02d", sec / 60, sec % 60);
    }

    @Override
    public void onDestroy() {
        if (timer != null) timer.cancel();
        closePopup();
        if (miniView != null) {
            try { wm.removeView(miniView); } catch (Exception ignored) {}
        }
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
