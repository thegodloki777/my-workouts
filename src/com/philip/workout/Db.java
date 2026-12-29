package com.philip.workout;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.util.ArrayList;
import java.util.List;

/**
 * Local SQLite storage. All data stays on the phone; survives app updates
 * (same package + same signing key). Editing the program never touches
 * sessions/session_sets, so history is preserved.
 */
public class Db extends SQLiteOpenHelper {

    public static final String[] MUSCLES = {
            "חזה", "גב", "כתפיים", "יד קדמית", "יד אחורית", "אמות ידיים",
            "ארבע ראשי", "ירך אחורית וישבן", "שוקיים", "בטן"
    };

    /**
     * Display name per Philip's Hebrew muscle-map concept (v1.8). The
     * stored group names stay short (DB/history untouched); screens show
     * these fuller Hebrew names in titles and section headers.
     */
    public static String displayName(String muscle) {
        if (muscle == null) return "";
        if (muscle.equals("יד קדמית")) return "יד קדמית (דו-ראשי)";
        if (muscle.equals("יד אחורית")) return "יד אחורית (תלת-ראשי)";
        if (muscle.equals("ארבע ראשי")) return "ירכיים (ארבע ראשי)";
        if (muscle.equals("שוקיים")) return "שרירי השוקיים";
        return muscle;
    }

    // Sub-filters inside the combined "ירך אחורית וישבן" group (v1.8
    // muscle map: ישבן vs שרירי הירך האחוריים), classified by English
    // name. Unclassified exercises (e.g. Philip's custom ones in this
    // group) appear in BOTH sub-views so nothing gets hidden.
    public static final String SUB_GLUTES = "ישבן";
    public static final String SUB_HAMSTRINGS = "שרירי הירך האחוריים";
    private static final String[] GLUTE_EXERCISES = {
            "Barbell Hip Thrust", "Glute Bridge",
            "Hip Abduction Machine", "Cable Glute Kickback"};
    private static final String[] HAMSTRING_EXERCISES = {
            "Romanian Deadlift", "Dumbbell Romanian Deadlift",
            "Lying Leg Curl", "Seated Leg Curl", "Cable Leg Curl",
            "Good Morning"};

    private static boolean inList(String[] list, String nameEn) {
        if (nameEn == null) return false;
        for (String s : list) if (s.equals(nameEn)) return true;
        return false;
    }

    /** True if the exercise belongs in the given sub-view. */
    public static boolean inSubFilter(String subFilter, String nameEn) {
        if (subFilter == null) return true;
        boolean glute = inList(GLUTE_EXERCISES, nameEn);
        boolean ham = inList(HAMSTRING_EXERCISES, nameEn);
        if (SUB_GLUTES.equals(subFilter)) return glute || !ham;
        if (SUB_HAMSTRINGS.equals(subFilter)) return ham || !glute;
        return true;
    }

    public static final String[] EQUIPMENT = {
            "מוט", "משקולות", "מכונה", "כבל", "משקל גוף", "אחר"
    };

    public static boolean isLowerBody(String muscle) {
        return "ארבע ראשי".equals(muscle)
                || "ירך אחורית וישבן".equals(muscle)
                || "שוקיים".equals(muscle);
    }

    // ---- model holders ----
    public static class Exercise {
        public long id; public String nameHe, nameEn, muscle, equipment, notes; public boolean custom;
    }
    public static class Day {
        public long id; public String name, weekday, focus; public int exerciseCount;
    }
    public static class DayExercise {
        public long id, dayId, exerciseId;
        public String nameHe, nameEn, muscle, equipment;
        public int position, sets, repMin, repMax, restSec;
    }
    public static class SetRow {
        public int setIndex; public double weight; public int reps; public boolean warmup;
    }
    public static class SessionInfo {
        public long id, dayId, dateMs, startedMs, finishedMs; public String dayName; public int setCount;
    }
    public static class ExerciseSession {
        public long sessionId, dateMs; public List<SetRow> sets = new ArrayList<SetRow>();
        /** Top WORKING-set weight (warm-ups excluded). */
        public double topWeight() {
            double m = 0;
            for (SetRow s : sets) if (!s.warmup && s.weight > m) m = s.weight;
            return m;
        }
        /** Best estimated 1RM (Epley) from working sets; 0 if none. */
        public double bestEst1Rm() {
            double m = 0;
            for (SetRow s : sets) {
                if (s.warmup || s.weight <= 0) continue;
                double est = s.weight * (1.0 + s.reps / 30.0);
                if (est > m) m = est;
            }
            return m;
        }
        public List<SetRow> workingSets() {
            List<SetRow> out = new ArrayList<SetRow>();
            for (SetRow s : sets) if (!s.warmup) out.add(s);
            return out;
        }
    }

    private static Db instance;
    public static synchronized Db get(Context ctx) {
        if (instance == null) instance = new Db(ctx.getApplicationContext());
        return instance;
    }

    /** Daily readiness check-in (v1.5 smart coach). Scales are 1..5, higher = better. */
    public static class Readiness {
        public long dateMs; public String dayKey;
        public int sleep, soreness, energy;
        public double score() { return (sleep + soreness + energy) / 3.0; }
    }

    /** Body measurements (v1.6). Any field may be null (not measured that day). */
    public static class Measurement {
        public long id, dateMs;
        public Double weightKg, armCm, chestCm, waistCm, thighCm;
    }

    /** Progress-photo metadata (v1.6); the image file itself lives in
     *  app-internal storage (files/progress_photos/<fileName>), never uploaded. */
    public static class ProgressPhoto {
        public long id, dateMs;
        public String pose, fileName; // pose: חזית / צד / גב
    }

