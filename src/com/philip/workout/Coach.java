package com.philip.workout;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Map;

/**
 * Offline rules-based "smart coach" (מאמן חכם). Analyzes only the data
 * already logged in the app — no network, no cloud AI, no API keys.
 * Suggestions only: it never changes the program or weights by itself.
 * With little/no logged history it says so instead of inventing insights.
 */
public class Coach {

    public static final int LOW = 0, NORMAL = 1, HIGH = 2;

    public static long weekStartMs() {
        Calendar c = Calendar.getInstance();
        c.set(Calendar.HOUR_OF_DAY, 0);
        c.set(Calendar.MINUTE, 0);
        c.set(Calendar.SECOND, 0);
        c.set(Calendar.MILLISECOND, 0);
        int dow = c.get(Calendar.DAY_OF_WEEK); // 1=Sunday (Israel week)
        c.add(Calendar.DAY_OF_MONTH, -(dow - 1));
        return c.getTimeInMillis();
    }

    /** Readiness band from a 1..5 average score (higher = better). */
    public static int band(double score) {
        if (score < 2.5) return LOW;
        if (score >= 4.0) return HIGH;
        return NORMAL;
    }

    /** Short headline for the home coach card. */
    public static String headline(Db db) {
        Db.Readiness r = db.readinessToday();
        List<Db.SessionInfo> sessions = db.getSessions();
        if (r == null) {
            if (sessions.isEmpty()) {
                return "עוד אין מספיק נתונים. תעשה צ׳ק־אין יומי ותרשום כמה אימונים, ואז אתחיל לתת המלצות.";
            }
            return "עוד לא עשית צ׳ק־אין היום. ספר לי איך ישנת ואיך הגוף מרגיש, ואכוון את האימון.";
        }
        switch (band(r.score())) {
            case LOW:
                return "היום עדיף להוריד עומס: פחות סטים, משקל קל יותר, בלי להגיע לכשל.";
            case HIGH:
                return "יום טוב לדחוף קדימה. נסה לשבור שיא בסט העליון של התרגיל הראשון.";
            default:
                return "הגוף במצב טוב. תתאמן כמתוכנן ותנסה להוסיף חזרה או משקל קטן.";
        }
    }

    /** Full readiness recommendation: title + one-sentence why + action. */
    public static String[] readinessAdvice(Db.Readiness r) {
        if (r == null) {
            return new String[]{
                    "עוד לא עשית צ׳ק־אין היום",
                    "בלי לדעת איך ישנת ואיך השרירים מרגישים, קשה לכוון את העומס.",
                    "מלא את שלושת המדדים למעלה וקבל המלצה להיום."};
        }
        String why = "שינה " + Ui.ltr(r.sleep + "/5")
                + " · התאוששות שרירים " + Ui.ltr(r.soreness + "/5")
                + " · אנרגיה " + Ui.ltr(r.energy + "/5") + ".";
        switch (band(r.score())) {
            case LOW:
                String action = "הורד בערך " + Ui.ltr("30%") + " מהסטים או "
                        + Ui.ltr("10%") + " מהמשקל, וסיים כל סט עם עוד "
                        + Ui.ltr("2–3") + " חזרות בכיס.";
                if (r.soreness <= 1) {
                    action += " אם יש כאב חד בשריר, תן לו לנוח היום, ואם זה לא עובר פנה לאיש מקצוע.";
                }
                return new String[]{"יום קל — הגוף מבקש התאוששות", why, action};
            case HIGH:
                return new String[]{"יום חזק — אפשר לדחוף", why,
                        "נסה להעלות משקל בסט העליון של התרגיל הראשון, או לכוון לשיא אישי."};
            default:
                return new String[]{"יום רגיל — כמתוכנן", why,
                        "תעבוד לפי התוכנית ונסה להוסיף חזרה אחת או משקל קטן מהפעם הקודמת."};
        }
    }

    /** Next workout day (same logic as the home "הבא בתור" highlight). */
    public static Db.Day nextDay(Db db) {
        List<Db.Day> days = db.getDays();
        if (days.isEmpty()) return null;
        List<Db.SessionInfo> sessions = db.getSessions(); // newest first
        if (!sessions.isEmpty() && sessions.get(0).dayName != null) {
            for (int i = 0; i < days.size(); i++) {
                if (sessions.get(0).dayName.equals(days.get(i).name)) {
                    return days.get((i + 1) % days.size());
                }
            }
        }
        return days.get(0);
    }

