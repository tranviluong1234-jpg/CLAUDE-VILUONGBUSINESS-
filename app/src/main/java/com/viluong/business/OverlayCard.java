package com.viluong.business;

import android.content.Context;
import android.content.Intent;
import android.graphics.PixelFormat;
import android.graphics.drawable.GradientDrawable;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

/** The noi tren moi man hinh khi phat hien tien coc. Co nut X, tu dong tat sau 60 giay. */
final class OverlayCard {
    private static View cur;
    private static final Handler H = new Handler(Looper.getMainLooper());

    private OverlayCard() {}

    private static int dp(Context c, int v) {
        return (int) (v * c.getResources().getDisplayMetrics().density);
    }

    static void show(final Context c, final String app, final String title, final String body) {
        H.post(() -> {
            if (!Settings.canDrawOverlays(c)) return;
            dismiss(c);
            LinearLayout card = new LinearLayout(c);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setPadding(dp(c, 16), dp(c, 14), dp(c, 16), dp(c, 14));
            GradientDrawable bg = new GradientDrawable();
            bg.setColor(0xF5FFFFFF);
            bg.setCornerRadius(dp(c, 22));
            bg.setStroke(dp(c, 2), 0xFF4F7CFF);
            card.setBackground(bg);

            LinearLayout head = new LinearLayout(c);
            head.setOrientation(LinearLayout.HORIZONTAL);
            TextView tag = new TextView(c);
            tag.setText("ĐÃ PHÁT HIỆN · " + app);
            tag.setTextColor(0xFF4F7CFF);
            tag.setTextSize(12);
            tag.setTypeface(null, android.graphics.Typeface.BOLD);
            head.addView(tag, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
            TextView x = new TextView(c);
            x.setText("✕");
            x.setTextSize(18);
            x.setTextColor(0xFF333333);
            x.setPadding(dp(c, 12), 0, 0, 0);
            x.setOnClickListener(v -> dismiss(c));
            head.addView(x);
            card.addView(head);

            TextView msg = new TextView(c);
            msg.setText((title.isEmpty() ? "" : title + ": ") + body + "\nBạn có muốn tạo đơn không?");
            msg.setTextColor(0xFF10203A);
            msg.setTextSize(15);
            msg.setMaxLines(7);
            msg.setPadding(0, dp(c, 6), 0, dp(c, 10));
            card.addView(msg);

            LinearLayout row = new LinearLayout(c);
            row.setOrientation(LinearLayout.HORIZONTAL);
            Button ok = new Button(c);
            ok.setText("Tạo đơn");
            ok.setOnClickListener(v -> {
                dismiss(c);
                Intent i = new Intent(c, MainActivity.class)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP | Intent.FLAG_ACTIVITY_CLEAR_TOP)
                        .putExtra("openInbox", true);
                c.startActivity(i);
            });
            Button later = new Button(c);
            later.setText("Để sau");
            later.setOnClickListener(v -> dismiss(c));
            row.addView(ok, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
            row.addView(later, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
            card.addView(row);

            WindowManager wm = (WindowManager) c.getSystemService(Context.WINDOW_SERVICE);
            WindowManager.LayoutParams p = new WindowManager.LayoutParams(
                    c.getResources().getDisplayMetrics().widthPixels - dp(c, 24),
                    WindowManager.LayoutParams.WRAP_CONTENT,
                    WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
                    PixelFormat.TRANSLUCENT);
            p.gravity = Gravity.TOP | Gravity.CENTER_HORIZONTAL;
            p.y = dp(c, 48);
            try {
                wm.addView(card, p);
                cur = card;
                H.postDelayed(() -> dismiss(c), 60000);
            } catch (Exception ignored) {
            }
        });
    }

    static void dismiss(Context c) {
        if (cur != null) {
            try {
                ((WindowManager) c.getSystemService(Context.WINDOW_SERVICE)).removeView(cur);
            } catch (Exception ignored) {
            }
            cur = null;
        }
    }
}