    private Db(Context ctx) {
        super(ctx, "workouts.db", null, 4);
    }

    private static void createMeasurementsTable(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE IF NOT EXISTS measurements(" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, date_ms INTEGER NOT NULL," +
                "weight_kg REAL, arm_cm REAL, chest_cm REAL, waist_cm REAL, thigh_cm REAL)");
    }

    private static void createProgressPhotosTable(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE IF NOT EXISTS progress_photos(" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, date_ms INTEGER NOT NULL," +
                "pose TEXT NOT NULL, file_name TEXT NOT NULL)");
    }

    private static void createReadinessTable(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE IF NOT EXISTS readiness(" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, date_ms INTEGER NOT NULL," +
                "day_key TEXT NOT NULL UNIQUE, sleep INTEGER NOT NULL," +
                "soreness INTEGER NOT NULL, energy INTEGER NOT NULL)");
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE exercises(" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, name_he TEXT NOT NULL," +
                "name_en TEXT, muscle TEXT NOT NULL, equipment TEXT, custom INTEGER DEFAULT 0," +
                "notes TEXT DEFAULT '')");
        db.execSQL("CREATE TABLE days(" +
                "id INTEGER PRIMARY KEY, name TEXT NOT NULL, weekday TEXT, focus TEXT)");
        db.execSQL("CREATE TABLE day_exercises(" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, day_id INTEGER NOT NULL," +
                "exercise_id INTEGER NOT NULL, position INTEGER NOT NULL," +
                "sets INTEGER NOT NULL, rep_min INTEGER NOT NULL, rep_max INTEGER NOT NULL," +
                "rest_sec INTEGER NOT NULL)");
        db.execSQL("CREATE TABLE sessions(" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, day_id INTEGER, day_name TEXT," +
                "date_ms INTEGER NOT NULL, started_ms INTEGER DEFAULT 0," +
                "finished_ms INTEGER DEFAULT 0)");
        db.execSQL("CREATE TABLE bodyweight(" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, date_ms INTEGER NOT NULL, kg REAL NOT NULL)");
        db.execSQL("CREATE TABLE session_sets(" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, session_id INTEGER NOT NULL," +
                "exercise_id INTEGER NOT NULL, exercise_name TEXT, set_index INTEGER NOT NULL," +
                "weight REAL NOT NULL, reps INTEGER NOT NULL, is_warmup INTEGER DEFAULT 0)");
        createReadinessTable(db);
        createMeasurementsTable(db);
        createProgressPhotosTable(db);
        seed(db);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldV, int newV) {
        // v1 -> v2 (app v1.5): add ONLY the readiness table.
        // v2 -> v3 (app v1.6): add ONLY measurements + progress_photos.
        // v3 -> v4 (app v1.8): insert the new forearms library exercises
        // (insert-if-missing by English name; nothing else touched).
        // Existing tables (program, history, notes, bodyweight) untouched.
        if (oldV < 2) createReadinessTable(db);
        if (oldV < 3) {
            createMeasurementsTable(db);
            createProgressPhotosTable(db);
        }
        if (oldV < 4) ensureBuiltinForearms(db);
    }

    @Override
    public void onOpen(SQLiteDatabase db) {
        super.onOpen(db);
        // Idempotent safety net (e.g. restored/imported DBs).
        createReadinessTable(db);
        createMeasurementsTable(db);
        createProgressPhotosTable(db);
        ensureBuiltinForearms(db);
    }