    /**
     * Suggested weight for one exercise today, from last session +
     * progressive-overload rules, adjusted by today's readiness band
     * (pass -1 if no check-in). Returns a Hebrew line, never auto-applied.
     */
    public static String suggestedLine(Db db, Db.DayExercise de, int readinessBand) {
        StringBuilder sb = new StringBuilder();
        sb.append(de.nameHe).append(" — ").append(Ui.setsReps(de.sets, de.repMin, de.repMax));
        List<Db.ExerciseSession> hist = db.historyFor(de.exerciseId);
        if (hist.isEmpty()) {
            sb.append("\nאין עדיין היסטוריה. התחל במשקל נוח שמשאיר עוד "
                    + Ui.ltr("2–3") + " חזרות בכיס.");
            return sb.toString();
        }
        Db.ExerciseSession last = hist.get(hist.size() - 1);
        double top = last.topWeight();
        if (top <= 0) {
            sb.append("\nמשקל גוף. נסה להוסיף חזרה או שתיים מהפעם הקודמת.");
            return sb.toString();
        }
        double inc = Db.isLowerBody(de.muscle) ? 5.0 : 2.5;
        List<Db.SetRow> work = last.workingSets();
        boolean allTop = work.size() >= de.sets;
        boolean missed = false;
        for (Db.SetRow s : work) {
            if (s.reps < de.repMax) allTop = false;
            if (s.reps < de.repMin) missed = true;
        }
        double suggested = allTop ? top + inc : top;
        String note;
        if (allTop) note = "כל הסטים נסגרו בקצה העליון, זמן לעלות.";
        else if (missed) note = "עוד לא הגעת לטווח, הישאר באותו משקל והוסף חזרות.";
        else note = "הישאר באותו משקל ונסה להגיע לקצה העליון של הטווח.";
        if (readinessBand == LOW) {
            suggested = roundHalf(suggested * 0.9);
            note = "לפי הצ׳ק־אין של היום, הורדתי בערך " + Ui.ltr("10%") + " מהמשקל הרגיל.";
        } else if (readinessBand == HIGH && !allTop && !missed) {
            note = "יום חזק. אם הסט הראשון מרגיש קל, נסה " + Ui.ltr(Ui.fmtWeight(top + inc))
                    + " ק\"ג בסט העליון.";
        }
        sb.append("\nמומלץ היום: ").append(Ui.ltr(Ui.fmtWeight(suggested)))
                .append(" ק\"ג. ").append(note);
        return sb.toString();
    }

    private static double roundHalf(double v) {
        return Math.round(v * 2.0) / 2.0;
    }

    // ---- plateau / progress ----
    public static class Insight {
        public String title, body;
        public Insight(String t, String b) { title = t; body = b; }
    }

    /**
     * Exercises stuck across their last 3 logged sessions (no gain in top
     * weight or estimated 1RM), each with one concrete fix. Also returns
     * positive reinforcement for exercises that just progressed.
     */
    public static List<Insight> plateauInsights(Db db) {
        List<Insight> out = new ArrayList<Insight>();
        String[] fixes = {
                "נסה להוסיף סט אחד לתרגיל הזה לשבועיים הקרובים.",
                "נסה לשנות טווח חזרות, למשל לעבוד כבד יותר עם פחות חזרות.",
                "נסה להחליף לווריאציה דומה מהמאגר לכמה שבועות.",
                "נסה שבוע קל בתרגיל הזה, בערך " + Ui.ltr("60%") + " מהמשקל, ואז לחזור."};
        for (Object[] row : db.exercisesWithHistory()) {
            long exId = (Long) row[0];
            String name = (String) row[1];
            List<Db.ExerciseSession> hist = db.historyFor(exId);
            if (hist.size() < 3) continue;
            Db.ExerciseSession a = hist.get(hist.size() - 3);
            Db.ExerciseSession c = hist.get(hist.size() - 1);
            boolean stuck = c.topWeight() <= a.topWeight()
                    && c.bestEst1Rm() <= a.bestEst1Rm() + 0.01
                    && c.topWeight() > 0;
            if (stuck) {
                out.add(new Insight("תקוע: " + name,
                        "אין שיפור במשקל או בחזרות ב־" + Ui.ltr("3") + " האימונים האחרונים. "
                                + fixes[(int) (exId % fixes.length)]));
            }
        }
        return out;
    }

