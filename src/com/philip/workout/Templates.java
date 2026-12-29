package com.philip.workout;

import java.util.ArrayList;
import java.util.List;

/**
 * Built-in well-known program templates (generic descriptive names).
 * Exercises are referenced by their English library name and resolved
 * against the exercises table when a template is applied.
 * Applying a template replaces ONLY days + day_exercises;
 * sessions/session_sets (history + weights) are never touched.
 */
public class Templates {

    public static class ExDef {
        public String nameEn; public int sets, repMin, repMax, restSec;
        ExDef(String n, int s, int rMin, int rMax, int rest) {
            nameEn = n; sets = s; repMin = rMin; repMax = rMax; restSec = rest;
        }
    }

    public static class DayDef {
        public String name, weekday, focus; public List<ExDef> exercises = new ArrayList<ExDef>();
        DayDef(String n, String w, String f, ExDef... exs) {
            name = n; weekday = w; focus = f;
            for (ExDef e : exs) exercises.add(e);
        }
    }

    public static class Template {
        public String name, description; public List<DayDef> days = new ArrayList<DayDef>();
        Template(String n, String d, DayDef... ds) {
            name = n; description = d;
            for (DayDef day : ds) days.add(day);
        }
    }

    private static ExDef e(String n, int s, int rMin, int rMax, int rest) {
        return new ExDef(n, s, rMin, rMax, rest);
    }

    public static List<Template> all() {
        List<Template> out = new ArrayList<Template>();
        out.add(upperLower());
        out.add(pushPullLegs());
        out.add(pushPullLegsX2());
        out.add(fullBody());
        out.add(broSplit());
        out.add(arnold());
        out.add(arnoldX2());
        out.add(phul());
        out.add(upperLowerPpl());
        out.add(fiveByFive());
        out.add(abcSplit());
        out.add(abcPlusFullBody());
        out.add(athleticPplFullBody());
        return out;
    }

    public static Template upperLower() {
        return new Template("פלג גוף עליון / תחתון",
                "4 ימים בשבוע: עליון ותחתון, פעם בכוח ופעם בהיפרטרופיה. התוכנית הנוכחית של פיליפ.",
                new DayDef("פלג גוף עליון A", "שבת", "כוח",
                        e("Barbell Bench Press", 4, 5, 6, 180),
                        e("Barbell Row", 4, 6, 8, 180),
                        e("Dumbbell Shoulder Press", 3, 6, 8, 120),
                        e("Lat Pulldown", 3, 8, 10, 120),
                        e("Barbell Curl", 3, 8, 10, 90),
                        e("Cable Triceps Pushdown", 3, 8, 10, 90)),
                new DayDef("פלג גוף תחתון A", "ראשון", "כוח",
                        e("Barbell Squat", 4, 5, 6, 180),
                        e("Romanian Deadlift", 3, 6, 8, 180),
                        e("Leg Press", 3, 8, 10, 120),
                        e("Lying Leg Curl", 3, 10, 12, 90),
                        e("Standing Calf Raise", 4, 10, 12, 60),
                        e("Cable Crunch", 3, 10, 12, 60)),
                new DayDef("פלג גוף עליון B", "שלישי", "היפרטרופיה",
                        e("Incline Dumbbell Press", 4, 8, 12, 90),
                        e("Seated Cable Row", 4, 10, 12, 90),
                        e("Dumbbell Lateral Raise", 3, 12, 15, 60),
                        e("One-Arm Dumbbell Row", 3, 10, 12, 90),
                        e("Dumbbell Curl", 3, 10, 12, 60),
                        e("Overhead Cable Extension", 3, 10, 12, 60)),
                new DayDef("פלג גוף תחתון B", "רביעי", "היפרטרופיה",
                        e("Bulgarian Split Squat", 3, 8, 10, 120),
                        e("Barbell Hip Thrust", 4, 8, 12, 120),
                        e("Leg Extension", 3, 12, 15, 60),
                        e("Seated Leg Curl", 3, 12, 15, 60),
                        e("Seated Calf Raise", 4, 12, 15, 60),
                        e("Hanging Leg Raise", 3, 10, 15, 60)));
    }

