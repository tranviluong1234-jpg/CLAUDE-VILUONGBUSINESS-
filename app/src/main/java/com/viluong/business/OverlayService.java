package com.viluong.business;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.graphics.PixelFormat;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.IBinder;
import android.provider.Settings;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.TextView;

/** Foreground service: nut tron noi tren moi man hinh, cham de goi tro ly. */
public class OverlayService extends Service {
    static volatile boolean running;
    private WindowManager wm;
    private View bubble;

    @Override public IBinder onBind(Intent intent) { return null; }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent != null && "STOP".equals(intent.getAction())) {
            getSharedPreferences("prefs", MODE_PRIVATE).edit().putBoolean("bubble", false).apply();
            stopSelf();
            return START_NOT_STICKY;
        }
        getSharedPreferences("prefs", MODE_PRIVATE).edit().putBoolean("bubble", true).apply();
        startFg();
        if (bubble == null) addBubble();
        running = true;
        return START_STICKY;
    }

    private void startFg() {
        NotificationManager nm = getSystemService(NotificationManager.class);
        nm.createNotificationChannel(new NotificationChannel("assistant", "Trợ lý", NotificationManager.IMPORTANCE_LOW));
        Intent open = new Intent(this, MainActivity.class).putExtra("autoListen", true)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent pi = PendingIntent.getActivity(this, 1, open, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        PendingIntent sp = PendingIntent.getService(this, 2, new Intent(this, OverlayService.class).setAction("STOP"), PendingIntent.FLAG_IMMUTABLE);
        Notification n = new Notification.Builder(this, "assistant")
                .setSmallIcon(android.R.drawable.ic_btn_speak_now)
                .setContentTitle("Trợ lý Vĩ Lương đang chạy")
                .setContentText("Chạm để hỏi trợ lý")
                .setContentIntent(pi)
                .addAction(0, "Tắt", sp)
                .setVisibility(Notification.VISIBILITY_PUBLIC)
                .setOngoing(true).build();
        if (Build.VERSION.SDK_INT >= 34) startForeground(1, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);
        else startForeground(1, n);
    }

    private int dp(int v) { return (int) (v * getResources().getDisplayMetrics().density); }

    private void addBubble() {
        if (!Settings.canDrawOverlays(this)) return;
        wm = (WindowManager) getSystemService(WINDOW_SERVICE);
        int size = dp(56);
        TextView v = new TextView(this);
        v.setText("🎙");
        v.setTextSize(24);
        v.setGravity(Gravity.CENTER);
        GradientDrawable g = new GradientDrawable();
        g.setShape(GradientDrawable.OVAL);
        g.setColors(new int[]{0xFF4F7CFF, 0xFFA45BF0});
        v.setBackground(g);
        final WindowManager.LayoutParams p = new WindowManager.LayoutParams(size, size,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                PixelFormat.TRANSLUCENT);
        p.gravity = Gravity.TOP | Gravity.START;
        p.x = dp(8);
        p.y = dp(200);
        v.setOnTouchListener(new View.OnTouchListener() {
            float dx, dy;
            int sx, sy;
            boolean moved;

            @Override
            public boolean onTouch(View view, MotionEvent e) {
                switch (e.getAction()) {
                    case MotionEvent.ACTION_DOWN:
                        sx = p.x; sy = p.y; dx = e.getRawX(); dy = e.getRawY(); moved = false;
                        return true;
                    case MotionEvent.ACTION_MOVE:
                        float mx = e.getRawX() - dx, my = e.getRawY() - dy;
                        if (Math.abs(mx) > 10 || Math.abs(my) > 10) moved = true;
                        if (moved) {
                            p.x = (int) (sx + mx);
                            p.y = (int) (sy + my);
                            wm.updateViewLayout(view, p);
                        }
                        return true;
                    case MotionEvent.ACTION_UP:
                        if (!moved) launchAssistant();
                        return true;
                }
                return false;
            }
        });
        wm.addView(v, p);
        bubble = v;
    }

    private void launchAssistant() {
        Bridge.pendingAuto = true;
        startActivity(new Intent(this, MainActivity.class).putExtra("autoListen", true)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP | Intent.FLAG_ACTIVITY_CLEAR_TOP));
    }

    @Override
    public void onDestroy() {
        running = false;
        if (bubble != null && wm != null) {
            try { wm.removeView(bubble); } catch (Exception ignored) {}
            bubble = null;
        }
        stopForeground(true);
        super.onDestroy();
    }
}