    /** Positive reinforcement: exercises whose latest session was a PR. */
    public static List<String> progressingNames(Db db) {
        List<String> out = new ArrayList<String>();
        for (Object[] row : db.exercisesWithHistory()) {
            List<Db.ExerciseSession> hist = db.historyFor((Long) row[0]);
            if (hist.size() < 2) continue;
            List<Boolean> prs = Db.prFlags(hist);
            if (prs.get(prs.size() - 1)) out.add((String) row[1]);
            if (out.size() >= 3) break;
        }
        return out;
    }

    // ---- weekly volume balance ----
    private static String fixFor(String muscle) {
        if ("חזה".equals(muscle)) return "הוסף פרפר במכונה או שכיבות סמיכה בסוף אימון.";
        if ("גב".equals(muscle)) return "הוסף חתירה בכבל בישיבה או משיכת פולי.";
        if ("כתפיים".equals(muscle)) return "הוסף הרחקות לצדדים, למשל ביום הגוף המלא.";
        if ("יד קדמית".equals(muscle)) return "הוסף כפיפות מרפקים בכבל בסוף האימון.";
        if ("יד אחורית".equals(muscle)) return "הוסף פשיטות מרפקים בכבל בסוף האימון.";
        if ("ארבע ראשי".equals(muscle)) return "הוסף פשיטת ברכיים במכונה או גובלט סקוואט.";
        if ("ירך אחורית וישבן".equals(muscle)) return "הוסף כפיפת ברכיים במכונה או דדליפט רומני קל.";
        if ("שוקיים".equals(muscle)) return "הוסף הרמת עקבים, שוקיים מתאוששות מהר.";
        if ("בטן".equals(muscle)) return "הוסף כפיפות בטן בכבל או הרמת ברכיים בתלייה.";
        if ("אמות ידיים".equals(muscle)) return "הוסף הליכת חוואי או תלייה על מוט בסוף האימון.";
        return "הוסף תרגיל אחד לשריר הזה השבוע.";
    }

    /** Volume-balance lines for this week (empty if no workouts this week). */
    public static List<Insight> volumeInsights(Db db) {
        List<Insight> out = new ArrayList<Insight>();
        long weekStart = weekStartMs();
        int workouts = 0;
        for (Db.SessionInfo s : db.getSessions()) if (s.dateMs >= weekStart) workouts++;
        if (workouts == 0) return out;
        Map<String, Integer> volume = db.weeklyVolume(weekStart);
        for (String muscle : Db.MUSCLES) {
            int sets = volume.containsKey(muscle) ? volume.get(muscle) : 0;
            if (sets > 20) {
                out.add(new Insight("עומס גבוה: " + muscle,
                        "כבר " + Ui.ltr(String.valueOf(sets)) + " סטים השבוע, מעל היעד "
                                + Ui.ltr("10–20") + ". אפשר להוריד סט או שניים ולתת לשריר להתאושש."));
            }
        }
        // Most neglected muscles so far this week (max 3 lines).
        List<String> neglected = new ArrayList<String>();
        for (String muscle : Db.MUSCLES) {
            // Forearms get heavy indirect work from gripping/pulling;
            // never nag about them as "neglected" (v1.8).
            if ("אמות ידיים".equals(muscle)) continue;
            int sets = volume.containsKey(muscle) ? volume.get(muscle) : 0;
            if (sets < 10) neglected.add(muscle + "|" + sets);
        }
        // Sort by sets ascending (simple insertion, tiny list).
        for (int i = 1; i < neglected.size(); i++) {
            String cur = neglected.get(i);
            int curSets = Integer.parseInt(cur.split("\\|")[1]);
            int j = i - 1;
            while (j >= 0 && Integer.parseInt(neglected.get(j).split("\\|")[1]) > curSets) {
                neglected.set(j + 1, neglected.get(j));
                j--;
            }
            neglected.set(j + 1, cur);
        }
        int shown = 0;
        for (String entry : neglected) {
            if (shown >= 3) break;
            String[] p = entry.split("\\|");
            out.add(new Insight("מוזנח עד כה השבוע: " + p[0],
                    "רק " + Ui.ltr(p[1]) + " סטים עד כה, היעד " + Ui.ltr("10–20")
                            + ". " + fixFor(p[0])));
            shown++;
        }
        if (out.isEmpty()) {
            out.add(new Insight("איזון נפח טוב",
                    "כל השרירים בתוך יעד ה־" + Ui.ltr("10–20") + " סטים השבוע. תמשיך ככה."));
        }
        return out;
    }

