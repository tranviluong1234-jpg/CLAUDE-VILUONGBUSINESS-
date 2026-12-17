package com.viluong.business;

import android.Manifest;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.PowerManager;
import android.print.PrintAttributes;
import android.print.PrintManager;
import android.provider.ContactsContract;
import android.provider.Settings;
import android.speech.RecognitionListener;
import android.speech.RecognizerIntent;
import android.speech.SpeechRecognizer;
import android.webkit.JavascriptInterface;
import android.webkit.WebView;
import android.webkit.WebViewClient;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** window.ViLuongBridge: cau noi giao dien <-> Android Native. */
public class Bridge {
    static volatile boolean pendingAuto;

    private final MainActivity act;
    private SpeechRecognizer rec;
    private int session = 0;
    private String pendingLang;
    private WebView printView;
    private final ExecutorService io = Executors.newSingleThreadExecutor();

    Bridge(MainActivity a) { act = a; }

    // ---------- tien ich ----------
    private void ui(Runnable r) { act.runOnUiThread(r); }

    private boolean hasMic() {
        return act.checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED;
    }

    static JSONObject j(Object... kv) {
        JSONObject o = new JSONObject();
        try {
            for (int i = 0; i + 1 < kv.length; i += 2) o.put((String) kv[i], kv[i + 1]);
        } catch (Exception ignored) {}
        return o;
    }

    private void emit(String type, JSONObject o) { MainActivity.emit(type, o.toString()); }
    private void state(String s) { emit("state", j("state", s, "t", System.currentTimeMillis())); }
    private void fail(String msg) { emit("toast", j("msg", msg)); }

    void shutdown() {
        session++;
        release(rec);
        rec = null;
    }

    private void release(SpeechRecognizer r) {
        if (r == null) return;
        try { r.cancel(); } catch (Exception ignored) {}
        try { r.destroy(); } catch (Exception ignored) {}
    }

    // ---------- trang thai, quyen, cai dat he thong ----------
    @JavascriptInterface
    public boolean consumePendingAutoListen() {
        boolean v = pendingAuto;
        pendingAuto = false;
        return v;
    }

    @JavascriptInterface
    public String getStatusJson() {
        Context c = act;
        String en = Settings.Secure.getString(c.getContentResolver(), "enabled_notification_listeners");
        boolean notif = en != null && en.contains(c.getPackageName());
        boolean post = Build.VERSION.SDK_INT < 33
                || c.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED;
        PowerManager pm = (PowerManager) c.getSystemService(Context.POWER_SERVICE);
        return j("mic", hasMic(), "overlay", Settings.canDrawOverlays(c), "notifAccess", notif, "postNotif", post,
                "battery", pm != null && pm.isIgnoringBatteryOptimizations(c.getPackageName()),
                "recognition", SpeechRecognizer.isRecognitionAvailable(c), "bubble", OverlayService.running).toString();
    }

    @JavascriptInterface
    public void requestMic() {
        ui(() -> {
            List<String> p = new ArrayList<>();
            if (!hasMic()) p.add(Manifest.permission.RECORD_AUDIO);
            if (Build.VERSION.SDK_INT >= 33
                    && act.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED)
                p.add(Manifest.permission.POST_NOTIFICATIONS);
            if (p.isEmpty()) { emit("permission", j("mic", true)); return; }
            act.requestPermissions(p.toArray(new String[0]), 100);
        });
    }

    void onPermissionResult() {
        boolean mic = hasMic();
        emit("permission", j("mic", mic));
        if (mic && pendingLang != null) {
            String l = pendingLang;
            pendingLang = null;
            startInternal(l);
        }
    }