    // ================= seed data =================
    // muscle|Hebrew name|English name|equipment
    private static final String[] SEED_EXERCISES = {
            // חזה
            "חזה|לחיצת חזה במוט|Barbell Bench Press|מוט",
            "חזה|לחיצת חזה במשקולות|Dumbbell Bench Press|משקולות",
            "חזה|לחיצת חזה בשיפוע במשקולות|Incline Dumbbell Press|משקולות",
            "חזה|לחיצת חזה בשיפוע במוט|Incline Barbell Press|מוט",
            "חזה|לחיצת חזה במכונה|Machine Chest Press|מכונה",
            "חזה|פרפר במכונה|Pec Deck Fly|מכונה",
            "חזה|קרוסאובר בכבלים|Cable Crossover|כבל",
            "חזה|פרפר במשקולות|Dumbbell Fly|משקולות",
            "חזה|מקבילים לחזה|Chest Dips|משקל גוף",
            "חזה|שכיבות סמיכה|Push-Ups|משקל גוף",
            // גב
            "גב|דדליפט|Deadlift|מוט",
            "גב|חתירה במוט|Barbell Row|מוט",
            "גב|משיכת פולי עליון|Lat Pulldown|כבל",
            "גב|חתירה בכבל בישיבה|Seated Cable Row|כבל",
            "גב|חתירה במשקולת יד אחת|One-Arm Dumbbell Row|משקולות",
            "גב|מתח|Pull-Ups|משקל גוף",
            "גב|חתירה במכונה|Machine Row|מכונה",
            "גב|משיכת פולי באחיזה צרה|Close-Grip Lat Pulldown|כבל",
            "גב|פולאובר בכבל|Cable Pullover|כבל",
            "גב|חתירת T-Bar|T-Bar Row|מוט",
            // כתפיים
            "כתפיים|לחיצת כתפיים במוט|Overhead Press|מוט",
            "כתפיים|לחיצת כתפיים במשקולות|Dumbbell Shoulder Press|משקולות",
            "כתפיים|הרחקת כתפיים במשקולות|Dumbbell Lateral Raise|משקולות",
            "כתפיים|הרחקת כתפיים בכבל|Cable Lateral Raise|כבל",
            "כתפיים|לחיצת כתפיים במכונה|Machine Shoulder Press|מכונה",
            "כתפיים|הרמה קדמית במשקולות|Front Raise|משקולות",
            "כתפיים|פרפר הפוך במכונה|Reverse Pec Deck|מכונה",
            "כתפיים|פייס פול בכבל|Cable Face Pull|כבל",
            "כתפיים|משיכת סנטר במוט|Upright Row|מוט",
            "כתפיים|הרחקת כתפיים במכונה|Machine Lateral Raise|מכונה",
            // יד קדמית
            "יד קדמית|כפיפת מרפקים במוט|Barbell Curl|מוט",
            "יד קדמית|כפיפת מרפקים במשקולות|Dumbbell Curl|משקולות",
            "יד קדמית|כפיפת פטישים|Hammer Curl|משקולות",
            "יד קדמית|כפיפת מרפקים בכבל|Cable Curl|כבל",
            "יד קדמית|כפיפת מרפקים במוט EZ|EZ-Bar Curl|מוט",
            "יד קדמית|כפיפת מרפקים על ספסל כומר|Preacher Curl|מוט",
            "יד קדמית|כפיפת מרפקים בשיפוע|Incline Dumbbell Curl|משקולות",
            "יד קדמית|כפיפת מרפקים במכונה|Machine Curl|מכונה",
            "יד קדמית|כפיפת ריכוז|Concentration Curl|משקולות",
            // יד אחורית
            "יד אחורית|פשיטת מרפקים בכבל|Cable Triceps Pushdown|כבל",
            "יד אחורית|פשיטת מרפקים מעל הראש בכבל|Overhead Cable Extension|כבל",
            "יד אחורית|לחיצת חזה באחיזה צרה|Close-Grip Bench Press|מוט",
            "יד אחורית|מקבילים ליד אחורית|Triceps Dips|משקל גוף",
            "יד אחורית|סקול קראשר במוט EZ|EZ-Bar Skull Crusher|מוט",
            "יד אחורית|פשיטת מרפקים במשקולת מעל הראש|Dumbbell Overhead Extension|משקולות",
            "יד אחורית|קיקבק במשקולת|Dumbbell Kickback|משקולות",
            "יד אחורית|פשיטת מרפקים במכונה|Machine Triceps Extension|מכונה",
            "יד אחורית|שכיבות סמיכה צמודות|Diamond Push-Ups|משקל גוף",
            // ארבע ראשי
            "ארבע ראשי|סקוואט במוט|Barbell Squat|מוט",
            "ארבע ראשי|לחיצת רגליים|Leg Press|מכונה",
            "ארבע ראשי|פשיטת ברכיים במכונה|Leg Extension|מכונה",
            "ארבע ראשי|סקוואט בולגרי|Bulgarian Split Squat|משקולות",
            "ארבע ראשי|האק סקוואט|Hack Squat|מכונה",
            "ארבע ראשי|לאנג'ים במשקולות|Dumbbell Lunges|משקולות",
            "ארבע ראשי|סקוואט קדמי|Front Squat|מוט",
            "ארבע ראשי|גובלט סקוואט|Goblet Squat|משקולות",
            "ארבע ראשי|עליות מדרגה במשקולות|Dumbbell Step-Up|משקולות",
            "ארבע ראשי|סקוואט בסמית' משין|Smith Machine Squat|מכונה",
            // ירך אחורית וישבן
            "ירך אחורית וישבן|דדליפט רומני|Romanian Deadlift|מוט",
            "ירך אחורית וישבן|כפיפת ברכיים בשכיבה|Lying Leg Curl|מכונה",
            "ירך אחורית וישבן|כפיפת ברכיים בישיבה|Seated Leg Curl|מכונה",
            "ירך אחורית וישבן|היפ תראסט במוט|Barbell Hip Thrust|מוט",
            "ירך אחורית וישבן|גשר ישבן|Glute Bridge|משקל גוף",
            "ירך אחורית וישבן|בוקר טוב במוט|Good Morning|מוט",
            "ירך אחורית וישבן|הרחקת ירך במכונה|Hip Abduction Machine|מכונה",
            "ירך אחורית וישבן|קיקבק ישבן בכבל|Cable Glute Kickback|כבל",
            "ירך אחורית וישבן|דדליפט רומני במשקולות|Dumbbell Romanian Deadlift|משקולות",
            "ירך אחורית וישבן|כפיפת ברכיים בכבל|Cable Leg Curl|כבל",
            // שוקיים
            "שוקיים|הרמת עקבים בעמידה|Standing Calf Raise|מכונה",
            "שוקיים|הרמת עקבים בישיבה|Seated Calf Raise|מכונה",
            "שוקיים|הרמת עקבים בלג פרס|Leg Press Calf Raise|מכונה",
            "שוקיים|הרמת עקבים במשקולות|Dumbbell Calf Raise|משקולות",
            "שוקיים|הרמת עקבים על מדרגה|Step Calf Raise|משקל גוף",
            "שוקיים|הרמת עקבים בסמית' משין|Smith Machine Calf Raise|מכונה",
            "שוקיים|הרמת עקבים ברגל אחת|Single-Leg Calf Raise|משקל גוף",
            "שוקיים|הרמת עקבים בחמור|Donkey Calf Raise|מכונה",
            // בטן
            "בטן|כפיפות בטן בכבל|Cable Crunch|כבל",
            "בטן|הרמת רגליים בתלייה|Hanging Leg Raise|משקל גוף",
            "בטן|כפיפות בטן|Crunches|משקל גוף",
            "בטן|פלאנק|Plank|משקל גוף",
            "בטן|גלגל בטן|Ab Wheel Rollout|אחר",
            "בטן|כפיפות בטן במכונה|Machine Crunch|מכונה",
            "בטן|טוויסט רוסי|Russian Twist|משקולות",
            "בטן|הרמת ברכיים בתלייה|Hanging Knee Raise|משקל גוף",
            "בטן|כפיפות בטן הפוכות|Reverse Crunch|משקל גוף",
            "בטן|פלאנק צידי|Side Plank|משקל גוף",
    };