    // ---- deload ----
    /** Deload suggestion text, or null if not warranted / not enough data. */
    public static String deloadAdvice(Db db) {
        List<Db.SessionInfo> sessions = db.getSessions(); // newest first
        if (sessions.size() < 6) return null;
        long now = System.currentTimeMillis();
        long day = 24L * 60 * 60 * 1000;
        long oldest = sessions.get(sessions.size() - 1).dateMs;
        int recent6w = 0;
        for (Db.SessionInfo s : sessions) if (s.dateMs >= now - 42 * day) recent6w++;
        boolean longStreak = oldest <= now - 42 * day && recent6w >= 12;

        int drops = 0;
        for (Object[] row : db.exercisesWithHistory()) {
            List<Db.ExerciseSession> hist = db.historyFor((Long) row[0]);
            if (hist.size() < 2) continue;
            Db.ExerciseSession last = hist.get(hist.size() - 1);
            Db.ExerciseSession prev = hist.get(hist.size() - 2);
            if (last.dateMs < now - 7 * day) continue;
            if (last.topWeight() > 0 && prev.topWeight() > 0
                    && last.bestEst1Rm() < prev.bestEst1Rm() - 0.01) drops++;
        }
        if (drops >= 3) {
            return "הביצועים ירדו ב־" + Ui.ltr(String.valueOf(drops))
                    + " תרגילים בשבוע האחרון. זה סימן קלאסי לעייפות מצטברת. "
                    + "שקול שבוע דילואד: חצי מהסטים ובערך " + Ui.ltr("60%")
                    + " מהמשקל, ואז לחזור חזק.";
        }
        if (longStreak) {
            return "אתה מתאמן בעקביות כבר מעל " + Ui.ltr("6") + " שבועות. "
                    + "שקול שבוע דילואד בקרוב: חצי מהסטים ובערך " + Ui.ltr("60%")
                    + " מהמשקל, כדי לתת לגוף להתאושש ולהמשיך לעלות.";
        }
        return null;
    }

    // ---- weekly summary ----
    public static String weeklySummary(Db db) {
        long weekStart = weekStartMs();
        int workouts = 0, sets = 0;
        for (Db.SessionInfo s : db.getSessions()) {
            if (s.dateMs >= weekStart) { workouts++; sets += s.setCount; }
        }
        if (workouts == 0) {
            return "עוד לא נרשם אימון השבוע. אחרי האימון הראשון אראה כאן סיכום שבועי.";
        }
        int prs = 0;
        for (Object[] row : db.exercisesWithHistory()) {
            List<Db.ExerciseSession> hist = db.historyFor((Long) row[0]);
            List<Boolean> flags = Db.prFlags(hist);
            for (int i = 0; i < hist.size(); i++) {
                if (flags.get(i) && hist.get(i).dateMs >= weekStart) prs++;
            }
        }
        StringBuilder sb = new StringBuilder();
        sb.append("השבוע: ").append(Ui.ltr(String.valueOf(workouts))).append(" אימונים, ")
                .append(Ui.ltr(String.valueOf(sets))).append(" סטים של עבודה");
        if (prs > 0) sb.append(", ").append(Ui.ltr(String.valueOf(prs))).append(" שיאים אישיים 🏆");
        sb.append(".");
        List<Object[]> bw = db.bodyweightHistory();
        if (bw.size() >= 2) {
            double latest = (Double) bw.get(bw.size() - 1)[1];
            double ref = latest;
            long cutoff = System.currentTimeMillis() - 7L * 24 * 60 * 60 * 1000;
            for (Object[] e : bw) {
                if ((Long) e[0] <= cutoff) ref = (Double) e[1];
            }
            double diff = latest - ref;
            if (Math.abs(diff) >= 0.1) {
                sb.append("\nמשקל גוף: ").append(Ui.ltr(Ui.fmtWeight(latest))).append(" ק\"ג (")
                        .append(diff > 0 ? "עלייה של " : "ירידה של ")
                        .append(Ui.ltr(Ui.fmtWeight(Math.abs(diff)))).append(" ק\"ג).");
            } else {
                sb.append("\nמשקל גוף יציב סביב ").append(Ui.ltr(Ui.fmtWeight(latest))).append(" ק\"ג.");
            }
        }
        // One focus for next week.
        List<Insight> vol = volumeInsights(db);
        String focus = null;
        for (Insight in : vol) {
            if (in.title.startsWith("מוזנח")) {
                focus = "מיקוד לשבוע הבא: לתת יותר נפח ל" + in.title.replace("מוזנח עד כה השבוע: ", "") + ".";
                break;
            }
        }
        if (focus == null) {
            List<Insight> plateaus = plateauInsights(db);
            if (!plateaus.isEmpty()) {
                focus = "מיקוד לשבוע הבא: לשבור את התקיעות ב" 
                        + plateaus.get(0).title.replace("תקוע: ", "") + ".";
            } else {
                focus = "מיקוד לשבוע הבא: להמשיך בעקביות ולנסות להעלות משקל קטן בתרגיל מרכזי אחד.";
            }
        }
        sb.append("\n").append(focus);
        return sb.toString();
    }