    private static DayDef pushDay(String name, String weekday, boolean variantB) {
        if (!variantB) return new DayDef(name, weekday, "חזה, כתפיים, יד אחורית",
                e("Barbell Bench Press", 4, 6, 8, 180),
                e("Incline Dumbbell Press", 3, 8, 12, 90),
                e("Dumbbell Shoulder Press", 3, 8, 10, 120),
                e("Dumbbell Lateral Raise", 3, 12, 15, 60),
                e("Cable Triceps Pushdown", 3, 10, 12, 60),
                e("Overhead Cable Extension", 3, 10, 12, 60));
        return new DayDef(name, weekday, "חזה, כתפיים, יד אחורית",
                e("Incline Barbell Press", 4, 6, 8, 180),
                e("Machine Chest Press", 3, 8, 12, 90),
                e("Overhead Press", 3, 6, 8, 120),
                e("Cable Lateral Raise", 3, 12, 15, 60),
                e("Close-Grip Bench Press", 3, 8, 10, 90),
                e("Pec Deck Fly", 3, 12, 15, 60));
    }

    private static DayDef pullDay(String name, String weekday, boolean variantB) {
        if (!variantB) return new DayDef(name, weekday, "גב, יד קדמית",
                e("Barbell Row", 4, 6, 8, 180),
                e("Lat Pulldown", 3, 8, 12, 120),
                e("Seated Cable Row", 3, 10, 12, 90),
                e("Cable Face Pull", 3, 12, 15, 60),
                e("Barbell Curl", 3, 8, 10, 90),
                e("Hammer Curl", 3, 10, 12, 60));
        return new DayDef(name, weekday, "גב, יד קדמית",
                e("Deadlift", 3, 5, 6, 180),
                e("Pull-Ups", 3, 6, 10, 120),
                e("Machine Row", 3, 10, 12, 90),
                e("Cable Pullover", 3, 12, 15, 60),
                e("EZ-Bar Curl", 3, 8, 10, 90),
                e("Incline Dumbbell Curl", 3, 10, 12, 60));
    }

    private static DayDef legsDay(String name, String weekday, boolean variantB) {
        if (!variantB) return new DayDef(name, weekday, "רגליים מלא",
                e("Barbell Squat", 4, 5, 8, 180),
                e("Romanian Deadlift", 3, 8, 10, 120),
                e("Leg Press", 3, 10, 12, 120),
                e("Lying Leg Curl", 3, 10, 12, 90),
                e("Leg Extension", 3, 12, 15, 60),
                e("Standing Calf Raise", 4, 10, 15, 60));
        return new DayDef(name, weekday, "רגליים מלא",
                e("Hack Squat", 4, 8, 10, 120),
                e("Barbell Hip Thrust", 3, 8, 12, 120),
                e("Bulgarian Split Squat", 3, 8, 10, 120),
                e("Seated Leg Curl", 3, 12, 15, 60),
                e("Dumbbell Lunges", 2, 10, 12, 90),
                e("Seated Calf Raise", 4, 12, 15, 60));
    }

    public static Template pushPullLegs() {
        return new Template("פוש / פול / לגס",
                "3 ימים בשבוע: דחיפה, משיכה, רגליים. מתאים למתחילים ובינוניים.",
                pushDay("פוש — דחיפה", "יום 1", false),
                pullDay("פול — משיכה", "יום 2", false),
                legsDay("לגס — רגליים", "יום 3", false));
    }

    public static Template pushPullLegsX2() {
        return new Template("פוש / פול / לגס " + Ui.ltr("×2"),
                "6 ימים בשבוע: כל שריר פעמיים, עם וריאציות A ו־B.",
                pushDay("פוש A — דחיפה", "יום 1", false),
                pullDay("פול A — משיכה", "יום 2", false),
                legsDay("לגס A — רגליים", "יום 3", false),
                pushDay("פוש B — דחיפה", "יום 4", true),
                pullDay("פול B — משיכה", "יום 5", true),
                legsDay("לגס B — רגליים", "יום 6", true));
    }