    // אמות ידיים (v1.8, Philip's Hebrew muscle-map concept). Kept in a
    // separate list so existing installs get them via insert-if-missing
    // migration (ensureBuiltinForearms) without touching anything else.
    // Hammer Curl already lives under יד קדמית — not duplicated here.
    private static final String[] FOREARM_EXERCISES = {
            "אמות ידיים|כפיפת שורש כף היד במשקולת|Dumbbell Wrist Curl|משקולות",
            "אמות ידיים|כפיפת שורש כף היד הפוכה במשקולות|Dumbbell Reverse Wrist Curl|משקולות",
            "אמות ידיים|כפיפת מרפקים באחיזה הפוכה במוט|Reverse Barbell Curl|מוט",
            "אמות ידיים|הליכת חוואי|Farmer's Carry|משקולות",
            "אמות ידיים|תלייה על מוט|Dead Hang|משקל גוף",
            "אמות ידיים|צביטת פלטה|Plate Pinch|אחר",
    };

    private static void insertSeedLine(SQLiteDatabase db, String line) {
        String[] p = line.split("\\|");
        ContentValues v = new ContentValues();
        v.put("muscle", p[0]); v.put("name_he", p[1]);
        v.put("name_en", p[2]); v.put("equipment", p[3]); v.put("custom", 0);
        db.insert("exercises", null, v);
    }

    /**
     * Insert any missing built-in forearm exercises (matched by English
     * name). Idempotent; safe on upgrade, on open, and after importing
     * an older JSON backup that predates the forearms group.
     */
    public static void ensureBuiltinForearms(SQLiteDatabase db) {
        for (String line : FOREARM_EXERCISES) {
            String nameEn = line.split("\\|")[2];
            Cursor c = db.query("exercises", new String[]{"id"}, "name_en=?",
                    new String[]{nameEn}, null, null, null);
            boolean exists = c.moveToFirst();
            c.close();
            if (!exists) insertSeedLine(db, line);
        }
    }