    @JavascriptInterface
    public void openSetting(final String what) {
        ui(() -> {
            String pkg = act.getPackageName();
            Intent i;
            try {
                switch (what) {
                    case "overlay": i = new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:" + pkg)); break;
                    case "notif": i = new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS); break;
                    case "battery": i = new Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:" + pkg)); break;
                    case "tts": i = new Intent("com.android.settings.TTS_SETTINGS"); break;
                    case "assist": i = new Intent(Settings.ACTION_VOICE_INPUT_SETTINGS); break;
                    default: i = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + pkg));
                }
                act.startActivity(i);
            } catch (Exception e) {
                try {
                    act.startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + pkg)));
                } catch (Exception e2) {
                    fail("Không mở được màn hình cài đặt");
                }
            }
        });
    }

    @JavascriptInterface
    public void startBubble() {
        ui(() -> {
            if (!Settings.canDrawOverlays(act)) {
                fail("Cần cấp quyền Hiện trên ứng dụng khác");
                openSetting("overlay");
                return;
            }
            act.startForegroundService(new Intent(act, OverlayService.class));
        });
    }

    @JavascriptInterface
    public void stopBubble() {
        ui(() -> act.startService(new Intent(act, OverlayService.class).setAction("STOP")));
    }

    // ---------- micro native ----------
    @JavascriptInterface
    public void startListening(final String lang) { ui(() -> startInternal(lang)); }

    private void startInternal(String lang) {
        if (!hasMic()) {
            pendingLang = lang;
            requestMic();
            return;
        }
        if (!SpeechRecognizer.isRecognitionAvailable(act)) {
            emit("error", j("name", "not_available", "code", -2));
            return;
        }
        Tts.stop();
        session++;
        release(rec);
        final int sid = session;
        final SpeechRecognizer me = SpeechRecognizer.createSpeechRecognizer(act);
        rec = me;
        me.setRecognitionListener(new RecognitionListener() {
            @Override public void onReadyForSpeech(Bundle b) { if (sid == session) state("ready"); }
            @Override public void onBeginningOfSpeech() { if (sid == session) state("speech"); }
            @Override public void onRmsChanged(float v) {}
            @Override public void onBufferReceived(byte[] b) {}
            @Override public void onEndOfSpeech() { if (sid == session) state("processing"); }
            @Override public void onEvent(int t, Bundle b) {}

            @Override public void onError(int e) {
                if (sid != session) return;
                session++;
                finish(me);
                emit("error", j("name", errName(e), "code", e, "t", System.currentTimeMillis()));
            }

            @Override public void onResults(Bundle b) {
                if (sid != session) return;
                session++;
                finish(me);
                emit("final", j("text", first(b), "t", System.currentTimeMillis()));
            }

            @Override public void onPartialResults(Bundle b) {
                if (sid != session) return;
                String t = first(b);
                if (!t.isEmpty()) emit("partial", j("text", t));
            }
        });
        Intent i = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        i.putExtra(RecognizerIntent.EXTRA_LANGUAGE, lang == null || lang.isEmpty() ? "vi-VN" : lang);
        i.putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true);
        i.putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1);
        i.putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, act.getPackageName());
        me.startListening(i);
        state("started");
    }

    private void finish(final SpeechRecognizer me) {
        act.web.post(() -> {
            release(me);
            if (rec == me) rec = null;
        });
    }

    private static String first(Bundle b) {
        ArrayList<String> l = b == null ? null : b.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
        return (l == null || l.isEmpty() || l.get(0) == null) ? "" : l.get(0);
    }

    private static String errName(int e) {
        switch (e) {
            case 1: return "network_timeout";
            case 2: return "network";
            case 3: return "audio";
            case 4: return "server";
            case 5: return "client";
            case 6: return "speech_timeout";
            case 7: return "no_match";
            case 8: return "busy";
            case 9: return "permission";
            case 10: return "too_many_requests";
            case 11: return "server_disconnected";
            case 12: return "language_not_supported";
            case 13: return "language_unavailable";
            default: return "unknown_" + e;
        }
    }

    @JavascriptInterface
    public void stopListening() {
        ui(() -> {
            session++;
            release(rec);
            rec = null;
            state("stopped");
        });
    }

    // ---------- doc thanh tieng ----------
    @JavascriptInterface
    public void ttsConfig(float vol, float rate, float pitch) { Tts.config(vol, rate, pitch); }

    @JavascriptInterface
    public void speak(final String text, final boolean flush) {
        ui(() -> {
            // Tranh micro thu lai giong cua chinh TTS
            session++;
            release(rec);
            rec = null;
            Tts.speak(act, text, flush);
        });
    }

    @JavascriptInterface
    public void stopSpeak() { Tts.stop(); }

    // ---------- cau hinh doc thong bao, ung dung, thong bao ----------
    @JavascriptInterface
    public void readConfig(String json) {
        act.getSharedPreferences("prefs", Context.MODE_PRIVATE).edit().putString("readcfg", json).apply();
    }

    @JavascriptInterface
    public String appsJson() {
        JSONArray a = new JSONArray();
        Set<String> seen = new HashSet<>();
        try {
            PackageManager pm = act.getPackageManager();
            Intent i = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
            for (ResolveInfo r : pm.queryIntentActivities(i, 0)) {
                ApplicationInfo ai = r.activityInfo.applicationInfo;
                if (ai.packageName.equals(act.getPackageName()) || !seen.add(ai.packageName)) continue;
                a.put(j("pkg", ai.packageName, "label", String.valueOf(r.loadLabel(pm)),
                        "sys", (ai.flags & ApplicationInfo.FLAG_SYSTEM) != 0));
            }
        } catch (Exception ignored) {}
        return a.toString();
    }

    @JavascriptInterface
    public String pullNotifs() { return Db.get(act).pull(); }

    // ---------- luu tru du lieu, sao luu ra may ----------
    @JavascriptInterface
    public void saveState(final String json) {
        io.execute(() -> {
            try {
                File dir = act.getFilesDir();
                File tmp = new File(dir, "state.json.tmp"), dst = new File(dir, "state.json");
                try (FileOutputStream o = new FileOutputStream(tmp)) { o.write(json.getBytes("UTF-8")); o.getFD().sync(); }
                if (dst.exists()) {
                    File bak = new File(dir, "state.bak.json");
                    if (bak.exists()) bak.delete();
                    dst.renameTo(bak);
                }
                tmp.renameTo(dst);
            } catch (Exception e) {
                fail("Lưu dữ liệu lỗi: " + e.getMessage());
            }
        });
    }

    @JavascriptInterface
    public String loadState() {
        File dir = act.getFilesDir();
        for (String n : new String[]{"state.json", "state.bak.json"}) {
            File f = new File(dir, n);
            if (!f.exists()) continue;
            try (FileInputStream in = new FileInputStream(f)) {
                byte[] b = new byte[(int) f.length()];
                int off = 0, r;
                while (off < b.length && (r = in.read(b, off, b.length - off)) > 0) off += r;
                return new String(b, 0, off, "UTF-8");
            } catch (Exception ignored) {}
        }
        return "";
    }

    @JavascriptInterface
    public void exportBackup(final String json) {
        ui(() -> {
            act.pendingExport = json;
            Intent i = new Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("application/json")
                    .putExtra(Intent.EXTRA_TITLE, "vi-luong-backup-" + new SimpleDateFormat("yyyyMMdd-HHmm", Locale.US).format(new Date()) + ".json");
            act.startActivityForResult(i, MainActivity.RC_EXPORT);
        });
    }

    @JavascriptInterface
    public void importBackup() {
        ui(() -> act.startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*"), MainActivity.RC_IMPORT));
    }

    @JavascriptInterface
    public void pickContact() {
        ui(() -> act.startActivityForResult(new Intent(Intent.ACTION_PICK, ContactsContract.CommonDataKinds.Phone.CONTENT_URI), MainActivity.RC_CONTACT));
    }

    // ---------- goi, nhan tin, chia se, mo lien ket, in ----------
    @JavascriptInterface
    public void openUrl(final String u) {
        ui(() -> {
            try { act.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(u)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); }
            catch (Exception e) { fail("Không mở được liên kết"); }
        });
    }

    @JavascriptInterface
    public void dial(final String phone) {
        ui(() -> {
            try { act.startActivity(new Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + phone))); }
            catch (Exception e) { fail("Không mở được trình quay số"); }
        });
    }

    @JavascriptInterface
    public void shareText(final String t) {
        ui(() -> act.startActivity(Intent.createChooser(new Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, t), "Chia sẻ")));
    }

    @JavascriptInterface
    public void copyText(final String t) {
        ui(() -> {
            ClipboardManager cm = (ClipboardManager) act.getSystemService(Context.CLIPBOARD_SERVICE);
            if (cm != null) cm.setPrimaryClip(ClipData.newPlainText("Vi Luong", t));
        });
    }

    @JavascriptInterface
    public void printHtml(final String html) {
        ui(() -> {
            printView = new WebView(act);
            printView.setWebViewClient(new WebViewClient() {
                @Override public void onPageFinished(WebView v, String url) {
                    PrintManager pm = (PrintManager) act.getSystemService(Context.PRINT_SERVICE);
                    if (pm != null) pm.print("Phieu-Vi-Luong", v.createPrintDocumentAdapter("Phieu-Vi-Luong"), new PrintAttributes.Builder().build());
                }
            });
            printView.loadDataWithBaseURL(null, html, "text/html", "utf-8", null);
        });
    }

    // ---------- goi AI (Anthropic API) ----------
    @JavascriptInterface
    public void askAI(final String id, final String key, final String model, final String system, final String messagesJson) {
        new Thread(() -> {
            try {
                JSONObject body = new JSONObject();
                body.put("model", model);
                body.put("max_tokens", 1000);
                body.put("system", system);
                body.put("messages", new JSONArray(messagesJson));
                HttpURLConnection c = (HttpURLConnection) new URL("https://api.anthropic.com/v1/messages").openConnection();
                c.setRequestMethod("POST");
                c.setConnectTimeout(20000);
                c.setReadTimeout(60000);
                c.setDoOutput(true);
                c.setRequestProperty("content-type", "application/json");
                c.setRequestProperty("x-api-key", key);
                c.setRequestProperty("anthropic-version", "2023-06-01");
                try (OutputStream os = c.getOutputStream()) { os.write(body.toString().getBytes("UTF-8")); }
                int code = c.getResponseCode();
                InputStream is = code < 400 ? c.getInputStream() : c.getErrorStream();
                StringBuilder sb = new StringBuilder();
                try (BufferedReader br = new BufferedReader(new InputStreamReader(is, "UTF-8"))) {
                    String line;
                    while ((line = br.readLine()) != null) sb.append(line);
                }
                if (code >= 400) {
                    String msg = sb.toString();
                    try { msg = new JSONObject(msg).getJSONObject("error").getString("message"); } catch (Exception ignored) {}
                    emit("ai", j("id", id, "ok", false, "error", "HTTP " + code + ": " + msg));
                    return;
                }
                JSONArray content = new JSONObject(sb.toString()).getJSONArray("content");
                StringBuilder out = new StringBuilder();
                for (int i = 0; i < content.length(); i++) {
                    JSONObject b = content.getJSONObject(i);
                    if ("text".equals(b.optString("type"))) out.append(b.optString("text"));
                }
                emit("ai", j("id", id, "ok", true, "text", out.toString().trim()));
            } catch (Exception e) {
                emit("ai", j("id", id, "ok", false, "error", String.valueOf(e.getMessage())));
            }
        }).start();
    }
}