    public static Template fullBody() {
        return new Template("גוף מלא",
                "3 ימים בשבוע: כל הגוף בכל אימון, וריאציות A/B/C.",
                new DayDef("גוף מלא A", "יום 1", "כל הגוף",
                        e("Barbell Squat", 3, 6, 8, 180),
                        e("Barbell Bench Press", 3, 6, 8, 180),
                        e("Barbell Row", 3, 8, 10, 120),
                        e("Romanian Deadlift", 2, 8, 10, 120),
                        e("Dumbbell Lateral Raise", 2, 12, 15, 60),
                        e("Cable Crunch", 2, 10, 12, 60)),
                new DayDef("גוף מלא B", "יום 2", "כל הגוף",
                        e("Deadlift", 3, 5, 6, 180),
                        e("Overhead Press", 3, 6, 8, 120),
                        e("Lat Pulldown", 3, 8, 12, 120),
                        e("Leg Press", 3, 10, 12, 120),
                        e("Dumbbell Curl", 2, 10, 12, 60),
                        e("Cable Triceps Pushdown", 2, 10, 12, 60)),
                new DayDef("גוף מלא C", "יום 3", "כל הגוף",
                        e("Hack Squat", 3, 8, 10, 120),
                        e("Incline Dumbbell Press", 3, 8, 12, 90),
                        e("Seated Cable Row", 3, 10, 12, 90),
                        e("Lying Leg Curl", 3, 10, 12, 90),
                        e("Standing Calf Raise", 3, 10, 15, 60),
                        e("Hanging Knee Raise", 2, 10, 15, 60)));
    }

    public static Template broSplit() {
        return new Template("ברו ספליט — שריר ליום",
                "5 ימים בשבוע: כל קבוצת שריר מקבלת יום משלה.",
                new DayDef("חזה", "יום 1", "חזה + יד אחורית קלה",
                        e("Barbell Bench Press", 4, 6, 8, 180),
                        e("Incline Dumbbell Press", 4, 8, 12, 90),
                        e("Pec Deck Fly", 3, 12, 15, 60),
                        e("Cable Crossover", 3, 12, 15, 60),
                        e("Chest Dips", 3, 8, 12, 90)),
                new DayDef("גב", "יום 2", "גב",
                        e("Deadlift", 3, 5, 6, 180),
                        e("Pull-Ups", 3, 6, 10, 120),
                        e("Barbell Row", 4, 8, 10, 120),
                        e("Lat Pulldown", 3, 10, 12, 90),
                        e("Seated Cable Row", 3, 10, 12, 90)),
                new DayDef("רגליים", "יום 3", "רגליים מלא",
                        e("Barbell Squat", 4, 6, 8, 180),
                        e("Leg Press", 3, 10, 12, 120),
                        e("Romanian Deadlift", 3, 8, 10, 120),
                        e("Leg Extension", 3, 12, 15, 60),
                        e("Lying Leg Curl", 3, 10, 12, 90),
                        e("Standing Calf Raise", 4, 10, 15, 60)),
                new DayDef("כתפיים", "יום 4", "כתפיים",
                        e("Overhead Press", 4, 6, 8, 180),
                        e("Dumbbell Shoulder Press", 3, 8, 10, 120),
                        e("Dumbbell Lateral Raise", 4, 12, 15, 60),
                        e("Reverse Pec Deck", 3, 12, 15, 60),
                        e("Cable Face Pull", 3, 12, 15, 60)),
                new DayDef("ידיים", "יום 5", "יד קדמית + אחורית",
                        e("Barbell Curl", 4, 8, 10, 90),
                        e("Close-Grip Bench Press", 4, 8, 10, 90),
                        e("Hammer Curl", 3, 10, 12, 60),
                        e("Cable Triceps Pushdown", 3, 10, 12, 60),
                        e("Incline Dumbbell Curl", 3, 10, 12, 60),
                        e("Overhead Cable Extension", 3, 10, 12, 60)));
    }

    private static DayDef arnoldChestBack(String name, String weekday) {
        return new DayDef(name, weekday, "חזה + גב",
                e("Barbell Bench Press", 4, 6, 8, 120),
                e("Barbell Row", 4, 6, 8, 120),
                e("Incline Dumbbell Press", 3, 8, 12, 90),
                e("Lat Pulldown", 3, 8, 12, 90),
                e("Pec Deck Fly", 3, 12, 15, 60),
                e("Seated Cable Row", 3, 10, 12, 90));
    }