    private void seed(SQLiteDatabase db) {
        db.beginTransaction();
        try {
            for (String line : SEED_EXERCISES) insertSeedLine(db, line);
            for (String line : FOREARM_EXERCISES) insertSeedLine(db, line);
            // Default program on first install: Upper/Lower 4x/week
            // (Sat/Sun/Tue/Wed), fully editable / replaceable via templates.
            insertTemplate(db, Templates.upperLower());
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }

    /** Insert a template's days/exercises. Assumes days/day_exercises are empty. */
    private void insertTemplate(SQLiteDatabase db, Templates.Template t) {
        long dayId = 1;
        for (Templates.DayDef day : t.days) {
            ContentValues dv = new ContentValues();
            dv.put("id", dayId); dv.put("name", day.name);
            dv.put("weekday", day.weekday); dv.put("focus", day.focus);
            db.insert("days", null, dv);
            int pos = 0;
            for (Templates.ExDef ex : day.exercises) {
                long exId = -1;
                Cursor c = db.query("exercises", new String[]{"id"}, "name_en=?",
                        new String[]{ex.nameEn}, null, null, null);
                if (c.moveToFirst()) exId = c.getLong(0);
                c.close();
                if (exId < 0) continue;
                ContentValues v = new ContentValues();
                v.put("day_id", dayId); v.put("exercise_id", exId); v.put("position", pos++);
                v.put("sets", ex.sets); v.put("rep_min", ex.repMin);
                v.put("rep_max", ex.repMax); v.put("rest_sec", ex.restSec);
                db.insert("day_exercises", null, v);
            }
            dayId++;
        }
    }

    /**
     * Apply a template as the current program. Replaces ONLY the program
     * structure (days + day_exercises). Workout history (sessions,
     * session_sets), exercise notes and bodyweight are never touched.
     */
    public void applyTemplate(Templates.Template t) {
        SQLiteDatabase db = getWritableDatabase();
        db.beginTransaction();
        try {
            db.delete("day_exercises", null, null);
            db.delete("days", null, null);
            insertTemplate(db, t);
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }

    // ================= queries =================
    public List<Day> getDays() {
        List<Day> out = new ArrayList<Day>();
        Cursor c = getReadableDatabase().rawQuery(
                "SELECT d.id,d.name,d.weekday,d.focus," +
                "(SELECT COUNT(*) FROM day_exercises de WHERE de.day_id=d.id) " +
                "FROM days d ORDER BY d.id", null);
        while (c.moveToNext()) {
            Day d = new Day();
            d.id = c.getLong(0); d.name = c.getString(1); d.weekday = c.getString(2);
            d.focus = c.getString(3); d.exerciseCount = c.getInt(4);
            out.add(d);
        }
        c.close();
        return out;
    }

    public Day getDay(long dayId) {
        for (Day d : getDays()) if (d.id == dayId) return d;
        return null;
    }

    public List<Exercise> getExercises(String muscleFilter, String search) {
        return getExercises(muscleFilter, search, null);
    }

    /**
     * As above, plus an optional sub-filter inside the combined
     * "ירך אחורית וישבן" group (SUB_GLUTES / SUB_HAMSTRINGS, v1.8).
     */
    public List<Exercise> getExercises(String muscleFilter, String search,
                                       String subFilter) {
        List<Exercise> out = new ArrayList<Exercise>();
        StringBuilder sql = new StringBuilder(
                "SELECT id,name_he,name_en,muscle,equipment,custom,notes FROM exercises WHERE 1=1");
        List<String> args = new ArrayList<String>();
        if (muscleFilter != null) { sql.append(" AND muscle=?"); args.add(muscleFilter); }
        if (search != null && search.trim().length() > 0) {
            sql.append(" AND (name_he LIKE ? OR name_en LIKE ?)");
            String like = "%" + search.trim() + "%";
            args.add(like); args.add(like);
        }
        sql.append(" ORDER BY muscle, name_he");
        Cursor c = getReadableDatabase().rawQuery(sql.toString(),
                args.toArray(new String[args.size()]));
        while (c.moveToNext()) {
            Exercise e = readExercise(c);
            if (inSubFilter(subFilter, e.nameEn)) out.add(e);
        }
        c.close();
        return out;
    }

    public Exercise getExercise(long id) {
        Cursor c = getReadableDatabase().query("exercises", null, "id=?",
                new String[]{String.valueOf(id)}, null, null, null);
        Exercise e = null;
        if (c.moveToFirst()) {
            e = new Exercise();
            e.id = c.getLong(c.getColumnIndexOrThrow("id"));
            e.nameHe = c.getString(c.getColumnIndexOrThrow("name_he"));
            e.nameEn = c.getString(c.getColumnIndexOrThrow("name_en"));
            e.muscle = c.getString(c.getColumnIndexOrThrow("muscle"));
            e.equipment = c.getString(c.getColumnIndexOrThrow("equipment"));
            e.custom = c.getInt(c.getColumnIndexOrThrow("custom")) == 1;
            e.notes = c.getString(c.getColumnIndexOrThrow("notes"));
        }
        c.close();
        return e;
    }

    private Exercise readExercise(Cursor c) {
        Exercise e = new Exercise();
        e.id = c.getLong(0); e.nameHe = c.getString(1); e.nameEn = c.getString(2);
        e.muscle = c.getString(3); e.equipment = c.getString(4); e.custom = c.getInt(5) == 1;
        e.notes = c.getString(6);
        return e;
    }

    public long addCustomExercise(String nameHe, String nameEn, String muscle, String equipment) {
        ContentValues v = new ContentValues();
        v.put("name_he", nameHe); v.put("name_en", nameEn);
        v.put("muscle", muscle); v.put("equipment", equipment); v.put("custom", 1);
        return getWritableDatabase().insert("exercises", null, v);
    }

    public List<DayExercise> getDayExercises(long dayId) {
        List<DayExercise> out = new ArrayList<DayExercise>();
        Cursor c = getReadableDatabase().rawQuery(
                "SELECT de.id,de.day_id,de.exercise_id,de.position,de.sets,de.rep_min,de.rep_max,de.rest_sec," +
                "e.name_he,e.name_en,e.muscle,e.equipment " +
                "FROM day_exercises de JOIN exercises e ON e.id=de.exercise_id " +
                "WHERE de.day_id=? ORDER BY de.position", new String[]{String.valueOf(dayId)});
        while (c.moveToNext()) {
            DayExercise de = new DayExercise();
            de.id = c.getLong(0); de.dayId = c.getLong(1); de.exerciseId = c.getLong(2);
            de.position = c.getInt(3); de.sets = c.getInt(4); de.repMin = c.getInt(5);
            de.repMax = c.getInt(6); de.restSec = c.getInt(7);
            de.nameHe = c.getString(8); de.nameEn = c.getString(9);
            de.muscle = c.getString(10); de.equipment = c.getString(11);
            out.add(de);
        }
        c.close();
        return out;
    }

    public boolean dayHasExercise(long dayId, long exerciseId) {
        Cursor c = getReadableDatabase().query("day_exercises", new String[]{"id"},
                "day_id=? AND exercise_id=?",
                new String[]{String.valueOf(dayId), String.valueOf(exerciseId)},
                null, null, null);
        boolean has = c.moveToFirst();
        c.close();
        return has;
    }

    public void addToDay(long dayId, long exerciseId) {
        SQLiteDatabase db = getWritableDatabase();
        Cursor c = db.rawQuery("SELECT COALESCE(MAX(position),-1)+1 FROM day_exercises WHERE day_id=?",
                new String[]{String.valueOf(dayId)});
        int pos = c.moveToFirst() ? c.getInt(0) : 0;
        c.close();
        ContentValues v = new ContentValues();
        v.put("day_id", dayId); v.put("exercise_id", exerciseId); v.put("position", pos);
        v.put("sets", 3); v.put("rep_min", 8); v.put("rep_max", 12); v.put("rest_sec", 90);
        db.insert("day_exercises", null, v);
    }

    public void removeFromDay(long dayExerciseId) {
        getWritableDatabase().delete("day_exercises", "id=?",
                new String[]{String.valueOf(dayExerciseId)});
    }

    public void updateDayExercise(long id, int sets, int repMin, int repMax, int restSec) {
        ContentValues v = new ContentValues();
        v.put("sets", sets); v.put("rep_min", repMin); v.put("rep_max", repMax);
        v.put("rest_sec", restSec);
        getWritableDatabase().update("day_exercises", v, "id=?",
                new String[]{String.valueOf(id)});
    }

    /** Swap positions of two day_exercises rows (reorder up/down). */
    public void swapPositions(DayExercise a, DayExercise b) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues va = new ContentValues(); va.put("position", b.position);
        ContentValues vb = new ContentValues(); vb.put("position", a.position);
        db.update("day_exercises", va, "id=?", new String[]{String.valueOf(a.id)});
        db.update("day_exercises", vb, "id=?", new String[]{String.valueOf(b.id)});
    }

    /** Most recent logged sets for an exercise (empty list if never logged). */
    /** Last session's WORKING sets (warm-ups excluded) for prefilling. */
    public List<SetRow> lastSetsFor(long exerciseId) {
        List<ExerciseSession> hist = historyFor(exerciseId);
        if (hist.isEmpty()) return new ArrayList<SetRow>();
        return hist.get(hist.size() - 1).workingSets();
    }

    public void setExerciseNotes(long exerciseId, String notes) {
        ContentValues v = new ContentValues();
        v.put("notes", notes == null ? "" : notes);
        getWritableDatabase().update("exercises", v, "id=?",
                new String[]{String.valueOf(exerciseId)});
    }

    /** Full history for an exercise, oldest first. */
    public List<ExerciseSession> historyFor(long exerciseId) {
        List<ExerciseSession> out = new ArrayList<ExerciseSession>();
        Cursor c = getReadableDatabase().rawQuery(
                "SELECT ss.session_id, s.date_ms, ss.set_index, ss.weight, ss.reps, ss.is_warmup " +
                "FROM session_sets ss JOIN sessions s ON s.id=ss.session_id " +
                "WHERE ss.exercise_id=? ORDER BY s.date_ms, ss.session_id, ss.set_index",
                new String[]{String.valueOf(exerciseId)});
        ExerciseSession cur = null;
        while (c.moveToNext()) {
            long sid = c.getLong(0);
            if (cur == null || cur.sessionId != sid) {
                cur = new ExerciseSession();
                cur.sessionId = sid; cur.dateMs = c.getLong(1);
                out.add(cur);
            }
            SetRow r = new SetRow();
            r.setIndex = c.getInt(2); r.weight = c.getDouble(3); r.reps = c.getInt(4);
            r.warmup = c.getInt(5) == 1;
            cur.sets.add(r);
        }
        c.close();
        return out;
    }

    /**
     * Save a finished session.
     * rows: exerciseId, exerciseName, setIndex, weight, reps, isWarmup(Boolean).
     */
    public long saveSession(long dayId, String dayName, List<Object[]> rows, long startedMs) {
        SQLiteDatabase db = getWritableDatabase();
        db.beginTransaction();
        try {
            ContentValues sv = new ContentValues();
            long now = System.currentTimeMillis();
            sv.put("day_id", dayId); sv.put("day_name", dayName);
            sv.put("date_ms", now);
            sv.put("started_ms", startedMs);
            sv.put("finished_ms", now);
            long sessionId = db.insert("sessions", null, sv);
            for (Object[] r : rows) {
                ContentValues v = new ContentValues();
                v.put("session_id", sessionId);
                v.put("exercise_id", (Long) r[0]);
                v.put("exercise_name", (String) r[1]);
                v.put("set_index", (Integer) r[2]);
                v.put("weight", (Double) r[3]);
                v.put("reps", (Integer) r[4]);
                v.put("is_warmup", (r.length > 5 && Boolean.TRUE.equals(r[5])) ? 1 : 0);
                db.insert("session_sets", null, v);
            }
            db.setTransactionSuccessful();
            return sessionId;
        } finally {
            db.endTransaction();
        }
    }

    public List<SessionInfo> getSessions() {
        List<SessionInfo> out = new ArrayList<SessionInfo>();
        Cursor c = getReadableDatabase().rawQuery(
                "SELECT s.id,s.day_id,s.day_name,s.date_ms,s.started_ms,s.finished_ms," +
                "(SELECT COUNT(*) FROM session_sets ss WHERE ss.session_id=s.id AND ss.is_warmup=0) " +
                "FROM sessions s ORDER BY s.date_ms DESC", null);
        while (c.moveToNext()) {
            SessionInfo s = new SessionInfo();
            s.id = c.getLong(0); s.dayId = c.getLong(1); s.dayName = c.getString(2);
            s.dateMs = c.getLong(3); s.startedMs = c.getLong(4); s.finishedMs = c.getLong(5);
            s.setCount = c.getInt(6);
            out.add(s);
        }
        c.close();
        return out;
    }

    /** Detail lines for one session: "exercise — 60×8, 60×8" grouped in order. */
    public List<String> sessionDetail(long sessionId) {
        List<String> out = new ArrayList<String>();
        Cursor c = getReadableDatabase().query("session_sets",
                new String[]{"exercise_name", "weight", "reps", "is_warmup"},
                "session_id=?", new String[]{String.valueOf(sessionId)},
                null, null, "id");
        String curName = null; StringBuilder sb = null;
        while (c.moveToNext()) {
            String name = c.getString(0);
            if (curName == null || !curName.equals(name)) {
                if (sb != null) out.add(sb.toString());
                curName = name;
                sb = new StringBuilder(name).append(": ");
            } else {
                sb.append(", ");
            }
            if (c.getInt(3) == 1) sb.append("(חימום) ");
            sb.append(Ui.weightReps(c.getDouble(1), c.getInt(2)));
        }
        if (sb != null) out.add(sb.toString());
        c.close();
        return out;
    }

    public void deleteSession(long sessionId) {
        SQLiteDatabase db = getWritableDatabase();
        db.delete("session_sets", "session_id=?", new String[]{String.valueOf(sessionId)});
        db.delete("sessions", "id=?", new String[]{String.valueOf(sessionId)});
    }

    /** Exercises that have at least one logged session, with last top weight. */
    public List<Object[]> exercisesWithHistory() {
        List<Object[]> out = new ArrayList<Object[]>();
        Cursor c = getReadableDatabase().rawQuery(
                "SELECT e.id,e.name_he,e.muscle,COUNT(DISTINCT ss.session_id)," +
                "MAX(CASE WHEN ss.is_warmup=0 THEN ss.weight END) " +
                "FROM exercises e JOIN session_sets ss ON ss.exercise_id=e.id " +
                "GROUP BY e.id ORDER BY e.muscle,e.name_he", null);
        while (c.moveToNext()) {
            out.add(new Object[]{c.getLong(0), c.getString(1), c.getString(2),
                    c.getInt(3), c.getDouble(4)});
        }
        c.close();
        return out;
    }

    /**
     * Progressive-overload suggestion text, or null if no history.
     * targetSets/repMin/repMax come from the current program if known (pass -1 if not).
     */
    public String suggestionFor(long exerciseId, int targetSets, int repMin, int repMax) {
        Exercise ex = getExercise(exerciseId);
        List<ExerciseSession> hist = historyFor(exerciseId);
        if (ex == null || hist.isEmpty()) return null;
        ExerciseSession last = hist.get(hist.size() - 1);
        List<SetRow> work = last.workingSets();
        double top = last.topWeight();
        if (top <= 0) return "בפעם הקודמת: משקל גוף — נסה להוסיף חזרה או שתיים.";
        double inc = isLowerBody(ex.muscle) ? 5.0 : 2.5;
        if (targetSets > 0 && repMax > 0) {
            boolean allTop = work.size() >= targetSets;
            boolean missed = false;
            for (SetRow s : work) {
                if (s.reps < repMax) allTop = false;
                if (s.reps < repMin) missed = true;
            }
            if (allTop) return "כל הסטים הגיעו ל־" + repMax + " חזרות 💪 נסה "
                    + Ui.fmtWeight(top + inc) + " ק\"ג בפעם הבאה.";
            if (missed) return "עוד לא הגעת לטווח — הישאר על "
                    + Ui.fmtWeight(top) + " ק\"ג ונסה להוסיף חזרות.";
            return "הישאר על " + Ui.fmtWeight(top) + " ק\"ג ונסה להגיע ל־"
                    + repMax + " חזרות בכל הסטים.";
        }
        return "בפעם הקודמת הרמת עד " + Ui.fmtWeight(top) + " ק\"ג.";
    }

    /** Current program target for an exercise (first day containing it), or null. */
    public DayExercise programTargetFor(long exerciseId) {
        for (Day d : getDays()) {
            for (DayExercise de : getDayExercises(d.id)) {
                if (de.exerciseId == exerciseId) return de;
            }
        }
        return null;
    }

    /** Working sets per muscle group since weekStartMs (warm-ups excluded). */
    public java.util.Map<String, Integer> weeklyVolume(long weekStartMs) {
        java.util.Map<String, Integer> out = new java.util.HashMap<String, Integer>();
        Cursor c = getReadableDatabase().rawQuery(
                "SELECT e.muscle, COUNT(*) FROM session_sets ss " +
                "JOIN sessions s ON s.id=ss.session_id " +
                "JOIN exercises e ON e.id=ss.exercise_id " +
                "WHERE ss.is_warmup=0 AND s.date_ms>=? GROUP BY e.muscle",
                new String[]{String.valueOf(weekStartMs)});
        while (c.moveToNext()) out.put(c.getString(0), c.getInt(1));
        c.close();
        return out;
    }

    public void addBodyweight(double kg) {
        ContentValues v = new ContentValues();
        v.put("date_ms", System.currentTimeMillis());
        v.put("kg", kg);
        getWritableDatabase().insert("bodyweight", null, v);
    }

    /** Bodyweight entries oldest first: [dateMs, kg]. */
    public List<Object[]> bodyweightHistory() {
        List<Object[]> out = new ArrayList<Object[]>();
        Cursor c = getReadableDatabase().query("bodyweight",
                new String[]{"date_ms", "kg"}, null, null, null, null, "date_ms");
        while (c.moveToNext()) out.add(new Object[]{c.getLong(0), c.getDouble(1)});
        c.close();
        return out;
    }

    // ================= readiness (smart coach) =================
    public static String dayKey(long ms) {
        return new java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US)
                .format(new java.util.Date(ms));
    }