    // ---- emphasis from measurements + volume (v1.6) ----
    /**
     * Which muscle to emphasize, from body-measurement changes over ~4-8
     * weeks combined with average weekly volume per muscle. Honest
     * boundary: the app cannot judge growth from a photo (lighting, pose
     * and pump confound everything), so photos are for Philip's own eyes
     * and this call is driven by numbers + logged volume only. Every
     * suggestion states the data behind it. With too little measurement
     * data it says so and what to record instead of inventing a call.
     */
    public static List<Insight> emphasisInsights(Db db) {
        List<Insight> out = new ArrayList<Insight>();
        List<Db.Measurement> ms = db.measurementsHistory(); // oldest first
        java.util.Map<String, Double> avgVol = avgWeeklyVolume(db);

        Db.Measurement latest = ms.isEmpty() ? null : ms.get(ms.size() - 1);
        Db.Measurement base = null;
        if (latest != null) {
            long day = 24L * 60 * 60 * 1000;
            long bestDist = Long.MAX_VALUE;
            for (Db.Measurement m : ms) {
                long ageDays = (latest.dateMs - m.dateMs) / day;
                if (ageDays < 21 || ageDays > 84) continue;
                long dist = Math.abs(ageDays - 42); // prefer ~6 weeks back
                if (dist < bestDist) { bestDist = dist; base = m; }
            }
        }

        if (base == null) {
            String what;
            if (ms.isEmpty()) {
                what = "עוד לא רשמת מדידות. רשום היום משקל, יד, חזה, מותן וירך, וצלם חזית/צד/גב.";
            } else if (ms.size() == 1) {
                what = "יש רק מדידה אחת (" + Ui.fmtDate(ms.get(0).dateMs)
                        + "). צריך מדידה נוספת בעוד " + Ui.ltr("2–4")
                        + " שבועות כדי לראות מגמה.";
            } else {
                what = "המדידות עדיין קרובות מדי בזמן. שינוי אמיתי רואים אחרי "
                        + Ui.ltr("3") + " שבועות לפחות, עדיף " + Ui.ltr("4–8") + ".";
            }
            out.add(new Insight("עוד אין מספיק נתונים לדגש", what
                    + " מדוד וצלם כל " + Ui.ltr("2–4")
                    + " שבועות, באותם תנאים. התמונות בשביל העיניים שלך בהשוואה; "
                    + "הדגש שאמליץ עליו יבוא מהמספרים ומהנפח שרשמת, לא מניחוש מתמונה."));
            addVolumeOnlyEmphasis(out, avgVol, db);
            return out;
        }

        long days = (latest.dateMs - base.dateMs) / (24L * 60 * 60 * 1000);
        String period = Ui.ltr(String.valueOf(Math.max(1, Math.round(days / 7.0))))
                + " שבועות";
        Double dWeight = delta(base.weightKg, latest.weightKg);
        Double dArm = delta(base.armCm, latest.armCm);
        Double dChest = delta(base.chestCm, latest.chestCm);
        Double dWaist = delta(base.waistCm, latest.waistCm);
        Double dThigh = delta(base.thighCm, latest.thighCm);
        String data = measurementDataLine(dWeight, dArm, dChest, dWaist, dThigh, period);

        // Waist growing faster than arm/chest -> surplus may be too big.
        if (dWaist != null && dWaist >= 1.5
                && (dArm == null || dArm < dWaist * 0.5)
                && (dChest == null || dChest < dWaist * 0.5)) {
            out.add(new Insight("דגש: לבדוק את גודל העודף",
                    data + " המותן גדלה מהר יותר מהיד והחזה, אז חלק גדול מהעלייה "
                            + "הוא כנראה לא שריר. שווה לבדוק שהעודף הקלורי לא גדול מדי, "
                            + "שיש מספיק חלבון, ולהוסיף קצת תנועה ביום. לא צריך חיתוך חד, "
                            + "רק למתן את קצב העלייה."));
        }

        // Arm flat while chest (or weight) grows -> arm emphasis.
        boolean upperGrowing = (dChest != null && dChest >= 1.0)
                || (dWeight != null && dWeight >= 1.0);
        if (dArm != null && Math.abs(dArm) <= 0.3 && upperGrowing) {
            double bi = volOf(avgVol, "יד קדמית");
            double tri = volOf(avgVol, "יד אחורית");
            if (bi < 8 || tri < 8) {
                out.add(new Insight("דגש: ידיים",
                        data + " היד לא זזה בזמן שהגוף גדל, והנפח השבועי הממוצע נמוך "
                                + "(יד קדמית " + Ui.ltr(fmt1(bi)) + " סטים, יד אחורית "
                                + Ui.ltr(fmt1(tri)) + " סטים). הוסף " + Ui.ltr("2–3")
                                + " סטים של כפיפות מרפקים ופשיטות בכבל בסוף האימונים, "
                                + "וקרב אותם לכשל."));
            } else {
                out.add(new Insight("דגש: ידיים, אבל לא עוד נפח",
                        data + " היד לא זזה למרות נפח שבועי סביר (יד קדמית "
                                + Ui.ltr(fmt1(bi)) + " סטים, יד אחורית " + Ui.ltr(fmt1(tri))
                                + " סטים). נסה וריאציה אחרת או טווח חזרות אחר לכמה שבועות, "
                                + "ודאג להתקדם במשקל או בחזרות."));
            }
        }

        // Thigh flat while the rest grows + low leg volume -> leg emphasis.
        boolean bodyGrowing = upperGrowing
                || (dArm != null && dArm >= 0.5);
        if (dThigh != null && Math.abs(dThigh) <= 0.3 && bodyGrowing) {
            double quad = volOf(avgVol, "ארבע ראשי");
            double ham = volOf(avgVol, "ירך אחורית וישבן");
            if (quad < 8 || ham < 8) {
                out.add(new Insight("דגש: רגליים",
                        data + " הירך לא זזה בזמן ששאר הגוף גדל, והנפח השבועי הממוצע "
                                + "לרגליים נמוך (ארבע ראשי " + Ui.ltr(fmt1(quad))
                                + " סטים, ירך אחורית " + Ui.ltr(fmt1(ham)) + " סטים). "
                                + "הוסף סט או שניים של פשיטת ברכיים במכונה ודדליפט רומני, "
                                + "או יום רגליים שני קצר."));
            }
        }

        // Side delts: no tape measurement for shoulders, volume is the signal.
        addShoulderEmphasis(out, avgVol, db);

        // Positive: muscle measurements up, waist under control.
        boolean muscleUp = (dArm != null && dArm >= 0.5)
                || (dChest != null && dChest >= 1.0)
                || (dThigh != null && dThigh >= 0.5);
        if (muscleUp && (dWaist == null || dWaist <= 0.5) && out.isEmpty()) {
            out.add(new Insight("זה עובד, תמשיך ככה 💪",
                    data + " מדידות השריר עולות והמותן בשליטה. אין צורך לשנות דגש עכשיו; "
                            + "המשך באותה תוכנית ובאותו קצב, ומדוד שוב בעוד "
                            + Ui.ltr("2–4") + " שבועות."));
        }

        if (out.isEmpty()) {
            out.add(new Insight("אין דגל אדום במדידות",
                    data + " לא רואים שריר שנשאר מאחור או מותן שברחה. המשך בתוכנית, "
                            + "התקדם במשקלים, ומדוד וצלם שוב בעוד " + Ui.ltr("2–4")
                            + " שבועות באותם תנאים."));
        }
        if (out.size() > 4) return new ArrayList<Insight>(out.subList(0, 4));
        return out;
    }

