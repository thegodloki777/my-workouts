package com.philip.workout;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import java.util.List;

/**
 * המאמן החכם — offline rules-based coach over the logged data.
 * Daily readiness check-in, next-workout guidance, plateau detection,
 * volume balance, deload suggestion and a weekly summary.
 * Suggestions only; never changes the program or weights.
 */
public class CoachActivity extends Activity {

    private Db db;
    private int sleep, soreness, energy; // 0 = not chosen yet

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        db = Db.get(this);
        Db.Readiness today = db.readinessToday();
        if (today != null) {
            sleep = today.sleep; soreness = today.soreness; energy = today.energy;
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        buildUi();
    }

    private void buildUi() {
        LinearLayout root = Ui.padded(this);
        LinearLayout header = Ui.row(this);
        header.addView(Assets.iconView(this, "medal", 48));
        TextView title = Ui.title(this, "המאמן החכם");
        title.setLayoutParams(Ui.weight(1f));
        title.setPadding(Ui.dp(this, 8), 0, 0, 0);
        header.addView(title);
        root.addView(header);
        root.addView(Ui.text(this,
                "המלצות לפי האימונים שרשמת באפליקציה. הכול נשאר על הטלפון, בלי אינטרנט.",
                14, Ui.MUTED));

        if (Coach.insufficientData(db)) {
            LinearLayout card = Ui.card(this);
            card.addView(cardTitle("עוד אין מספיק נתונים"));
            card.addView(Ui.text(this,
                    "תרשום כמה אימונים ואז אוכל לזהות התקדמות, תקיעות וחוסר איזון. "
                            + "בינתיים אפשר להתחיל עם הצ׳ק־אין היומי.",
                    15, Ui.TEXT));
            root.addView(card);
        }

        root.addView(readinessCard());
        root.addView(nextWorkoutCard());
        root.addView(insightsCard());
        root.addView(volumeCard());
        root.addView(emphasisCard());
        root.addView(principlesCard());

        String deload = Coach.deloadAdvice(db);
        if (deload != null) {
            LinearLayout card = Ui.card(this);
            card.addView(cardTitle("שקול שבוע דילואד"));
            card.addView(Ui.text(this, deload, 15, Ui.TEXT));
            root.addView(card);
        }

        LinearLayout summary = Ui.card(this);
        summary.addView(cardTitle("סיכום שבועי"));
        summary.addView(Ui.text(this, Coach.weeklySummary(db), 15, Ui.TEXT));
        root.addView(summary);

        setContentView(Ui.scroll(this, root));
    }

    private TextView cardTitle(String s) {
        TextView t = Ui.text(this, s, 18, Ui.TEXT);
        t.setTypeface(Ui.fontBold(this));
        t.setPadding(0, 0, 0, Ui.dp(this, 6));
        Ui.ellipsize(t, 2);
        return t;
    }

    // ---- daily readiness check-in ----
    private LinearLayout readinessCard() {
        LinearLayout card = Ui.card(this);
        card.addView(cardTitle("צ׳ק־אין יומי — איך הגוף היום?"));
        card.addView(scaleRow("שינה", "גרועה", "מצוינת", 0));
        card.addView(scaleRow("התאוששות שרירים", "כאוב מאוד", "לא כאוב", 1));
        card.addView(scaleRow("אנרגיה", "נמוכה", "גבוהה", 2));

        Db.Readiness today = db.readinessToday();
        String[] advice = Coach.readinessAdvice(today);
        TextView head = Ui.text(this, advice[0], 17, Ui.ACCENT);
        head.setTypeface(Ui.fontBold(this));
        head.setPadding(0, Ui.dp(this, 8), 0, 0);
        card.addView(head);
        card.addView(Ui.text(this, advice[1], 14, Ui.MUTED));
        card.addView(Ui.text(this, advice[2], 15, Ui.TEXT));
        return card;
    }

