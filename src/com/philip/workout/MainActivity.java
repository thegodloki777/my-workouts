package com.philip.workout;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;

public class MainActivity extends Activity {

    private static final int REQ_EXPORT = 101;
    private static final int REQ_IMPORT = 102;
    private Db db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        db = Db.get(this);
    }

    @Override
    protected void onResume() {
        super.onResume();
        buildUi();
    }

    private void buildUi() {
        LinearLayout root = Ui.padded(this);
        LinearLayout header = Ui.row(this);
        TextView appTitle = Ui.title(this, "האימונים שלי 💪");
        appTitle.setLayoutParams(Ui.weight(1f));
        header.addView(appTitle);
        LinearLayout settingsBtn = Ui.iconButton(this, "gear",
                "הגדרות: גיבוי וקרדיטים");
        settingsBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { showSettingsDialog(); }
        });
        header.addView(settingsBtn);
        root.addView(header);
        List<Db.Day> days = db.getDays();
        TextView subtitle = Ui.text(this,
                "התוכנית הנוכחית: " + Ui.ltr(String.valueOf(days.size())) + " ימי אימון בשבוע", 15, Ui.MUTED);
        subtitle.setPadding(0, 0, 0, Ui.dp(this, 12));
        root.addView(subtitle);

        // Smart-coach headline card (tap opens the coach screen).
        LinearLayout coachCard = Ui.card(this);
        coachCard.setBackground(Ui.roundedBorder(Ui.CARD, Ui.ACCENT, 14, this));
        LinearLayout coachRow = Ui.row(this);
        coachRow.addView(Assets.iconView(this, "medal", 52));
        LinearLayout coachTexts = Ui.column(this);
        coachTexts.setLayoutParams(Ui.weight(1f));
        coachTexts.setPadding(Ui.dp(this, 8), 0, 0, 0);
        TextView coachTitle = Ui.text(this, "המאמן החכם", 17, Ui.ACCENT);
        coachTitle.setTypeface(Ui.fontBold(this));
        Ui.ellipsize(coachTitle, 1);
        coachTexts.addView(coachTitle);
        TextView coachHeadline = Ui.text(this, Coach.headline(db), 15, Ui.TEXT);
        Ui.ellipsize(coachHeadline, 3);
        coachTexts.addView(coachHeadline);
        coachRow.addView(coachTexts);
        coachCard.addView(coachRow);
        coachCard.setContentDescription("המאמן החכם");
        coachCard.setTooltipText("המאמן החכם");
        coachCard.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                startActivity(new Intent(MainActivity.this, CoachActivity.class));
            }
        });
        root.addView(coachCard);
        int nextIndex = nextWorkoutIndex(days);
        for (int di = 0; di < days.size(); di++) {
            final Db.Day day = days.get(di);
            boolean isNext = di == nextIndex;
            LinearLayout card = Ui.card(this);
            if (isNext) {
                card.setBackground(Ui.roundedBorder(Ui.CARD, Ui.ACCENT, 14, this));
            }
            // Tight card: text column + play (prominent) + edit, one row.
            LinearLayout row = Ui.row(this);
            LinearLayout texts = Ui.column(this);
            texts.setLayoutParams(Ui.weight(1f));
            LinearLayout titleRow = Ui.row(this);
            TextView name = Ui.text(this, day.name, 20, Ui.TEXT);
            Ui.ellipsize(name, 1);
            name.setTypeface(Ui.fontBold(this));
            name.setLayoutParams(Ui.weight(1f));
            titleRow.addView(name);
            if (isNext) {
                TextView chip = Ui.chipLabel(this, "הבא בתור");
                LinearLayout.LayoutParams chipLp =
                        (LinearLayout.LayoutParams) chip.getLayoutParams();
                chipLp.setMarginStart(Ui.dp(this, 8));
                chip.setLayoutParams(chipLp);
                titleRow.addView(chip);
            }
            texts.addView(titleRow);
            TextView meta = Ui.text(this,
                    "יום " + day.weekday + " · " + day.focus + " · "
                            + Ui.ltr(String.valueOf(day.exerciseCount)) + " תרגילים",
                    15, Ui.MUTED);
            Ui.ellipsize(meta, 2);
            meta.setPadding(0, Ui.dp(this, 2), 0, 0);
            texts.addView(meta);
            row.addView(texts);

            LinearLayout start = Ui.iconTile(this, "play",
                    "התחל אימון: " + day.name, 56);
            LinearLayout.LayoutParams startLp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT);
            startLp.setMargins(Ui.dp(this, 4), Ui.dp(this, 4),
                    Ui.dp(this, 4), Ui.dp(this, 4));
            start.setLayoutParams(startLp);
            start.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    Intent i = new Intent(MainActivity.this, SessionActivity.class);
                    i.putExtra("dayId", day.id);
                    startActivity(i);
                }
            });
            LinearLayout edit = Ui.iconTile(this, "checklist",
                    "עריכת תוכנית: " + day.name, 48);
            LinearLayout.LayoutParams editLp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT);
            editLp.setMargins(Ui.dp(this, 4), Ui.dp(this, 4),
                    Ui.dp(this, 4), Ui.dp(this, 4));
            edit.setLayoutParams(editLp);
            edit.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    Intent i = new Intent(MainActivity.this, DayEditActivity.class);
                    i.putExtra("dayId", day.id);
                    startActivity(i);
                }
            });
            row.addView(start);
            row.addView(edit);
            card.addView(row);
            root.addView(card);
        }

        // Main navigation: icon tiles (labels in tooltip/contentDescription)
        // v1.7: torso tile is now the muscle map; library moved to the
        // dumbbell tile; settings stays on the header gear only.
        LinearLayout nav1 = Ui.row(this);
        nav1.addView(navTile("medal", "המאמן החכם", CoachActivity.class));
        nav1.addView(navTile("checklist", "תוכניות מוכנות", TemplatesActivity.class));
        nav1.addView(navTile("torso", "מפת שרירים", MuscleMapActivity.class));
        root.addView(nav1);

        LinearLayout nav2 = Ui.row(this);
        nav2.addView(navTile("dumbbell", "מאגר תרגילים", LibraryActivity.class));
        nav2.addView(navTile("chart", "התקדמות במשקלים", ProgressActivity.class));
        nav2.addView(navTile("calendar", "אימונים קודמים", HistoryActivity.class));
        root.addView(nav2);

        LinearLayout nav3 = Ui.row(this);
        LinearLayout plates = Ui.iconTile(this, "kettlebell", "מחשבון פלטות", 76);
        plates.setLayoutParams(Ui.weight(1f));
        plates.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                PlateCalculator.show(MainActivity.this, 0);
            }
        });
        nav3.addView(plates);
        nav3.addView(navTile("trophy", "תמונות התקדמות", BodyProgressActivity.class));
        nav3.addView(navTile("heart", "מדידות גוף", BodyProgressActivity.class));
        root.addView(nav3);

        setContentView(Ui.scroll(this, root));
    }


    /**
     * Index of the next workout day: the day after the most recently
     * completed session's day (matched by the session's day-name
     * snapshot against current program days). No history or no match
     * (e.g. program changed since) -> first day. Read-only.
     */
    private int nextWorkoutIndex(List<Db.Day> days) {
        if (days.isEmpty()) return -1;
        List<Db.SessionInfo> sessions = db.getSessions(); // newest first
        if (!sessions.isEmpty()) {
            String lastDayName = sessions.get(0).dayName;
            if (lastDayName != null) {
                for (int i = 0; i < days.size(); i++) {
                    if (lastDayName.equals(days.get(i).name)) {
                        return (i + 1) % days.size();
                    }
                }
            }
        }
        return 0;
    }

    private LinearLayout navTile(String icon, String labelHe,
                                 final Class<?> target) {
        LinearLayout tile = Ui.iconTile(this, icon, labelHe, 76);
        tile.setLayoutParams(Ui.weight(1f));
        tile.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                startActivity(new Intent(MainActivity.this, target));
            }
        });
        return tile;
    }

    private void showSettingsDialog() {
        final String[] items = {"ייצוא גיבוי", "ייבוא גיבוי", "קרדיטים לתמונות"};
        new AlertDialog.Builder(this)
                .setTitle("הגדרות")
                .setMessage("הגיבוי כולל את המדידות, אבל לא את תמונות ההתקדמות "
                        + "(הן נשארות רק על הטלפון הזה).")
                .setItems(items, new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int which) {
                        if (which == 0) {
                            Intent i = new Intent(Intent.ACTION_CREATE_DOCUMENT);
                            i.addCategory(Intent.CATEGORY_OPENABLE);
                            i.setType("application/json");
                            i.putExtra(Intent.EXTRA_TITLE, "my-workouts-backup.json");
                            startActivityForResult(i, REQ_EXPORT);
                        } else if (which == 1) {
                            Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
                            i.addCategory(Intent.CATEGORY_OPENABLE);
                            i.setType("*/*");
                            startActivityForResult(i, REQ_IMPORT);
                        } else {
                            startActivity(new Intent(MainActivity.this,
                                    CreditsActivity.class));
                        }
                    }
                })
                .setNegativeButton("ביטול", null)
                .show();
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (resultCode != RESULT_OK || data == null || data.getData() == null) return;
        final Uri uri = data.getData();
        if (requestCode == REQ_EXPORT) {
            try {
                OutputStream out = getContentResolver().openOutputStream(uri);
                out.write(JsonBackup.exportJson(db).getBytes(StandardCharsets.UTF_8));
                out.close();
                Toast.makeText(this, "הגיבוי נשמר ✓", Toast.LENGTH_LONG).show();
            } catch (Exception e) {
                Toast.makeText(this, "שמירת הגיבוי נכשלה: " + e.getMessage(),
                        Toast.LENGTH_LONG).show();
            }
        } else if (requestCode == REQ_IMPORT) {
            new AlertDialog.Builder(this)
                    .setTitle("ייבוא גיבוי")
                    .setMessage("הייבוא יחליף את כל הנתונים הנוכחיים (תוכנית + היסטוריה + מדידות) "
                            + "בנתוני הקובץ. תמונות ההתקדמות לא חלק מהגיבוי ולא יימחקו בייבוא. להמשיך?")
                    .setPositiveButton("כן, ייבא", new DialogInterface.OnClickListener() {
                        @Override public void onClick(DialogInterface d, int w) {
                            try {
                                InputStream in = getContentResolver().openInputStream(uri);
                                BufferedReader r = new BufferedReader(
                                        new InputStreamReader(in, StandardCharsets.UTF_8));
                                StringBuilder sb = new StringBuilder();
                                String line;
                                while ((line = r.readLine()) != null) sb.append(line).append('\n');
                                r.close();
                                JsonBackup.importJson(db, sb.toString());
                                Toast.makeText(MainActivity.this, "הגיבוי יובא ✓",
                                        Toast.LENGTH_LONG).show();
                                buildUi();
                            } catch (Exception e) {
                                Toast.makeText(MainActivity.this,
                                        "הייבוא נכשל: " + e.getMessage(),
                                        Toast.LENGTH_LONG).show();
                            }
                        }
                    })
                    .setNegativeButton("ביטול", null)
                    .show();
        }
    }
}