    private static void addVolumeOnlyEmphasis(List<Insight> out,
                                              java.util.Map<String, Double> avgVol,
                                              Db db) {
        if (db.getSessions().size() < 3) return;
        addShoulderEmphasis(out, avgVol, db);
        double bi = volOf(avgVol, "יד קדמית");
        double tri = volOf(avgVol, "יד אחורית");
        if (bi < 6 && tri < 6) {
            out.add(new Insight("לפי הנפח בלבד: ידיים מקבלות מעט",
                    "בשבועות האחרונים ממוצע של " + Ui.ltr(fmt1(bi))
                            + " סטים ליד קדמית ו־" + Ui.ltr(fmt1(tri))
                            + " ליד אחורית בשבוע, מתחת ליעד " + Ui.ltr("10–20")
                            + ". הוסף " + Ui.ltr("2–3") + " סטים של ידיים בסוף האימון."));
        }
    }

    private static void addShoulderEmphasis(List<Insight> out,
                                            java.util.Map<String, Double> avgVol,
                                            Db db) {
        if (db.getSessions().size() < 3) return;
        double sh = volOf(avgVol, "כתפיים");
        if (sh < 8) {
            out.add(new Insight("דגש: כתפיים צדדיות",
                    "אין מדידת סרט לכתפיים, אז מסתכלים על נפח: ממוצע של "
                            + Ui.ltr(fmt1(sh)) + " סטים בשבוע לכתפיים בשבועות האחרונים, "
                            + "מתחת ליעד " + Ui.ltr("10–20")
                            + ". הכתף הצדדית היא זו שנותנת רוחב, אז הוסף הרחקות לצדדים "
                            + Ui.ltr("3") + " סטים, פעמיים בשבוע, קרוב לכשל."));
        }
    }