    /** Save (or update) today's readiness check-in. Scales 1..5, higher = better. */
    public void saveReadiness(int sleep, int soreness, int energy) {
        SQLiteDatabase db = getWritableDatabase();
        createReadinessTable(db);
        long now = System.currentTimeMillis();
        ContentValues v = new ContentValues();
        v.put("date_ms", now);
        v.put("day_key", dayKey(now));
        v.put("sleep", sleep); v.put("soreness", soreness); v.put("energy", energy);
        db.insertWithOnConflict("readiness", null, v, SQLiteDatabase.CONFLICT_REPLACE);
    }

    /** Today's readiness, or null if he hasn't checked in today. */
    public Readiness readinessToday() {
        SQLiteDatabase db = getReadableDatabase();
        createReadinessTable(db);
        Cursor c = db.query("readiness", null, "day_key=?",
                new String[]{dayKey(System.currentTimeMillis())}, null, null, null);
        Readiness r = null;
        if (c.moveToFirst()) r = readReadiness(c);
        c.close();
        return r;
    }

    /** Readiness entries, newest first. */
    public List<Readiness> readinessHistory() {
        List<Readiness> out = new ArrayList<Readiness>();
        SQLiteDatabase db = getReadableDatabase();
        createReadinessTable(db);
        Cursor c = db.query("readiness", null, null, null, null, null, "date_ms DESC");
        while (c.moveToNext()) out.add(readReadiness(c));
        c.close();
        return out;
    }

