package com.viluong.business;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.provider.Settings;

/** Khoi dong lai nut tro ly noi sau khi khoi dong may (neu nguoi dung da bat). */
public class BootReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context c, Intent i) {
        try {
            if (c.getSharedPreferences("prefs", Context.MODE_PRIVATE).getBoolean("bubble", false) && Settings.canDrawOverlays(c)) {
                c.startForegroundService(new Intent(c, OverlayService.class));
            }
        } catch (Exception ignored) {
        }
    }
}