    private static DayDef arnoldShouldersArms(String name, String weekday) {
        return new DayDef(name, weekday, "כתפיים + ידיים",
                e("Overhead Press", 4, 6, 8, 120),
                e("Dumbbell Lateral Raise", 3, 12, 15, 60),
                e("Barbell Curl", 3, 8, 10, 90),
                e("Cable Triceps Pushdown", 3, 10, 12, 60),
                e("Hammer Curl", 3, 10, 12, 60),
                e("Overhead Cable Extension", 3, 10, 12, 60));
    }

    public static Template arnold() {
        return new Template("ספליט ארנולד",
                "3 ימים: חזה+גב, כתפיים+ידיים, רגליים.",
                arnoldChestBack("חזה + גב", "יום 1"),
                arnoldShouldersArms("כתפיים + ידיים", "יום 2"),
                legsDay("רגליים", "יום 3", false));
    }

    public static Template arnoldX2() {
        return new Template("ספליט ארנולד " + Ui.ltr("×2"),
                "6 ימים בשבוע: הספליט פעמיים, רגליים בוריאציה שנייה.",
                arnoldChestBack("חזה + גב A", "יום 1"),
                arnoldShouldersArms("כתפיים + ידיים A", "יום 2"),
                legsDay("רגליים A", "יום 3", false),
                arnoldChestBack("חזה + גב B", "יום 4"),
                arnoldShouldersArms("כתפיים + ידיים B", "יום 5"),
                legsDay("רגליים B", "יום 6", true));
    }

    public static Template phul() {
        return new Template("כוח + היפרטרופיה (PHUL)",
                "4 ימים: עליון/תחתון בכוח, ואז עליון/תחתון בהיפרטרופיה.",
                new DayDef("עליון — כוח", "יום 1", "כוח",
                        e("Barbell Bench Press", 4, 4, 6, 180),
                        e("Barbell Row", 4, 4, 6, 180),
                        e("Overhead Press", 3, 5, 6, 120),
                        e("Lat Pulldown", 3, 6, 8, 120),
                        e("Barbell Curl", 2, 6, 8, 90),
                        e("Cable Triceps Pushdown", 2, 6, 8, 90)),
                new DayDef("תחתון — כוח", "יום 2", "כוח",
                        e("Barbell Squat", 4, 4, 6, 180),
                        e("Deadlift", 3, 4, 6, 180),
                        e("Leg Press", 3, 8, 10, 120),
                        e("Lying Leg Curl", 3, 8, 10, 90),
                        e("Standing Calf Raise", 4, 8, 10, 60)),
                new DayDef("עליון — היפרטרופיה", "יום 3", "היפרטרופיה",
                        e("Incline Dumbbell Press", 4, 8, 12, 90),
                        e("Seated Cable Row", 4, 10, 12, 90),
                        e("Dumbbell Lateral Raise", 3, 12, 15, 60),
                        e("One-Arm Dumbbell Row", 3, 10, 12, 90),
                        e("Dumbbell Curl", 3, 10, 12, 60),
                        e("Overhead Cable Extension", 3, 10, 12, 60)),
                new DayDef("תחתון — היפרטרופיה", "יום 4", "היפרטרופיה",
                        e("Hack Squat", 4, 8, 12, 120),
                        e("Romanian Deadlift", 3, 10, 12, 90),
                        e("Leg Extension", 3, 12, 15, 60),
                        e("Seated Leg Curl", 3, 12, 15, 60),
                        e("Seated Calf Raise", 4, 12, 15, 60),
                        e("Hanging Leg Raise", 3, 10, 15, 60)));
    }

    public static Template upperLowerPpl() {
        return new Template("עליון/תחתון + פוש/פול/לגס",
                "5 ימים בשבוע: שילוב של שני הספליטים, כל שריר פעמיים.",
                new DayDef("פלג גוף עליון", "יום 1", "כוח",
                        e("Barbell Bench Press", 4, 5, 6, 180),
                        e("Barbell Row", 4, 6, 8, 180),
                        e("Dumbbell Shoulder Press", 3, 8, 10, 120),
                        e("Lat Pulldown", 3, 8, 10, 120),
                        e("Barbell Curl", 2, 8, 10, 90),
                        e("Cable Triceps Pushdown", 2, 8, 10, 90)),
                legsDay("פלג גוף תחתון", "יום 2", false),
                pushDay("פוש — דחיפה", "יום 3", true),
                pullDay("פול — משיכה", "יום 4", true),
                legsDay("לגס — רגליים", "יום 5", true));
    }

