package com.viluong.business;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import org.json.JSONArray;
import org.json.JSONObject;

/** SQLite: hang doi thong bao Android nhan duoc khi ung dung dong. */
final class Db extends SQLiteOpenHelper {
    private static Db inst;

    static synchronized Db get(Context c) {
        if (inst == null) inst = new Db(c.getApplicationContext());
        return inst;
    }

    private Db(Context c) { super(c, "viluong.db", null, 1); }

    @Override public void onCreate(SQLiteDatabase d) {
        d.execSQL("CREATE TABLE notifs(id INTEGER PRIMARY KEY AUTOINCREMENT,pkg TEXT,app TEXT,title TEXT,body TEXT,t INTEGER,rd INTEGER DEFAULT 0,pulled INTEGER DEFAULT 0)");
    }

    @Override public void onUpgrade(SQLiteDatabase d, int o, int n) {}

    synchronized void add(String pkg, String app, String title, String body, long t, boolean read) {
        ContentValues v = new ContentValues();
        v.put("pkg", pkg); v.put("app", app); v.put("title", title); v.put("body", body);
        v.put("t", t); v.put("rd", read ? 1 : 0);
        getWritableDatabase().insert("notifs", null, v);
    }

    /** Tra ve cac thong bao chua chuyen cho giao dien va danh dau da chuyen. */
    synchronized String pull() {
        JSONArray a = new JSONArray();
        SQLiteDatabase d = getWritableDatabase();
        try (Cursor c = d.rawQuery("SELECT id,pkg,app,title,body,t,rd FROM notifs WHERE pulled=0 ORDER BY id", null)) {
            while (c.moveToNext()) {
                JSONObject o = new JSONObject();
                o.put("id", c.getLong(0)); o.put("pkg", c.getString(1)); o.put("app", c.getString(2));
                o.put("title", c.getString(3)); o.put("text", c.getString(4));
                o.put("t", c.getLong(5)); o.put("read", c.getInt(6) == 1);
                a.put(o);
            }
        } catch (Exception ignored) {}
        d.execSQL("UPDATE notifs SET pulled=1 WHERE pulled=0");
        d.execSQL("DELETE FROM notifs WHERE pulled=1 AND t<?", new Object[]{System.currentTimeMillis() - 7L * 86400000L});
        return a.toString();
    }
}