    private Readiness readReadiness(Cursor c) {
        Readiness r = new Readiness();
        r.dateMs = c.getLong(c.getColumnIndexOrThrow("date_ms"));
        r.dayKey = c.getString(c.getColumnIndexOrThrow("day_key"));
        r.sleep = c.getInt(c.getColumnIndexOrThrow("sleep"));
        r.soreness = c.getInt(c.getColumnIndexOrThrow("soreness"));
        r.energy = c.getInt(c.getColumnIndexOrThrow("energy"));
        return r;
    }

    // ================= measurements + progress photos (v1.6) =================
    /**
     * Save one measurements entry (any field may be null). A weight entry is
     * also written to the existing bodyweight log so its chart stays in sync.
     */
    public void addMeasurement(Double weightKg, Double armCm, Double chestCm,
                               Double waistCm, Double thighCm) {
        SQLiteDatabase db = getWritableDatabase();
        createMeasurementsTable(db);
        long now = System.currentTimeMillis();
        ContentValues v = new ContentValues();
        v.put("date_ms", now);
        if (weightKg != null) v.put("weight_kg", weightKg);
        if (armCm != null) v.put("arm_cm", armCm);
        if (chestCm != null) v.put("chest_cm", chestCm);
        if (waistCm != null) v.put("waist_cm", waistCm);
        if (thighCm != null) v.put("thigh_cm", thighCm);
        db.insert("measurements", null, v);
        if (weightKg != null) {
            ContentValues bw = new ContentValues();
            bw.put("date_ms", now);
            bw.put("kg", weightKg);
            db.insert("bodyweight", null, bw);
        }
    }

