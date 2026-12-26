package com.example.esp;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.media.projection.MediaProjectionManager;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.widget.Button;
import android.widget.Toast;

public class MainActivity extends Activity {
    private static final int REQ_PROJ = 1001;
    private static final int REQ_OVERLAY = 1002;
    private static final String TARGET_PKG = "com.axlebolt.standoff2";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Button btn = new Button(this);
        btn.setText("Включить ESP");
        btn.setOnClickListener(v -> startFlow());
        setContentView(btn);
    }

    private void startFlow() {
        if (!Settings.canDrawOverlays(this)) {
            Intent i = new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:" + getPackageName()));
            startActivityForResult(i, REQ_OVERLAY);
            return;
        }
        requestProjection();
    }

    private void requestProjection() {
        MediaProjectionManager mgr =
                (MediaProjectionManager) getSystemService(Context.MEDIA_PROJECTION_SERVICE);
        startActivityForResult(mgr.createScreenCaptureIntent(), REQ_PROJ);
    }

    @Override
    protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (req == REQ_OVERLAY) {
            if (Settings.canDrawOverlays(this)) requestProjection();
            else toast("Overlay не разрешён");
        } else if (req == REQ_PROJ && res == RESULT_OK && data != null) {
            Intent i = new Intent(this, EspService.class);
            i.putExtra("code", res);
            i.putExtra("data", data);
            startForegroundService(i);

            Intent launch = getPackageManager().getLaunchIntentForPackage(TARGET_PKG);
            if (launch != null) {
                launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                startActivity(launch);
            } else {
                // Фолбэк: запуск по action MAIN для этого пакета
                launch = new Intent(Intent.ACTION_MAIN);
                launch.addCategory(Intent.CATEGORY_LAUNCHER);
                launch.setPackage(TARGET_PKG);
                launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                try {
                    startActivity(launch);
                } catch (Exception e) {
                    toast("Не удалось запустить " + TARGET_PKG);
                }
            }
            finish();
        }
    }

    private void toast(String s) {
        Toast.makeText(this, s, Toast.LENGTH_SHORT).show();
    }
}
