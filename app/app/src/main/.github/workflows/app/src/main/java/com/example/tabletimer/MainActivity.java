package com.example.tabletimer;

import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.widget.Button;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;

public class MainActivity extends AppCompatActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        Button btn = new Button(this);
        btn.setText("타이머 띄우기 / 권한 열기");
        btn.setTextSize(20f);
        btn.setOnClickListener(v -> {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && !Settings.canDrawOverlays(this)) {
                Intent i = new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                        Uri.parse("package:" + getPackageName()));
                startActivity(i);
                Toast.makeText(this, "다른 앱 위에 표시를 켜고 다시 눌러주세요.", Toast.LENGTH_LONG).show();
            } else {
                Intent svc = new Intent(this, OverlayTimerService.class);
                startForegroundService(svc);
                finish();
            }
        });
        setContentView(btn);
    }
}