    /** One 1..5 scale row with large touch targets. kind: 0 sleep, 1 soreness, 2 energy. */
    private LinearLayout scaleRow(String label, String lowLabel, String highLabel,
                                  final int kind) {
        LinearLayout wrap = Ui.column(this);
        wrap.setLayoutParams(new LinearLayout.LayoutParams(
                android.view.ViewGroup.LayoutParams.MATCH_PARENT,
                android.view.ViewGroup.LayoutParams.WRAP_CONTENT));
        TextView l = Ui.text(this, label + " (" + Ui.ltr("1") + " = " + lowLabel
                + ", " + Ui.ltr("5") + " = " + highLabel + ")", 15, Ui.TEXT);
        Ui.ellipsize(l, 1);
        wrap.addView(l);
        LinearLayout row = Ui.row(this);
        int current = kind == 0 ? sleep : kind == 1 ? soreness : energy;
        for (int v = 1; v <= 5; v++) {
            final int value = v;
            Button b = Ui.smallButton(this, String.valueOf(v));
            b.setMinHeight(Ui.dp(this, 56));
            b.setTextSize(18);
            b.setLayoutParams(Ui.weight(1f));
            if (v == current) {
                b.setBackground(Ui.rounded(Ui.ACCENT, 10, this));
                b.setTextColor(Color.BLACK);
                b.setTypeface(Ui.fontBold(this));
            }
            b.setContentDescription(label + " " + v + " מתוך 5");
            b.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View view) {
                    if (kind == 0) sleep = value;
                    else if (kind == 1) soreness = value;
                    else energy = value;
                    if (sleep > 0 && soreness > 0 && energy > 0) {
                        db.saveReadiness(sleep, soreness, energy);
                        Toast.makeText(CoachActivity.this, "הצ׳ק־אין נשמר ✓",
                                Toast.LENGTH_SHORT).show();
                    }
                    buildUi();
                }
            });
            row.addView(b);
        }
        wrap.addView(row);
        return wrap;
    }

    // ---- next workout guidance ----
    private LinearLayout nextWorkoutCard() {
        LinearLayout card = Ui.card(this);
        Db.Day next = Coach.nextDay(db);
        if (next == null) {
            card.addView(cardTitle("האימון הבא"));
            card.addView(Ui.text(this, "אין תוכנית פעילה כרגע.", 15, Ui.MUTED));
            return card;
        }
        card.addView(cardTitle("האימון הבא: " + next.name));
        Db.Readiness today = db.readinessToday();
        int band = today == null ? -1 : Coach.band(today.score());
        if (band == Coach.LOW) {
            card.addView(Ui.text(this,
                    "לפי הצ׳ק־אין, המשקלים המומלצים היום מופחתים בערך ב־" + Ui.ltr("10%") + ".",
                    14, Ui.MUTED));
        }
        List<Db.DayExercise> exercises = db.getDayExercises(next.id);
        if (exercises.isEmpty()) {
            card.addView(Ui.text(this, "אין תרגילים ביום הזה עדיין.", 15, Ui.MUTED));
        }
        for (Db.DayExercise de : exercises) {
            TextView line = Ui.text(this, Coach.suggestedLine(db, de, band), 15, Ui.TEXT);
            line.setPadding(0, Ui.dp(this, 4), 0, Ui.dp(this, 4));
            card.addView(line);
        }
        card.addView(Ui.text(this,
                "אלה המלצות בלבד. המשקל הסופי הוא שלך, לפי איך שהגוף מרגיש בחימום.",
                13, Ui.MUTED));
        return card;
    }

    // ---- plateau / progress insights ----
    private LinearLayout insightsCard() {
        LinearLayout card = Ui.card(this);
        card.addView(cardTitle("התקדמות ותקיעות"));
        List<String> progressing = Coach.progressingNames(db);
        if (!progressing.isEmpty()) {
            StringBuilder sb = new StringBuilder("כל הכבוד 💪 שיא אישי אחרון ב: ");
            for (int i = 0; i < progressing.size(); i++) {
                if (i > 0) sb.append(", ");
                sb.append(progressing.get(i));
            }
            sb.append(". תמשיך באותו כיוון.");
            card.addView(Ui.text(this, sb.toString(), 15, Ui.ACCENT));
        }
        List<Coach.Insight> plateaus = Coach.plateauInsights(db);
        if (plateaus.isEmpty()) {
            card.addView(Ui.text(this, Coach.insufficientData(db)
                    ? "עוד אין מספיק אימונים רשומים כדי לזהות תקיעות."
                    : "לא זוהו תקיעות. התרגילים שלך מתקדמים.", 15, Ui.MUTED));
        }
        for (Coach.Insight in : plateaus) {
            TextView t = Ui.text(this, in.title, 16, Ui.TEXT);
            t.setTypeface(Ui.fontBold(this));
            t.setPadding(0, Ui.dp(this, 6), 0, 0);
            card.addView(t);
            card.addView(Ui.text(this, in.body, 15, Ui.TEXT));
        }
        return card;
    }

    // ---- emphasis from measurements + volume (v1.6) ----
    private LinearLayout emphasisCard() {
        LinearLayout card = Ui.card(this);
        card.setBackground(Ui.roundedBorder(Ui.CARD, Ui.ACCENT, 14, this));
        card.addView(cardTitle("על איזה שריר לתת דגש?"));
        card.addView(Ui.text(this,
                "לפי שינויי המדידות והנפח השבועי. התמונות הן בשביל העיניים שלך; "
                        + "אני לא מנחש גדילה מתמונה.",
                14, Ui.MUTED));
        for (Coach.Insight in : Coach.emphasisInsights(db)) {
            TextView t = Ui.text(this, in.title, 16, Ui.ACCENT);
            t.setTypeface(Ui.fontBold(this));
            t.setPadding(0, Ui.dp(this, 6), 0, 0);
            Ui.ellipsize(t, 2);
            card.addView(t);
            card.addView(Ui.text(this, in.body, 15, Ui.TEXT));
        }
        Button open = Ui.button(this, "📷 תמונות התקדמות ומדידות", false);
        open.setContentDescription("תמונות התקדמות ומדידות גוף");
        open.setTooltipText("תמונות התקדמות");
        open.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                startActivity(new Intent(CoachActivity.this,
                        BodyProgressActivity.class));
            }
        });
        card.addView(open);
        return card;
    }

    // ---- coach principles (v1.6) ----
    /**
     * General, publicly discussed athletic-training principles in our own
     * original Hebrew wording, inspired by Jeff Cavaliere (ATHLEAN-X).
     * Not an official program; no proprietary content copied.
     */
    private LinearLayout principlesCard() {
        LinearLayout card = Ui.card(this);
        card.addView(cardTitle("עקרונות המאמן"));
        card.addView(Ui.text(this,
                "בהשראת עקרונות ציבוריים של " + Ui.ltr("Jeff Cavaliere (ATHLEAN-X)")
                        + " — לא תוכנית רשמית.",
                13, Ui.MUTED));
        // Data-driven checks first (posture balance, neglected abs).
        for (Coach.Insight in : Coach.postureAndAbsInsights(db)) {
            TextView t = Ui.text(this, in.title, 16, Ui.ACCENT);
            t.setTypeface(Ui.fontBold(this));
            t.setPadding(0, Ui.dp(this, 8), 0, 0);
            Ui.ellipsize(t, 2);
            card.addView(t);
            card.addView(Ui.text(this, in.body, 15, Ui.TEXT));
        }
        String[][] principles = {
                {"קשה או ארוך — לא שניהם",
                 "אימון טוב הוא או עצים או ארוך, לא שניהם יחד. החזרות האחרונות, קרוב "
                         + "לכשל, הן אלה שבונות שריר; נפח קל ומיותר רק מעייף. בתרגילים "
                         + "כבדים ומורכבים עצור חזרה-שתיים לפני כשל כדי לשמור על טכניקה."},
                {"מפרקים קודם לאגו",
                 "בחר וריאציות שהמפרקים שלך אוהבים. תרגיל שכואב במפרק לא דוחפים דרכו — "
                         + "מחליפים זווית, אחיזה או תרגיל לאותו שריר. שריר צריך לעבוד קשה, "
                         + "מפרק לא צריך לסבול."},
                {"איזון דחיפה ומשיכה ליציבה",
                 "על כל דחיפה צריך משיכה. כתף אחורית ושרירי הסיבוב של הכתף שומרים על "
                         + "הכתפיים במקום, אז פייס פול בסוף ימי הדחיפה והמשיכה הוא ביטוח "
                         + "זול לכתפיים בריאות וליציבה זקופה."},
                {"אירובי אחרי המשקולות",
                 "קונדישנינג עושים אחרי אימון הכוח או ביום נפרד, לא לפני. ככה מגיעים "
                         + "למשקולות רעננים, והאירובי לא גונב כוח מהסטים החשובים."},
                {"בטן מלמטה למעלה",
                 "סדר עבודה לבטן: קודם תנועות מלמטה למעלה (הרמת רגליים, כפיפות הפוכות), "
                         + "אחר כך משולבות, ולבסוף מלמעלה למטה (כפיפות בטן). כיווץ מלא "
                         + "ומכוון בכל חזרה שווה יותר מעשרות חזרות מרושלות."},
                {"נפח איכותי, לא נפח סתם",
                 "קו מנחה: בערך " + Ui.ltr("9–16") + " סטים איכותיים לשריר בשבוע, קרוב "
                         + "לכשל. האפליקציה מציגה טווח חיצוני של " + Ui.ltr("10–20")
                         + " סטים; אם כל סט באמת קשה, הצד הנמוך של הטווח מספיק."},
                {"חימום לפני, מתיחות אחרי",
                 "לפני האימון: חימום כללי קצר ותנועתיות למפרקים שעובדים היום. מתיחות "
                         + "סטטיות ארוכות שומרים לסוף האימון או ליום מנוחה."},
        };
        for (String[] principle : principles) {
            TextView t = Ui.text(this, principle[0], 16, Ui.TEXT);
            t.setTypeface(Ui.fontBold(this));
            t.setPadding(0, Ui.dp(this, 10), 0, 0);
            Ui.ellipsize(t, 2);
            card.addView(t);
            card.addView(Ui.text(this, principle[1], 15, Ui.TEXT));
        }
        return card;
    }

    // ---- weekly volume balance ----
    private LinearLayout volumeCard() {
        LinearLayout card = Ui.card(this);
        card.addView(cardTitle("איזון נפח שבועי"));
        List<Coach.Insight> insights = Coach.volumeInsights(db);
        if (insights.isEmpty()) {
            card.addView(Ui.text(this,
                    "עוד לא נרשם אימון השבוע, אז אין נפח לנתח.", 15, Ui.MUTED));
            return card;
        }
        for (Coach.Insight in : insights) {
            TextView t = Ui.text(this, in.title, 16, Ui.TEXT);
            t.setTypeface(Ui.fontBold(this));
            t.setPadding(0, Ui.dp(this, 6), 0, 0);
            card.addView(t);
            card.addView(Ui.text(this, in.body, 15, Ui.TEXT));
        }
        return card;
    }
}
