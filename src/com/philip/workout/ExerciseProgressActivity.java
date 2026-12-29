package com.philip.workout;

import android.app.Activity;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.List;

/** One exercise: cue, notes, suggestion, top-weight chart, session history with PR badges. */
public class ExerciseProgressActivity extends Activity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        final Db db = Db.get(this);
        long exerciseId = getIntent().getLongExtra("exerciseId", -1);
        final Db.Exercise ex = db.getExercise(exerciseId);

        LinearLayout root = Ui.padded(this);
        if (ex == null) {
            root.addView(Ui.text(this, "התרגיל לא נמצא.", 16, Ui.MUTED));
            setContentView(Ui.scroll(this, root));
            return;
        }
        root.addView(Ui.title(this, ex.nameHe));
        root.addView(Ui.text(this,
                (ex.nameEn != null && ex.nameEn.length() > 0 ? ex.nameEn + " · " : "")
                        + ex.muscle + " · " + ex.equipment, 15, Ui.MUTED));
        root.addView(Assets.exerciseLarge(this, ex.nameHe, ex.nameEn,
                ex.muscle, ex.custom));
        String cue = Cues.cueFor(ex.nameEn);
        if (cue != null) root.addView(Ui.text(this, "💡 " + cue, 15, Ui.TEXT));

        // persistent notes / machine setup
        final EditText notes = Ui.textInput(this, "הערה קבועה: גובה מושב, פין, אחיזה…");
        notes.setText(ex.notes != null ? ex.notes : "");
        root.addView(notes);
        Button saveNotes = Ui.button(this, "שמור הערה", false);
        saveNotes.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                db.setExerciseNotes(ex.id, notes.getText().toString());
                Toast.makeText(ExerciseProgressActivity.this, "ההערה נשמרה ✓",
                        Toast.LENGTH_SHORT).show();
            }
        });
        root.addView(saveNotes);

        Db.DayExercise target = db.programTargetFor(ex.id);
        String suggestion = target != null
                ? db.suggestionFor(ex.id, target.sets, target.repMin, target.repMax)
                : db.suggestionFor(ex.id, -1, -1, -1);
        if (suggestion != null) {
            root.addView(Ui.text(this, "🎯 " + suggestion, 16, Ui.GREEN));
        }

        List<Db.ExerciseSession> hist = db.historyFor(ex.id);
        if (hist.isEmpty()) {
            root.addView(Ui.text(this, "עדיין אין היסטוריה לתרגיל הזה.", 15, Ui.MUTED));
            setContentView(Ui.scroll(this, root));
            return;
        }

        List<Boolean> prs = Db.prFlags(hist);

        // chart of top working weight per session (PR sessions green)
        List<Double> tops = new ArrayList<Double>();
        for (Db.ExerciseSession s : hist) tops.add(s.topWeight());
        LinearLayout chartCard = Ui.card(this);
        chartCard.addView(Ui.text(this, "משקל מקסימלי לאימון (ק\"ג) · ירוק = שיא אישי",
                14, Ui.MUTED));
        ChartView chart = new ChartView(this);
        chart.setData(tops, prs);
        chartCard.addView(chart);
        root.addView(chartCard);

        // history newest first
        for (int i = hist.size() - 1; i >= 0; i--) {
            Db.ExerciseSession s = hist.get(i);
            LinearLayout card = Ui.card(this);
            String header = Ui.fmtDate(s.dateMs)
                    + (Boolean.TRUE.equals(prs.get(i)) ? "  🏆 שיא אישי!" : "");
            TextView h = Ui.text(this, header, 17,
                    Boolean.TRUE.equals(prs.get(i)) ? Ui.GREEN : Ui.TEXT);
            h.setTypeface(Ui.fontBold(this));
            card.addView(h);
            StringBuilder sb = new StringBuilder();
            for (Db.SetRow r : s.sets) {
                if (sb.length() > 0) sb.append(", ");
                if (r.warmup) sb.append("(חימום) ");
                sb.append(Ui.weightReps(r.weight, r.reps));
            }
            card.addView(Ui.text(this, sb.toString(), 16, Ui.MUTED));
            if (s.bestEst1Rm() > 0) {
                card.addView(Ui.text(this,
                        "1RM משוער: " + Ui.fmtWeight(Math.round(s.bestEst1Rm() * 2) / 2.0)
                                + " ק\"ג (הערכה בלבד)",
                        14, Ui.MUTED));
            }
            root.addView(card);
        }

        setContentView(Ui.scroll(this, root));
    }
}
