package com.example.esp;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.PixelFormat;
import android.hardware.display.DisplayManager;
import android.hardware.display.VirtualDisplay;
import android.media.Image;
import android.media.ImageReader;
import android.media.projection.MediaProjection;
import android.media.projection.MediaProjectionManager;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.util.DisplayMetrics;
import android.view.WindowManager;

import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class EspService extends Service {
    private MediaProjection projection;
    private VirtualDisplay vdisplay;
    private ImageReader reader;
    private OverlayView overlayView;
    private WindowManager wm;
    private Detector detector;
    private final ExecutorService exec = Executors.newSingleThreadExecutor();
    private final Handler main = new Handler(Looper.getMainLooper());

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        startForeground(1, buildNotification());

        int code = intent.getIntExtra("code", -1);
        Intent data = intent.getParcelableExtra("data");
        MediaProjectionManager mgr = (MediaProjectionManager) getSystemService(MEDIA_PROJECTION_SERVICE);
        projection = mgr.getMediaProjection(code, data);

        DisplayMetrics dm = getResources().getDisplayMetrics();
        int w = dm.widthPixels, h = dm.heightPixels;

        reader = ImageReader.newInstance(w, h, PixelFormat.RGBA_8888, 2);
        vdisplay = projection.createVirtualDisplay(
                "esp", w, h, dm.densityDpi,
                DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
                reader.getSurface(), null, null);

        try {
            detector = new Detector(this);
        } catch (Exception e) {
            e.printStackTrace();
            stopSelf();
            return START_NOT_STICKY;
        }

        wm = (WindowManager) getSystemService(Context.WINDOW_SERVICE);
        overlayView = new OverlayView(this);
        WindowManager.LayoutParams lp = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.MATCH_PARENT,
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
                        ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                        : WindowManager.LayoutParams.TYPE_PHONE,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                        | WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
                        | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.TRANSLUCENT);
        wm.addView(overlayView, lp);

        reader.setOnImageAvailableListener(r -> {
            Image img = null;
            try {
                img = r.acquireLatestImage();
                if (img == null) return;
                Bitmap bmp = toBitmap(img);
                List<OverlayView.Box> boxes = detector.detect(bmp);
                main.post(() -> overlayView.update(boxes));
            } catch (Exception e) {
                e.printStackTrace();
            } finally {
                if (img != null) img.close();
            }
        }, main);

        return START_STICKY;
    }

    private Bitmap toBitmap(Image img) {
        Image.Plane plane = img.getPlanes()[0];
        int w = img.getWidth();
        int h = img.getHeight();
        int pixelStride = plane.getPixelStride();
        int rowStride   = plane.getRowStride();
        int rowPadding  = rowStride - pixelStride * w;

        Bitmap bmpWithPad = Bitmap.createBitmap(
                w + rowPadding / pixelStride, h, Bitmap.Config.ARGB_8888);
        bmpWithPad.copyPixelsFromBuffer(plane.getBuffer());

        return Bitmap.createBitmap(bmpWithPad, 0, 0, w, h);
    }

    private Notification buildNotification() {
        String ch = "esp";
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationManager nm = getSystemService(NotificationManager.class);
            nm.createNotificationChannel(new NotificationChannel(ch, "ESP", NotificationManager.IMPORTANCE_LOW));
        }
        return new Notification.Builder(this, ch)
                .setContentTitle("ESP активен")
                .setSmallIcon(android.R.drawable.ic_menu_view)
                .build();
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        if (vdisplay != null) vdisplay.release();
        if (projection != null) projection.stop();
        if (overlayView != null && wm != null) wm.removeView(overlayView);
        if (reader != null) reader.close();
        exec.shutdown();
    }

    @Override
    public IBinder onBind(Intent intent) { return null; }
}
