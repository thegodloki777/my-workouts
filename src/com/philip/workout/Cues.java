package com.philip.workout;

import java.util.HashMap;
import java.util.Map;

/** One short Hebrew technique cue per built-in exercise (keyed by English name). */
public class Cues {

    private static final Map<String, String> MAP = new HashMap<String, String>();

    static {
        // חזה
        put("Barbell Bench Press", "שכמות מכווצות לספסל, מוט יורד לאמצע החזה, רגליים דוחפות את הרצפה.");
        put("Dumbbell Bench Press", "מרפקים בזווית כ־45° מהגוף, שליטה מלאה בירידה.");
        put("Incline Dumbbell Press", "שיפוע מתון (30°), משקולות מעל החזה העליון, לא להקיש אותן למעלה.");
        put("Incline Barbell Press", "אחיזה מעט רחבה מהכתפיים, מוט לעצם הבריח העליונה של החזה.");
        put("Machine Chest Press", "כוון מושב כך שהידיות בגובה אמצע החזה, גב צמוד למשענת.");
        put("Pec Deck Fly", "מרפקים כפופים קלות וקבועים, סחוט את החזה בסגירה.");
        put("Cable Crossover", "צעד קדימה, חזה פתוח, הידיים נפגשות מול הבטן התחתונה.");
        put("Dumbbell Fly", "קשת רחבה ומבוקרת, מתיחה בחזה בלי להוריד יותר מדי.");
        put("Chest Dips", "הטה את הגוף קדימה, ירידה עד מתיחה בחזה, בלי כאב בכתף.");
        put("Push-Ups", "גוף ישר כקרש, חזה כמעט נוגע ברצפה, מרפקים 45°.");
        // גב
        put("Deadlift", "גב ניטרלי, מוט צמוד לרגליים, דחוף את הרצפה עם הרגליים.");
        put("Barbell Row", "גב ישר בהטיה, משוך את המוט לבטן התחתונה, שכמות נסחטות.");
        put("Lat Pulldown", "חזה למעלה, משוך לידיים לעצם הבריח, מרפקים למטה ולאחור.");
        put("Seated Cable Row", "גב זקוף, משוך לבטן, בלי להתנדנד עם הגוף.");
        put("One-Arm Dumbbell Row", "ברך ויד על הספסל, משוך את המשקולת למותן, גב שטוח.");
        put("Pull-Ups", "אחיזה מלאה, סנטר מעל המוט, ירידה מבוקרת עד ידיים ישרות.");
        put("Machine Row", "חזה צמוד לכרית, סחוט שכמות בסוף התנועה.");
        put("Close-Grip Lat Pulldown", "אחיזה צרה, מרפקים צמודים לגוף, מתיחה מלאה למעלה.");
        put("Cable Pullover", "ידיים כמעט ישרות, תנועה מהכתף בלבד, סחוט את הרחב־גבי.");
        put("T-Bar Row", "גב ישר, משוך לחזה התחתון, בלי להקפיץ עם הרגליים.");
        // כתפיים
        put("Overhead Press", "ישבן ובטן מכווצים, מוט עובר צמוד לפנים, נעילה מעל הראש.");
        put("Dumbbell Shoulder Press", "משקולות בגובה האוזניים בתחילת התנועה, בלי לקשת את הגב.");
        put("Dumbbell Lateral Raise", "מרפקים כפופים קלות, הרם עד גובה הכתפיים, בלי תנופה.");
        put("Cable Lateral Raise", "כבל מאחורי הגוף, מתח קבוע, הרמה איטית ומבוקרת.");
        put("Machine Shoulder Press", "מושב כך שהידיות בגובה הכתפיים, גב צמוד.");
        put("Front Raise", "הרם עד גובה העיניים בלבד, בלי להתנדנד.");
        put("Reverse Pec Deck", "חזה צמוד לכרית, פתח את הידיים לאחור עם הכתף האחורית.");
        put("Cable Face Pull", "מרפקים גבוהים, סיבוב חיצוני בסוף, שכמות למטה.");
        put("Upright Row", "משוך עד גובה החזה בלבד, מרפקים מובילים, בלי כאב בכתף.");
        put("Machine Lateral Raise", "מרפקים על הכריות, הרמה עד גובה הכתפיים, ירידה איטית.");
        // יד קדמית
        put("Barbell Curl", "מרפקים צמודים לגוף וקבועים, בלי תנופת גב.");
        put("Dumbbell Curl", "סובב את כף היד החוצה בעלייה, שליטה בירידה.");
        put("Hammer Curl", "אחיזה ניטרלית כמו פטיש, מרפקים קבועים.");
        put("Cable Curl", "מתח קבוע לאורך כל התנועה, סחוט למעלה שנייה.");
        put("EZ-Bar Curl", "אחיזה בזווית הנוחה למפרק, מרפקים לא זזים.");
        put("Preacher Curl", "חזה צמוד לכרית, ירידה כמעט עד יד ישרה בלי לנעול.");
        put("Incline Dumbbell Curl", "שיפוע לאחור למתיחה מלאה, ידיים תלויות מאחורי הגוף.");
        put("Machine Curl", "מרפקים על הכרית באותו קו עם ציר המכונה.");
        put("Concentration Curl", "מרפק צמוד לירך, תנועה איטית, סחיטה מלאה למעלה.");
        // יד אחורית
        put("Cable Triceps Pushdown", "מרפקים צמודים לגוף, רק האמה זזה, נעילה מלאה למטה.");
        put("Overhead Cable Extension", "מרפקים צמודים לראש, מתיחה מלאה מאחורי הראש.");
        put("Close-Grip Bench Press", "אחיזה ברוחב כתפיים, מרפקים צמודים לגוף בירידה.");
        put("Triceps Dips", "גוף זקוף יחסית, ירידה עד 90° במרפק.");
        put("EZ-Bar Skull Crusher", "מרפקים קבועים מצביעים למעלה, מוט יורד למצח.");
        put("Dumbbell Overhead Extension", "שתי ידיים על משקולת אחת, מרפקים צרים וצמודים לראש.");
        put("Dumbbell Kickback", "גב בהטיה, מרפק קבוע גבוה, יישור מלא לאחור.");
        put("Machine Triceps Extension", "מרפקים על הכרית, סחוט את היד האחורית ביישור.");
        put("Diamond Push-Ups", "ידיים צמודות מתחת לחזה, מרפקים צמודים לגוף.");
        // אמות ידיים
        put("Dumbbell Wrist Curl", "אמה צמודה לירך או לספסל, רק שורש כף היד זז, טווח מלא ואיטי.");
        put("Dumbbell Reverse Wrist Curl", "כפות ידיים כלפי מטה, הרם את גב כף היד, משקל קל ותנועה מבוקרת.");
        put("Reverse Barbell Curl", "אחיזה הפוכה ברוחב כתפיים, מרפקים צמודים לגוף, בלי תנופה.");
        put("Farmer's Carry", "משקולות כבדות בצדי הגוף, גב זקוף, צעדים קצרים ויציבים.");
        put("Dead Hang", "אחיזה מלאה במוט, כתפיים פעילות קלות, הישאר תלוי כמה שאפשר.");
        put("Plate Pinch", "צבוט פלטה בין האגודל לאצבעות, יד ישרה לצד הגוף, החזק חזק.");
        // ארבע ראשי
        put("Barbell Squat", "חזה למעלה, ברכיים בכיוון האצבעות, ירידה עד ירך מקבילה לפחות.");
        put("Leg Press", "רגליים ברוחב כתפיים, בלי לנעול ברכיים למעלה, גב תחתון צמוד.");
        put("Leg Extension", "כוון את הכרית מעל הקרסול, סחוט את הארבע־ראשי למעלה.");
        put("Bulgarian Split Squat", "רגל אחורית על ספסל, גוף זקוף, ברך קדמית בכיוון האצבעות.");
        put("Hack Squat", "גב צמוד למשענת, ירידה עמוקה מבוקרת, דחיפה מהעקבים.");
        put("Dumbbell Lunges", "צעד ארוך, ברך אחורית כמעט נוגעת ברצפה, גוף זקוף.");
        put("Front Squat", "מרפקים גבוהים, מוט על הכתפיים הקדמיות, גוף זקוף.");
        put("Goblet Squat", "משקולת צמודה לחזה, מרפקים בין הברכיים בתחתית.");
        put("Dumbbell Step-Up", "דחוף מהרגל שעל המדרגה בלבד, בלי קפיצה מהרגל התחתונה.");
        put("Smith Machine Squat", "רגליים מעט קדימה מהמוט, ירידה מבוקרת, ברכיים בכיוון האצבעות.");
        // ירך אחורית וישבן
        put("Romanian Deadlift", "ישבן לאחור, מוט צמוד לרגליים, מתיחה בירך האחורית, גב ישר.");
        put("Lying Leg Curl", "אגן צמוד לספסל, כפוף עד הסוף בלי להרים את הישבן.");
        put("Seated Leg Curl", "גב צמוד למשענת, כפיפה מלאה וסחיטה בסוף.");
        put("Barbell Hip Thrust", "שכמות על ספסל, סנטר למטה, סחוט ישבן בנעילה למעלה.");
        put("Glute Bridge", "דחוף מהעקבים, סחוט ישבן למעלה שנייה, בלי לקשת גב.");
        put("Good Morning", "משקל קל, ישבן לאחור, גב ישר לגמרי, מתיחה בירך האחורית.");
        put("Hip Abduction Machine", "גב צמוד, פתח את הרגליים החוצה באיטיות, סחוט ישבן.");
        put("Cable Glute Kickback", "גוף יציב, בעט לאחור מהישבן בלי לקשת את הגב התחתון.");
        put("Dumbbell Romanian Deadlift", "משקולות צמודות לרגליים, ישבן לאחור, גב ניטרלי.");
        put("Cable Leg Curl", "עמוד יציב ואחוז במכונה, כפוף את הברך וסחוט.");
        // שוקיים
        put("Standing Calf Raise", "טווח מלא: מתיחה למטה, עלייה על קצות האצבעות וסחיטה.");
        put("Seated Calf Raise", "ברכיים כפופות מדגישות את שריר הסוליה, תנועה איטית.");
        put("Leg Press Calf Raise", "רק קצות כף הרגל על המשטח, בלי לנעול ברכיים.");
        put("Dumbbell Calf Raise", "עמוד על מדרגה למתיחה מלאה, אחוז במשהו ליציבות.");
        put("Step Calf Raise", "עקב יורד מתחת למדרגה למתיחה, עלייה מלאה למעלה.");
        put("Smith Machine Calf Raise", "קצות כף הרגל על מדרגה, טווח תנועה מלא ואיטי.");
        put("Single-Leg Calf Raise", "רגל אחת בכל פעם, אחוז בקיר, סחיטה למעלה.");
        put("Donkey Calf Raise", "אגן כפוף, מתיחה חזקה בשוק, עלייה מבוקרת.");
        // בטן
        put("Cable Crunch", "כפוף את עמוד השדרה, מרפקים לברכיים, בלי למשוך עם הידיים.");
        put("Hanging Leg Raise", "בלי תנופה, הרם את האגן בסוף התנועה.");
        put("Crunches", "שכמות מתרוממות מהרצפה, נשוף בעלייה, בלי למשוך את הצוואר.");
        put("Plank", "גוף ישר, ישבן ובטן מכווצים, בלי שהאגן ישקע.");
        put("Ab Wheel Rollout", "גב מעוגל קלות, גלגל רק עד כמה שהבטן מחזיקה.");
        put("Machine Crunch", "כוון את המושב, כפוף מהבטן ולא מהידיים.");
        put("Russian Twist", "גב בזווית, סובב את הכתפיים מצד לצד, לא רק את הידיים.");
        put("Hanging Knee Raise", "ברכיים לחזה בלי תנופה, ירידה מבוקרת.");
        put("Reverse Crunch", "הרם את האגן מהרצפה עם הבטן התחתונה, בלי תנופה.");
        put("Side Plank", "מרפק מתחת לכתף, גוף בקו ישר, אגן גבוה.");
    }

    private static void put(String en, String cue) {
        MAP.put(en, cue);
    }

    /** Cue for an exercise, or null for custom exercises without one. */
    public static String cueFor(String nameEn) {
        if (nameEn == null) return null;
        return MAP.get(nameEn);
    }

    public static int count() {
        return MAP.size();
    }
}