    /** Average working sets per muscle per week over the last 4 weeks. */
    private static java.util.Map<String, Double> avgWeeklyVolume(Db db) {
        java.util.Map<String, Double> out = new java.util.HashMap<String, Double>();
        long now = System.currentTimeMillis();
        long day = 24L * 60 * 60 * 1000;
        List<Db.SessionInfo> sessions = db.getSessions(); // newest first
        if (sessions.isEmpty()) return out;
        long windowStart = now - 28 * day;
        long firstInWindow = now;
        boolean any = false;
        for (Db.SessionInfo s : sessions) {
            if (s.dateMs >= windowStart) { any = true; firstInWindow = s.dateMs; }
        }
        if (!any) return out;
        double weeks = (now - Math.max(firstInWindow, windowStart)) / (7.0 * day);
        if (weeks < 1) weeks = 1;
        if (weeks > 4) weeks = 4;
        java.util.Map<String, Integer> totals = db.weeklyVolume(windowStart);
        for (java.util.Map.Entry<String, Integer> e : totals.entrySet()) {
            out.put(e.getKey(), e.getValue() / weeks);
        }
        return out;
    }

    private static double volOf(java.util.Map<String, Double> avgVol, String muscle) {
        Double v = avgVol.get(muscle);
        return v == null ? 0 : v;
    }

    private static Double delta(Double base, Double latest) {
        if (base == null || latest == null) return null;
        return latest - base;
    }

    /** One decimal, signed, bidi-safe: "+1.5" / "-0.3" / "0.0". */
    public static String fmtDelta(double v) {
        String s = String.format(java.util.Locale.US, "%+.1f", v);
        if (s.equals("-0.0") || s.equals("+0.0")) s = "0.0";
        return Ui.ltr(s);
    }

    public static String fmt1(double v) {
        return String.format(java.util.Locale.US, "%.1f", v);
    }

