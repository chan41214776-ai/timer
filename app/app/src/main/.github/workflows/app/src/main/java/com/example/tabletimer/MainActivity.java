package com.example.tabletimer;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

public class MainActivity extends Activity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(60, 120, 60, 60);

        TextView msgTv = new TextView(this);
        msgTv.setText("준비 완료! 아래 버튼을 눌러주세요.");
        msgTv.setTextSize(16f);
        layout.addView(msgTv);

        Button btn = new Button(this);
        btn.setText("타이머 띄우기 / 권한 열기");
        btn.setTextSize(20f);
        btn.setOnClickListener(v -> {
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && !Settings.canDrawOverlays(this)) {
                    Intent i = new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                            Uri.parse("package:" + getPackageName()));
                    startActivity(i);
                    msgTv.setText("설정에서 '다른 앱 위에 표시'를 켜고 돌아와 다시 눌러주세요.");
                } else {
                    Intent svc = new Intent(this, OverlayTimerService.class);
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        startForegroundService(svc);
                    } else {
                        startService(svc);
                    }
                    msgTv.setText("타이머 서비스를 실행했습니다!");
                }
            } catch (Throwable t) {
                msgTv.setText("에러 원인:\n" + t.toString());
            }
        });
        layout.addView(btn);

        setContentView(layout);
    }
}