    public static Template fiveByFive() {
        return new Template(Ui.ltr("5×5") + " כוח",
                "3 ימי גוף מלא בכוח: תרגילי בסיס, 5 סטים של 5 חזרות, עלייה הדרגתית במשקל.",
                new DayDef("אימון A", "יום 1", "כוח",
                        e("Barbell Squat", 5, 5, 5, 180),
                        e("Barbell Bench Press", 5, 5, 5, 180),
                        e("Barbell Row", 5, 5, 5, 180),
                        e("Cable Crunch", 2, 10, 12, 60)),
                new DayDef("אימון B", "יום 2", "כוח",
                        e("Barbell Squat", 5, 5, 5, 180),
                        e("Overhead Press", 5, 5, 5, 180),
                        e("Deadlift", 1, 5, 5, 180),
                        e("Pull-Ups", 3, 5, 10, 120)),
                new DayDef("אימון A שוב", "יום 3", "כוח",
                        e("Barbell Squat", 5, 5, 5, 180),
                        e("Barbell Bench Press", 5, 5, 5, 180),
                        e("Barbell Row", 5, 5, 5, 180),
                        e("Hanging Knee Raise", 2, 10, 15, 60)));
    }

    /** A/B/C split Philip recalled from a gym trainer: chest+biceps,
     *  back+triceps, legs+shoulders. Template only; never auto-applied. */
    public static Template abcSplit() {
        return new Template("ABC — חזה/גב/רגליים",
                "3 ימים: A חזה + יד קדמית, B גב + יד אחורית, C רגליים + כתפיים. "
                        + "הספליט שמאמן בחדר הכושר נתן לפיליפ בעבר.",
                abcDayA("יום 1"), abcDayB("יום 2"), abcDayC("יום 3"));
    }

    private static DayDef abcDayA(String weekday) {
        return new DayDef("A — חזה + יד קדמית", weekday, "חזה, יד קדמית",
                        e("Barbell Bench Press", 4, 6, 8, 120),
                        e("Incline Dumbbell Press", 3, 8, 12, 90),
                        e("Pec Deck Fly", 3, 12, 15, 60),
                        e("Chest Dips", 3, 8, 12, 90),
                        e("Barbell Curl", 3, 8, 10, 90),
                        e("Hammer Curl", 3, 10, 12, 60),
                        e("Incline Dumbbell Curl", 3, 10, 12, 60));
    }

    private static DayDef abcDayB(String weekday) {
        return new DayDef("B — גב + יד אחורית", weekday, "גב, יד אחורית",
                        e("Pull-Ups", 3, 6, 10, 120),
                        e("Barbell Row", 4, 8, 10, 120),
                        e("Lat Pulldown", 3, 10, 12, 90),
                        e("Seated Cable Row", 3, 10, 12, 90),
                        e("Cable Face Pull", 3, 12, 15, 60),
                        e("Close-Grip Bench Press", 3, 8, 10, 90),
                        e("Cable Triceps Pushdown", 3, 10, 12, 60),
                        e("Overhead Cable Extension", 3, 10, 12, 60));
    }

    private static DayDef abcDayC(String weekday) {
        return new DayDef("C — רגליים + כתפיים", weekday, "רגליים, כתפיים",
                        e("Barbell Squat", 4, 6, 8, 180),
                        e("Leg Press", 3, 10, 12, 120),
                        e("Romanian Deadlift", 3, 8, 10, 120),
                        e("Lying Leg Curl", 3, 10, 12, 90),
                        e("Overhead Press", 3, 6, 8, 120),
                        e("Dumbbell Lateral Raise", 3, 12, 15, 60),
                        e("Reverse Pec Deck", 3, 12, 15, 60),
                        e("Standing Calf Raise", 4, 10, 15, 60));
    }

