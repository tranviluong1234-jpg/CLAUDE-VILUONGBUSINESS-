package com.viluong.business;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.provider.ContactsContract;
import android.webkit.GeolocationPermissions;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;

import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;

public class MainActivity extends Activity {
    static final int RC_FILE = 11, RC_EXPORT = 12, RC_IMPORT = 13, RC_CONTACT = 14;
    static volatile MainActivity current;
    static volatile boolean fg;

    WebView web;
    Bridge bridge;
    String pendingExport;
    private ValueCallback<Uri[]> fileCb;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        current = this;
        web = new WebView(this);
        web.setFitsSystemWindows(true);
        setContentView(web);

        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setAllowFileAccess(true);
        s.setGeolocationEnabled(true);
        s.setMediaPlaybackRequiresUserGesture(false);

        bridge = new Bridge(this);
        web.addJavascriptInterface(bridge, "ViLuongBridge");
        web.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest r) {
                String u = r.getUrl().toString();
                if (u.startsWith("file:")) return false;
                bridge.openUrl(u);
                return true;
            }
        });
        web.setWebChromeClient(new WebChromeClient() {
            @Override
            public boolean onShowFileChooser(WebView w, ValueCallback<Uri[]> cb, FileChooserParams p) {
                if (fileCb != null) fileCb.onReceiveValue(null);
                fileCb = cb;
                try {
                    startActivityForResult(p.createIntent(), RC_FILE);
                } catch (Exception e) {
                    fileCb = null;
                    return false;
                }
                return true;
            }

            @Override
            public void onGeolocationPermissionsShowPrompt(String origin, GeolocationPermissions.Callback cb) {
                boolean ok = checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED;
                if (!ok) requestPermissions(new String[]{Manifest.permission.ACCESS_FINE_LOCATION}, 21);
                cb.invoke(origin, ok, false);
            }
        });
        web.loadUrl("file:///android_asset/www/index.html");
        handleIntent(getIntent(), false);
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        handleIntent(intent, true);
    }

    private void handleIntent(Intent intent, boolean pageLoaded) {
        if (intent == null) return;
        if (intent.getBooleanExtra("autoListen", false)) {
            intent.removeExtra("autoListen");
            if (pageLoaded) { Bridge.pendingAuto = false; emit("autoListen", "{}"); }
            else Bridge.pendingAuto = true;
        }
        if (intent.getBooleanExtra("openInbox", false)) {
            intent.removeExtra("openInbox");
            if (pageLoaded) emit("notification", "{}");
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        fg = true;
        emit("resume", "{}");
    }

    @Override
    protected void onPause() {
        fg = false;
        super.onPause();
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == 100 && bridge != null) bridge.onPermissionResult();
    }

    @Override
    protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (req == RC_FILE) {
            if (fileCb != null) {
                fileCb.onReceiveValue(WebChromeClient.FileChooserParams.parseResult(res, data));
                fileCb = null;
            }
            return;
        }
        if (res != RESULT_OK || data == null || data.getData() == null) {
            if (req == RC_EXPORT) pendingExport = null;
            return;
        }
        Uri u = data.getData();
        try {
            if (req == RC_EXPORT) {
                try (OutputStream o = getContentResolver().openOutputStream(u)) {
                    o.write(pendingExport.getBytes("UTF-8"));
                }
                pendingExport = null;
                emit("backup", "{\"ok\":true}");
            } else if (req == RC_IMPORT) {
                try (InputStream in = getContentResolver().openInputStream(u)) {
                    ByteArrayOutputStream bo = new ByteArrayOutputStream();
                    byte[] buf = new byte[8192];
                    int n;
                    while ((n = in.read(buf)) > 0) bo.write(buf, 0, n);
                    emit("restore", "{\"text\":" + JSONObject.quote(bo.toString("UTF-8")) + "}");
                }
            } else if (req == RC_CONTACT) {
                try (Cursor c = getContentResolver().query(u, new String[]{
                        ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME, ContactsContract.CommonDataKinds.Phone.NUMBER}, null, null, null)) {
                    if (c != null && c.moveToFirst()) {
                        emit("contact", Bridge.j("name", c.getString(0), "phone", c.getString(1).replaceAll("[\\s.-]", "")).toString());
                    }
                }
            }
        } catch (Exception e) {
            emit(req == RC_EXPORT ? "backup" : "toast",
                    Bridge.j("ok", false, "err", String.valueOf(e.getMessage()), "msg", "Lỗi: " + e.getMessage()).toString());
        }
    }

    @Override
    public void onBackPressed() {
        moveTaskToBack(true);
    }

    @Override
    protected void onDestroy() {
        if (current == this) current = null;
        if (bridge != null) bridge.shutdown();
        if (web != null) web.destroy();
        super.onDestroy();
    }

    /** Gui su kien tu Java sang JS: window.onNative(type, json) */
    static void emit(String type, String json) {
        final MainActivity a = current;
        if (a == null || a.web == null) return;
        final String js = "window.onNative&&window.onNative(" + JSONObject.quote(type) + "," + json + ")";
        a.runOnUiThread(() -> a.web.evaluateJavascript(js, null));
    }
}