    private static String measurementDataLine(Double dWeight, Double dArm,
                                              Double dChest, Double dWaist,
                                              Double dThigh, String period) {
        StringBuilder sb = new StringBuilder("ב־").append(period).append(" האחרונים: ");
        boolean first = true;
        Object[][] parts = {
                {"משקל", dWeight, "ק\"ג"}, {"יד", dArm, "ס\"מ"}, {"חזה", dChest, "ס\"מ"},
                {"מותן", dWaist, "ס\"מ"}, {"ירך", dThigh, "ס\"מ"}};
        for (Object[] part : parts) {
            if (part[1] == null) continue;
            if (!first) sb.append(", ");
            first = false;
            sb.append(part[0]).append(" ").append(fmtDelta((Double) part[1]))
                    .append(" ").append(part[2]);
        }
        if (first) sb.append("אין מדידות משותפות להשוואה");
        sb.append(".");
        return sb.toString();
    }

    // ---- posture balance + abs (v1.6, public athletic-training principles) ----
    /**
     * Two checks inspired by publicly discussed principles (original
     * wording, not any proprietary program): push-vs-pull balance for
     * posture/shoulders, and neglected abs. Uses the last 14 days so a
     * single push day early in the week does not trigger a false alarm.
     */
    public static List<Insight> postureAndAbsInsights(Db db) {
        List<Insight> out = new ArrayList<Insight>();
        List<Db.SessionInfo> sessions = db.getSessions(); // newest first
        if (sessions.size() < 3) return out;
        long now = System.currentTimeMillis();
        long day = 24L * 60 * 60 * 1000;
        long windowStart = now - 14 * day;
        int sessionsInWindow = 0;
        for (Db.SessionInfo s : sessions) if (s.dateMs >= windowStart) sessionsInWindow++;
        if (sessionsInWindow < 3) return out;
        Map<String, Integer> vol = db.weeklyVolume(windowStart);
        int push = volOfInt(vol, "חזה") + volOfInt(vol, "כתפיים")
                + volOfInt(vol, "יד אחורית");
        int pull = volOfInt(vol, "גב") + volOfInt(vol, "יד קדמית");
        if (push - pull >= 8 && push >= pull * 1.5) {
            out.add(new Insight("איזון יציבה: דחיפה גוברת על משיכה",
                    "ב־" + Ui.ltr("14") + " הימים האחרונים רשמת " + Ui.ltr(String.valueOf(push))
                            + " סטים של דחיפה (חזה/כתפיים/יד אחורית) מול "
                            + Ui.ltr(String.valueOf(pull)) + " סטים של משיכה (גב/יד קדמית). "
                            + "יותר מדי דחיפה בלי משיכה מושכת את הכתפיים קדימה. הוסף פייס פול "
                            + Ui.ltr("2–3") + " סטים בסוף ימי הדחיפה והמשיכה, ועוד חתירה אחת בשבוע."));
        }
        int abs = volOfInt(vol, "בטן");
        long firstSession = sessions.get(sessions.size() - 1).dateMs;
        long historyDays = (now - firstSession) / day;
        if (abs == 0 && historyDays >= 14) {
            out.add(new Insight("הבטן לא קיבלה עבודה כבר שבועיים",
                    "לא רשמת אף סט בטן ב־" + Ui.ltr("14") + " הימים האחרונים. סגור שני "
                            + "אימונים בשבוע עם פינישר קצר: קודם מלמטה למעלה (הרמת רגליים "
                            + "בתלייה או כפיפות בטן הפוכות), אחר כך מלמעלה למטה (כפיפות בטן "
                            + "בכבל). כיווץ איכותי ומלא חשוב יותר ממספר החזרות."));
        } else if (abs == 0 && historyDays >= 7 && sessions.size() >= 4) {
            out.add(new Insight("עוד לא רשמת בטן",
                    "מאז שהתחלת לרשום (" + Ui.ltr(String.valueOf(historyDays))
                            + " ימים) אין סטי בטן. סגור שני אימונים בשבוע עם פינישר קצר: "
                            + "קודם מלמטה למעלה (הרמת ברכיים בתלייה), אחר כך מלמעלה למטה "
                            + "(כפיפות בטן בכבל), עם כיווץ איכותי בכל חזרה."));
        }
        return out;
    }

    private static int volOfInt(Map<String, Integer> vol, String muscle) {
        Integer v = vol.get(muscle);
        return v == null ? 0 : v;
    }

    /** True when there is too little logged data for real insights. */
    public static boolean insufficientData(Db db) {
        return db.getSessions().size() < 3;
    }
}
