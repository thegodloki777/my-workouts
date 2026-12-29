package com.philip.workout;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Map;

/** Progress: weekly volume per muscle, bodyweight log, per-exercise history. */
public class ProgressActivity extends Activity {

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

    private long weekStartMs() {
        Calendar c = Calendar.getInstance();
        c.set(Calendar.HOUR_OF_DAY, 0);
        c.set(Calendar.MINUTE, 0);
        c.set(Calendar.SECOND, 0);
        c.set(Calendar.MILLISECOND, 0);
        // Week starts Sunday (Israel)
        int dow = c.get(Calendar.DAY_OF_WEEK); // 1=Sunday
        c.add(Calendar.DAY_OF_MONTH, -(dow - 1));
        return c.getTimeInMillis();
    }

    private void buildUi() {
        LinearLayout root = Ui.padded(this);
        root.addView(Ui.title(this, "התקדמות"));

        // ---- weekly volume ----
        LinearLayout volCard = Ui.card(this);
        TextView volTitle = Ui.text(this, "נפח שבועי — סטים לשריר (השבוע)", 18, Ui.TEXT);
        volTitle.setTypeface(Ui.fontBold(this));
        volCard.addView(volTitle);
        volCard.addView(Ui.text(this,
                "יעד כללי: " + Ui.ltr("10–20") + " סטים שבועיים לשריר. סטים של חימום לא נספרים.",
                14, Ui.MUTED));
        Map<String, Integer> volume = db.weeklyVolume(weekStartMs());
        for (String muscle : Db.MUSCLES) {
            int sets = volume.containsKey(muscle) ? volume.get(muscle) : 0;
            LinearLayout row = Ui.row(this);
            TextView label = Ui.text(this, muscle, 15, Ui.TEXT);
            Ui.ellipsize(label, 1);
            label.setLayoutParams(Ui.weight(1.2f));
            row.addView(label);
            // simple bar: 20 sets = full width segment of blocks
            StringBuilder bar = new StringBuilder();
            int blocks = Math.min(20, sets);
            for (int i = 0; i < blocks; i++) bar.append("█");
            int color = sets == 0 ? Ui.MUTED : (sets >= 10 && sets <= 20 ? Ui.GREEN : Ui.ACCENT);
            TextView barView = Ui.text(this, bar.toString(), 13, color);
            Ui.ellipsize(barView, 1);
            barView.setLayoutParams(Ui.weight(2f));
            row.addView(barView);
            TextView count = Ui.text(this, sets + " סטים", 15,
                    sets == 0 ? Ui.MUTED : Ui.TEXT);
            Ui.ellipsize(count, 1);
            count.setLayoutParams(Ui.weight(0.8f));
            row.addView(count);
            volCard.addView(row);
        }
        root.addView(volCard);

        // ---- bodyweight ----
        LinearLayout bwCard = Ui.card(this);
        TextView bwTitle = Ui.text(this, "משקל גוף", 18, Ui.TEXT);
        bwTitle.setTypeface(Ui.fontBold(this));
        bwCard.addView(bwTitle);
        List<Object[]> bw = db.bodyweightHistory();
        if (bw.isEmpty()) {
            bwCard.addView(Ui.text(this, "עדיין אין מדידות. הוסף את המשקל שלך היום.", 14, Ui.MUTED));
        } else {
            List<Double> values = new ArrayList<Double>();
            for (Object[] e : bw) values.add((Double) e[1]);
            ChartView chart = new ChartView(this);
            chart.setData(values, null);
            bwCard.addView(chart);
            int from = Math.max(0, bw.size() - 5);
            for (int i = bw.size() - 1; i >= from; i--) {
                bwCard.addView(Ui.text(this,
                        Ui.fmtDate((Long) bw.get(i)[0]) + " — "
                                + Ui.fmtWeight((Double) bw.get(i)[1]) + " ק\"ג",
                        15, Ui.MUTED));
            }
        }
        LinearLayout bwRow = Ui.row(this);
        final EditText bwInput = Ui.input(this, "משקל בק\"ג", true);
        bwInput.setLayoutParams(Ui.weight(1f));
        bwRow.addView(bwInput);
        LinearLayout bwAdd = Ui.iconButton(this, "heart", "הוסף מדידת משקל גוף");
        bwAdd.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                double kg = Ui.parseDouble(bwInput.getText().toString(), 0);
                if (kg <= 0 || kg > 400) {
                    Toast.makeText(ProgressActivity.this, "הכנס משקל תקין",
                            Toast.LENGTH_SHORT).show();
                    return;
                }
                db.addBodyweight(kg);
                buildUi();
            }
        });
        bwRow.addView(bwAdd);
        bwCard.addView(bwRow);
        root.addView(bwCard);

        // ---- per-exercise progress ----
        root.addView(Ui.text(this, "התקדמות לפי תרגיל", 19, Ui.TEXT));
        List<Object[]> exercises = db.exercisesWithHistory();
        if (exercises.isEmpty()) {
            root.addView(Ui.text(this,
                    "עדיין אין אימונים שמורים. אחרי האימון הראשון תראה כאן את ההתקדמות שלך.",
                    15, Ui.MUTED));
        }
        for (final Object[] row : exercises) {
            LinearLayout card = Ui.card(this);
            LinearLayout cardRow = Ui.row(this);
            Db.Exercise full = db.getExercise((Long) row[0]);
            cardRow.addView(Assets.exerciseThumb(this, (String) row[1],
                    full != null ? full.nameEn : null, (String) row[2],
                    full != null && full.custom, 72));
            LinearLayout texts = Ui.column(this);
            texts.setLayoutParams(Ui.weight(1f));
            TextView name = Ui.text(this, (String) row[1], 18, Ui.TEXT);
            name.setTypeface(Ui.fontBold(this));
            Ui.ellipsize(name, 2);
            texts.addView(name);
            double top = row[4] != null ? (Double) row[4] : 0;
            TextView meta = Ui.text(this,
                    row[2] + " · " + row[3] + " אימונים · שיא: "
                            + (top > 0 ? Ui.fmtWeight(top) + " ק\"ג" : "משקל גוף"),
                    15, Ui.MUTED);
            Ui.ellipsize(meta, 2);
            texts.addView(meta);
            cardRow.addView(texts);
            card.addView(cardRow);
            card.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    Intent i = new Intent(ProgressActivity.this,
                            ExerciseProgressActivity.class);
                    i.putExtra("exerciseId", (Long) row[0]);
                    startActivity(i);
                }
            });
            root.addView(card);
        }

        setContentView(Ui.scroll(this, root));
    }
}
