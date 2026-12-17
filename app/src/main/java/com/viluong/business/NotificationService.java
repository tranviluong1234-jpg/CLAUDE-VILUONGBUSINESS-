package com.viluong.business;

import android.app.Notification;
import android.content.Context;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.Calendar;
import java.util.HashMap;
import java.util.regex.Pattern;

/** Doc thong bao: loc theo ung dung duoc chon, khung gio, khong doc trung, luu SQLite, doc bang Native TTS. */
public class NotificationService extends NotificationListenerService {
    private static final HashMap<String, Long> SEEN = new HashMap<>();
    private static final Pattern DEPOSIT = Pattern.compile(
            "(cọc|chuyển khoản|biến động số dư|\\+\\s?\\d[\\d.,]{5,})", Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE);

    static JSONObject cfg(Context c) {
        try {
            return new JSONObject(c.getSharedPreferences("prefs", MODE_PRIVATE).getString("readcfg", "{}"));
        } catch (Exception e) {
            return new JSONObject();
        }
    }

    private static boolean has(JSONArray a, String s) {
        if (a == null) return false;
        for (int i = 0; i < a.length(); i++) if (s.equals(a.optString(i))) return true;
        return false;
    }

    static boolean canRead(JSONObject o) {
        if (!o.optBoolean("on", false)) return false;
        Calendar cal = Calendar.getInstance();
        int h = cal.get(Calendar.HOUR_OF_DAY);
        JSONArray hs = o.optJSONArray("hours");
        boolean okHour = false;
        if (hs != null) for (int i = 0; i < hs.length(); i++) if (hs.optInt(i) == h) okHour = true;
        if (!okHour) return false;
        if (o.optBoolean("dndOn", false)) {
            int cur = h * 60 + cal.get(Calendar.MINUTE), a = o.optInt("dndFrom"), b = o.optInt("dndTo");
            boolean in = a <= b ? (cur >= a && cur < b) : (cur >= a || cur < b);
            if (in && !o.optBoolean("dndAllow", false)) return false;
        }
        return true;
    }

    private String label(String pkg) {
        try {
            PackageManager pm = getPackageManager();
            return String.valueOf(pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)));
        } catch (Exception e) {
            return pkg;
        }
    }

    @Override
    public void onNotificationPosted(StatusBarNotification sbn) {
        try {
            String pkg = sbn.getPackageName();
            if (pkg.equals(getPackageName())) return;
            Notification n = sbn.getNotification();
            if ((n.flags & Notification.FLAG_GROUP_SUMMARY) != 0) return;
            if ((n.flags & Notification.FLAG_ONGOING_EVENT) != 0) return;
            JSONObject cfg = cfg(this);
            if (!cfg.optBoolean("on", false) || !has(cfg.optJSONArray("apps"), pkg)) return;

            Bundle ex = n.extras;
            CharSequence ti = ex.getCharSequence(Notification.EXTRA_TITLE);
            CharSequence tx = ex.getCharSequence(Notification.EXTRA_BIG_TEXT);
            if (tx == null) tx = ex.getCharSequence(Notification.EXTRA_TEXT);
            if (tx == null) return;
            String title = ti == null ? "" : ti.toString(), body = tx.toString();

            long now = System.currentTimeMillis();
            String key = pkg + "|" + title + "|" + body;
            synchronized (SEEN) {
                Long t = SEEN.get(key);
                if (t != null && now - t < 8000) return;
                SEEN.put(key, now);
                if (SEEN.size() > 200) SEEN.clear();
            }

            String app = label(pkg);
            boolean bg = !MainActivity.fg, read = false;
            if (bg && canRead(cfg)) {
                Tts.config((float) cfg.optDouble("vol", 1), (float) cfg.optDouble("rate", 1), (float) cfg.optDouble("pitch", 1));
                Tts.speak(this, app + ". " + (title.isEmpty() ? "" : title + ". ") + body, false);
                read = true;
            }
            Db.get(this).add(pkg, app, title, body, now, read);
            MainActivity.emit("notification", "{}");
            if (bg && DEPOSIT.matcher(body).find()) OverlayCard.show(getApplicationContext(), app, title, body);
        } catch (Exception ignored) {
        }
    }
}
