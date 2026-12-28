package com.sohammedialabs.drift;

import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import android.webkit.JavascriptInterface;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/**
 * Player names and best scores, kept in a private SQLite database
 * (drift.db) inside the app's own storage. Nothing ever leaves the phone;
 * uninstalling the app or clearing its storage deletes it.
 *
 * Exposed to the page as window.DriftStore.
 */
public class ScoreStore extends SQLiteOpenHelper {
    private static final String DB_NAME = "drift.db";
    private static final int DB_VERSION = 1;
    private static final int MAX_NAME = 20;

    public ScoreStore(Context context) {
        super(context.getApplicationContext(), DB_NAME, null, DB_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE players ("
                + " name TEXT PRIMARY KEY COLLATE NOCASE,"
                + " gentle INTEGER NOT NULL DEFAULT 0,"
                + " brisk INTEGER NOT NULL DEFAULT 0,"
                + " updated INTEGER NOT NULL DEFAULT 0)");
        db.execSQL("CREATE TABLE prefs (k TEXT PRIMARY KEY, v TEXT)");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) { }

    private static String clean(String name) {
        if (name == null) return "Player";
        String s = name.replaceAll("\\s+", " ").trim();
        if (s.length() > MAX_NAME) s = s.substring(0, MAX_NAME);
        return s.isEmpty() ? "Player" : s;
    }

    /** Only these two column names can ever reach the SQL. */
    private static String column(String pace) {
        return "brisk".equals(pace) ? "brisk" : "gentle";
    }

    @JavascriptInterface
    public synchronized String getLastName() {
        Cursor c = getReadableDatabase().rawQuery("SELECT v FROM prefs WHERE k = 'last_name'", null);
        try { return c.moveToFirst() ? c.getString(0) : ""; } finally { c.close(); }
    }

    @JavascriptInterface
    public synchronized void setLastName(String name) {
        String n = clean(name);
        SQLiteDatabase db = getWritableDatabase();
        db.execSQL("INSERT OR REPLACE INTO prefs (k, v) VALUES ('last_name', ?)", new Object[] { n });
        db.execSQL("INSERT OR IGNORE INTO players (name) VALUES (?)", new Object[] { n });
        db.execSQL("UPDATE players SET updated = ? WHERE name = ?",
                new Object[] { System.currentTimeMillis(), n });
    }

    /** All saved players, most recently played first, as a JSON array. */
    @JavascriptInterface
    public synchronized String getPlayers() {
        JSONArray out = new JSONArray();
        Cursor c = getReadableDatabase().rawQuery(
                "SELECT name, gentle, brisk FROM players ORDER BY updated DESC, name COLLATE NOCASE", null);
        try {
            while (c.moveToNext()) {
                JSONObject o = new JSONObject();
                o.put("name", c.getString(0));
                o.put("gentle", c.getInt(1));
                o.put("brisk", c.getInt(2));
                out.put(o);
            }
        } catch (JSONException e) {
            // ignore: return whatever was collected
        } finally {
            c.close();
        }
        return out.toString();
    }

    @JavascriptInterface
    public synchronized int getBest(String name, String pace) {
        Cursor c = getReadableDatabase().rawQuery(
                "SELECT " + column(pace) + " FROM players WHERE name = ?", new String[] { clean(name) });
        try { return c.moveToFirst() ? c.getInt(0) : 0; } finally { c.close(); }
    }

    /** Saves the score if it beats this player's best for that pace. */
    @JavascriptInterface
    public synchronized boolean submitScore(String name, String pace, int score) {
        if (score <= 0) return false;
        String n = clean(name);
        SQLiteDatabase db = getWritableDatabase();
        db.execSQL("INSERT OR IGNORE INTO players (name) VALUES (?)", new Object[] { n });
        if (score <= getBest(n, pace)) return false;
        db.execSQL("UPDATE players SET " + column(pace) + " = ?, updated = ? WHERE name = ?",
                new Object[] { score, System.currentTimeMillis(), n });
        return true;
    }
}
