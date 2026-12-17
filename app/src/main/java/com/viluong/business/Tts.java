package com.viluong.business;

import android.content.Context;
import android.media.AudioAttributes;
import android.os.Bundle;
import android.speech.tts.TextToSpeech;
import android.speech.tts.UtteranceProgressListener;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Mot dau moi Native TTS duy nhat: hang doi, chia doan dai, bao idle khi doc xong. */
final class Tts {
    private static TextToSpeech tts;
    private static boolean ready;
    private static float vol = 1f, rate = 1f, pitch = 1f;
    private static int pending = 0;
    private static final List<Object[]> early = new ArrayList<>();

    private Tts() {}

    static synchronized void init(Context c) {
        if (tts != null) return;
        tts = new TextToSpeech(c.getApplicationContext(), status -> {
            synchronized (Tts.class) {
                if (status != TextToSpeech.SUCCESS) {
                    MainActivity.emit("error", "{\"name\":\"tts_init\",\"code\":-3}");
                    return;
                }
                int r = tts.setLanguage(new Locale("vi", "VN"));
                if (r == TextToSpeech.LANG_MISSING_DATA || r == TextToSpeech.LANG_NOT_SUPPORTED) {
                    MainActivity.emit("error", "{\"name\":\"tts_no_vi\",\"code\":-4}");
                }
                tts.setAudioAttributes(new AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ASSISTANT)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build());
                tts.setOnUtteranceProgressListener(new UtteranceProgressListener() {
                    @Override public void onStart(String id) {}
                    @Override public void onDone(String id) { finished(); }
                    @Override public void onError(String id) { finished(); }
                });
                ready = true;
                for (Object[] e : early) speakNow((String) e[0], (Boolean) e[1]);
                early.clear();
            }
        });
    }

    private static synchronized void finished() {
        if (pending > 0) pending--;
        if (pending == 0) MainActivity.emit("tts", "{\"state\":\"idle\"}");
    }

    static synchronized void config(float v, float r, float p) {
        vol = Math.max(0f, Math.min(1f, v));
        rate = Math.max(0.3f, Math.min(2f, r));
        pitch = Math.max(0.3f, Math.min(2f, p));
        if (ready) {
            tts.setSpeechRate(rate);
            tts.setPitch(pitch);
        }
    }

    static synchronized void speak(Context c, String text, boolean flush) {
        if (text == null || text.trim().isEmpty()) return;
        init(c);
        if (ready) speakNow(text, flush);
        else early.add(new Object[]{text, flush});
    }

    private static void speakNow(String text, boolean flush) {
        tts.setSpeechRate(rate);
        tts.setPitch(pitch);
        int max = Math.max(500, TextToSpeech.getMaxSpeechInputLength() - 100);
        if (flush) {
            tts.stop();
            pending = 0;
        }
        boolean first = true;
        for (String part : chunks(text, max)) {
            Bundle b = new Bundle();
            b.putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, vol);
            pending++;
            int res = tts.speak(part, (flush && first) ? TextToSpeech.QUEUE_FLUSH : TextToSpeech.QUEUE_ADD,
                    b, "u" + System.nanoTime());
            first = false;
            if (res != TextToSpeech.SUCCESS) pending--;
        }
    }

    /** Chia theo dau cau, khong cat noi dung. */
    private static List<String> chunks(String t, int max) {
        List<String> out = new ArrayList<>();
        StringBuilder sb = new StringBuilder();
        for (String s : t.split("(?<=[.!?\\n])")) {
            while (s.length() > max) {
                if (sb.length() > 0) { out.add(sb.toString()); sb.setLength(0); }
                out.add(s.substring(0, max));
                s = s.substring(max);
            }
            if (sb.length() + s.length() > max) { out.add(sb.toString()); sb.setLength(0); }
            sb.append(s);
        }
        if (sb.toString().trim().length() > 0) out.add(sb.toString());
        return out;
    }

    static synchronized void stop() {
        if (tts != null) tts.stop();
        pending = 0;
        early.clear();
    }
}