    /**
     * Athletic 4-day week inspired by publicly discussed principles of
     * Jeff Cavaliere (ATHLEAN-X) — NOT an official program, no proprietary
     * content copied: Upper Push / Legs / Upper Pull / Full Body, with
     * rest or conditioning between lifting days. Shoulders sit on the
     * push day; face pulls close both upper days for rear delts, rotator
     * cuff and posture balance after pressing-heavy work.
     * Template only; never auto-applied.
     */
    public static Template athleticPplFullBody() {
        return new Template("אתלטי — " + Ui.ltr("Push/Pull/Legs") + " + גוף מלא",
                "4 ימי משקולות: דחיפה עליונה, רגליים, משיכה עליונה וגוף מלא, "
                        + "עם מנוחה או אירובי בין הימים. בהשראת עקרונות ציבוריים של "
                        + Ui.ltr("Jeff Cavaliere (ATHLEAN-X)") + " — לא תוכנית רשמית.",
                new DayDef("דחיפה עליונה", "יום 1", "חזה, כתפיים, יד אחורית",
                        e("Barbell Bench Press", 4, 6, 8, 180),
                        e("Incline Dumbbell Press", 3, 8, 12, 90),
                        e("Overhead Press", 3, 6, 8, 120),
                        e("Dumbbell Lateral Raise", 3, 12, 15, 60),
                        e("Cable Triceps Pushdown", 3, 10, 12, 60),
                        e("Cable Face Pull", 3, 12, 15, 60)),
                new DayDef("רגליים", "יום 2", "רגליים מלא + בטן",
                        e("Barbell Squat", 4, 5, 8, 180),
                        e("Romanian Deadlift", 3, 8, 10, 120),
                        e("Leg Press", 3, 10, 12, 120),
                        e("Lying Leg Curl", 3, 10, 12, 90),
                        e("Leg Extension", 2, 12, 15, 60),
                        e("Standing Calf Raise", 4, 10, 15, 60),
                        e("Hanging Leg Raise", 2, 10, 15, 60)),
                new DayDef("משיכה עליונה", "יום 3", "גב, יד קדמית",
                        e("Pull-Ups", 3, 6, 10, 120),
                        e("Barbell Row", 4, 8, 10, 120),
                        e("Lat Pulldown", 3, 10, 12, 90),
                        e("Seated Cable Row", 3, 10, 12, 90),
                        e("Barbell Curl", 3, 8, 10, 90),
                        e("Hammer Curl", 2, 10, 12, 60),
                        e("Cable Face Pull", 3, 12, 15, 60)),
                new DayDef("גוף מלא", "יום 4", "כל הגוף, נגיעה שנייה",
                        e("Barbell Hip Thrust", 3, 8, 12, 120),
                        e("Dumbbell Bench Press", 3, 8, 12, 90),
                        e("Machine Row", 3, 10, 12, 90),
                        e("Goblet Squat", 2, 8, 12, 90),
                        e("Cable Lateral Raise", 2, 12, 15, 60),
                        e("Cable Curl", 2, 10, 12, 60),
                        e("Overhead Cable Extension", 2, 10, 12, 60),
                        e("Hanging Knee Raise", 2, 10, 15, 60),
                        e("Cable Crunch", 2, 10, 12, 60)));
    }

    /** ABC every other day + a light/moderate full-body day to close
     *  the week (Philip's idea). Template only; never auto-applied. */
    public static Template abcPlusFullBody() {
        return new Template("ABC + גוף מלא",
                "4 ימים: ABC יום כן יום לא, ובסוף השבוע יום גוף מלא קל-בינוני "
                        + "לנגיעה שנייה בכל שריר, לא יום מאמץ מקסימלי.",
                abcDayA("יום 1"), abcDayB("יום 2"), abcDayC("יום 3"),
                new DayDef("D — גוף מלא", "יום 4", "גוף מלא קל-בינוני",
                        e("Goblet Squat", 3, 8, 12, 90),
                        e("Barbell Bench Press", 3, 8, 10, 90),
                        e("Seated Cable Row", 3, 10, 12, 90),
                        e("Romanian Deadlift", 2, 8, 10, 120),
                        e("Dumbbell Lateral Raise", 2, 12, 15, 60),
                        e("Dumbbell Curl", 2, 10, 12, 60),
                        e("Standing Calf Raise", 3, 10, 15, 60),
                        e("Hanging Knee Raise", 2, 10, 15, 60)));
    }
}