    /** Measurement entries, oldest first. */
    public List<Measurement> measurementsHistory() {
        List<Measurement> out = new ArrayList<Measurement>();
        SQLiteDatabase db = getReadableDatabase();
        createMeasurementsTable(db);
        Cursor c = db.query("measurements", null, null, null, null, null, "date_ms");
        while (c.moveToNext()) {
            Measurement m = new Measurement();
            m.id = c.getLong(c.getColumnIndexOrThrow("id"));
            m.dateMs = c.getLong(c.getColumnIndexOrThrow("date_ms"));
            m.weightKg = nullableDouble(c, "weight_kg");
            m.armCm = nullableDouble(c, "arm_cm");
            m.chestCm = nullableDouble(c, "chest_cm");
            m.waistCm = nullableDouble(c, "waist_cm");
            m.thighCm = nullableDouble(c, "thigh_cm");
            out.add(m);
        }
        c.close();
        return out;
    }

    private static Double nullableDouble(Cursor c, String col) {
        int i = c.getColumnIndexOrThrow(col);
        return c.isNull(i) ? null : c.getDouble(i);
    }

    public void deleteMeasurement(long id) {
        getWritableDatabase().delete("measurements", "id=?",
                new String[]{String.valueOf(id)});
    }

    public long addProgressPhoto(long dateMs, String pose, String fileName) {
        SQLiteDatabase db = getWritableDatabase();
        createProgressPhotosTable(db);
        ContentValues v = new ContentValues();
        v.put("date_ms", dateMs);
        v.put("pose", pose);
        v.put("file_name", fileName);
        return db.insert("progress_photos", null, v);
    }

    /** Progress photos, newest first. */
    public List<ProgressPhoto> progressPhotos() {
        List<ProgressPhoto> out = new ArrayList<ProgressPhoto>();
        SQLiteDatabase db = getReadableDatabase();
        createProgressPhotosTable(db);
        Cursor c = db.query("progress_photos", null, null, null, null, null, "date_ms DESC");
        while (c.moveToNext()) {
            ProgressPhoto ph = new ProgressPhoto();
            ph.id = c.getLong(c.getColumnIndexOrThrow("id"));
            ph.dateMs = c.getLong(c.getColumnIndexOrThrow("date_ms"));
            ph.pose = c.getString(c.getColumnIndexOrThrow("pose"));
            ph.fileName = c.getString(c.getColumnIndexOrThrow("file_name"));
            out.add(ph);
        }
        c.close();
        return out;
    }

    public void deleteProgressPhoto(long id) {
        getWritableDatabase().delete("progress_photos", "id=?",
                new String[]{String.valueOf(id)});
    }

    /**
     * For each session in history (oldest first), true if it set a PR:
     * top working weight above all previous, or best estimated 1RM (Epley)
     * above all previous. First-ever session is not a PR.
     */
    public static List<Boolean> prFlags(List<ExerciseSession> hist) {
        List<Boolean> out = new ArrayList<Boolean>();
        double bestTop = 0, bestEst = 0;
        boolean first = true;
        for (ExerciseSession s : hist) {
            double top = s.topWeight();
            double est = s.bestEst1Rm();
            boolean pr = !first && top > 0 && (top > bestTop || est > bestEst + 0.01);
            out.add(pr);
            if (top > bestTop) bestTop = top;
            if (est > bestEst) bestEst = est;
            first = false;
        }
        return out;
    }
}
