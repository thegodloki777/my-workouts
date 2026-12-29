package com.philip.workout;

import android.content.ContentValues;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import org.json.JSONArray;
import org.json.JSONObject;

/** Export/import of all tables as one JSON document (backup via file picker). */
public class JsonBackup {

    // Measurements are backed up; progress photos are NOT (image files stay
    // on-device only — too large for JSON, and private). Old backups without
    // a "measurements" key still import fine (optJSONArray -> skipped).
    private static final String[] TABLES = {
            "exercises", "days", "day_exercises", "sessions", "session_sets", "bodyweight", "readiness",
            "measurements"
    };

    public static String exportJson(Db db) throws Exception {
        SQLiteDatabase sql = db.getReadableDatabase();
        JSONObject root = new JSONObject();
        root.put("app", "com.philip.workout");
        root.put("version", 2);
        root.put("exported_ms", System.currentTimeMillis());
        for (String table : TABLES) {
            JSONArray arr = new JSONArray();
            Cursor c = sql.rawQuery("SELECT * FROM " + table, null);
            while (c.moveToNext()) {
                JSONObject row = new JSONObject();
                for (int i = 0; i < c.getColumnCount(); i++) {
                    String col = c.getColumnName(i);
                    switch (c.getType(i)) {
                        case Cursor.FIELD_TYPE_INTEGER:
                            row.put(col, c.getLong(i)); break;
                        case Cursor.FIELD_TYPE_FLOAT:
                            row.put(col, c.getDouble(i)); break;
                        case Cursor.FIELD_TYPE_NULL:
                            row.put(col, JSONObject.NULL); break;
                        default:
                            row.put(col, c.getString(i)); break;
                    }
                }
                arr.put(row);
            }
            c.close();
            root.put(table, arr);
        }
        return root.toString(2);
    }

    /** Replaces ALL current data with the backup. Caller must confirm with user first. */
    public static void importJson(Db db, String json) throws Exception {
        JSONObject root = new JSONObject(json);
        if (!"com.philip.workout".equals(root.optString("app"))) {
            throw new IllegalArgumentException("זה לא קובץ גיבוי של האפליקציה");
        }
        SQLiteDatabase sql = db.getWritableDatabase();
        sql.beginTransaction();
        try {
            // delete children first
            for (int i = TABLES.length - 1; i >= 0; i--) {
                sql.delete(TABLES[i], null, null);
            }
            for (String table : TABLES) {
                JSONArray arr = root.optJSONArray(table);
                if (arr == null) continue;
                for (int i = 0; i < arr.length(); i++) {
                    JSONObject row = arr.getJSONObject(i);
                    ContentValues v = new ContentValues();
                    java.util.Iterator<String> keys = row.keys();
                    while (keys.hasNext()) {
                        String col = keys.next();
                        Object val = row.get(col);
                        if (val == JSONObject.NULL) v.putNull(col);
                        else if (val instanceof Number) {
                            // keep integers as integers, reals as reals
                            // (measurement cm/kg values must not truncate)
                            if (val instanceof Double || val instanceof Float
                                    || col.equals("weight") || col.equals("kg")
                                    || col.equals("weight_kg") || col.endsWith("_cm"))
                                v.put(col, ((Number) val).doubleValue());
                            else v.put(col, ((Number) val).longValue());
                        } else v.put(col, String.valueOf(val));
                    }
                    sql.insert(table, null, v);
                }
            }
            // Older backups predate the forearms group (v1.8): put the
            // built-in forearm exercises back if the import removed them.
            Db.ensureBuiltinForearms(sql);
            sql.setTransactionSuccessful();
        } finally {
            sql.endTransaction();
        }
    }
}
