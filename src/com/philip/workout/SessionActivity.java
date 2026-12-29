package com.philip.workout;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Vibrator;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.List;

/**
 * Live workout session: per-set weight/reps prefilled from last time,
 * warm-up sets, in-session exercise swap, per-exercise notes, rest timer,
 * progressive-overload + PR summary on save.
 */
public class SessionActivity extends Activity {

    private static final int REQ_SWAP = 201;

    private static class SetInput {
        String weightText = "", repsText = "";
        boolean done = false;
        EditText weightEt, repsEt;
        CheckBox cb;
    }

    private static class Block {
        Db.DayExercise target; // sets/reps/rest from program
        long exerciseId;
        String nameHe, nameEn, muscle, equipment, notes;
        boolean custom;
        List<SetInput> warmups = new ArrayList<SetInput>();
        List<SetInput> working = new ArrayList<SetInput>();
        EditText notesEt;
    }

    private Db db;
    private long dayId;
    private String dayName = "";
    private long startedMs;
    private List<Block> blocks = new ArrayList<Block>();
    private int swapBlockIndex = -1;

    // rest timer
    private final Handler handler = new Handler();
    private long timerEndMs = 0;
    private TextView timerLabel;
    private final Runnable ticker = new Runnable() {
        @Override public void run() {
            long remaining = timerEndMs - System.currentTimeMillis();
            if (remaining <= 0) {
                timerEndMs = 0;
                if (timerLabel != null) {
                    timerLabel.setText("המנוחה הסתיימה! 💪 לסט הבא");
                    timerLabel.setTextColor(Ui.GREEN);
                }
                Vibrator v = (Vibrator) getSystemService(Context.VIBRATOR_SERVICE);
                if (v != null) v.vibrate(400);
                return;
            }
            if (timerLabel != null) {
                long sec = (remaining + 999) / 1000;
                timerLabel.setText("מנוחה: " + (sec / 60) + ":"
                        + String.format("%02d", sec % 60));
                timerLabel.setTextColor(Ui.TEXT);
            }
            handler.postDelayed(this, 250);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        db = Db.get(this);
        dayId = getIntent().getLongExtra("dayId", 1);
        startedMs = savedInstanceState != null
                ? savedInstanceState.getLong("startedMs", System.currentTimeMillis())
                : System.currentTimeMillis();
        Db.Day day = db.getDay(dayId);
        dayName = day != null ? day.name : "אימון";
        for (Db.DayExercise de : db.getDayExercises(dayId)) {
            blocks.add(makeBlock(de, de.exerciseId));
        }
        buildUi();
    }

    @Override
    protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        out.putLong("startedMs", startedMs);
    }

    @Override
    public void onBackPressed() {
        new AlertDialog.Builder(this)
                .setMessage("לצאת מהאימון בלי לשמור? הסטים שסימנת לא יישמרו.")
                .setPositiveButton("צא בלי לשמור", new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int w) { finish(); }
                })
                .setNegativeButton("המשך אימון", null)
                .show();
    }

    @Override
    protected void onDestroy() {
        handler.removeCallbacks(ticker);
        super.onDestroy();
    }

    private Block makeBlock(Db.DayExercise target, long exerciseId) {
        Block b = new Block();
        b.target = target;
        fillExercise(b, exerciseId);
        return b;
    }

    private void fillExercise(Block b, long exerciseId) {
        Db.Exercise ex = db.getExercise(exerciseId);
        b.exerciseId = exerciseId;
        b.nameHe = ex != null ? ex.nameHe : "";
        b.nameEn = ex != null ? ex.nameEn : "";
        b.muscle = ex != null ? ex.muscle : "";
        b.equipment = ex != null ? ex.equipment : "";
        b.notes = ex != null && ex.notes != null ? ex.notes : "";
        b.custom = ex != null && ex.custom;
        b.warmups.clear();
        b.working.clear();
        List<Db.SetRow> last = db.lastSetsFor(exerciseId);
        for (int i = 0; i < b.target.sets; i++) {
            SetInput in = new SetInput();
            Db.SetRow prev = null;
            if (!last.isEmpty()) prev = last.get(Math.min(i, last.size() - 1));
            if (prev != null) {
                in.weightText = prev.weight > 0 ? Ui.fmtWeight(prev.weight) : "";
                in.repsText = String.valueOf(prev.reps);
            }
            b.working.add(in);
        }
    }

    /** Read all inputs back into state (and persist notes) before a rebuild. */
    private void sync() {
        for (Block b : blocks) {
            for (SetInput in : b.warmups) syncInput(in);
            for (SetInput in : b.working) syncInput(in);
            if (b.notesEt != null) {
                b.notes = b.notesEt.getText().toString();
                db.setExerciseNotes(b.exerciseId, b.notes);
            }
        }
    }

    private void syncInput(SetInput in) {
        if (in.weightEt != null) in.weightText = in.weightEt.getText().toString();
        if (in.repsEt != null) in.repsText = in.repsEt.getText().toString();
        if (in.cb != null) in.done = in.cb.isChecked();
    }

    private void startRest(int seconds) {
        if (seconds <= 0) return;
        handler.removeCallbacks(ticker);
        timerEndMs = System.currentTimeMillis() + seconds * 1000L;
        handler.post(ticker);
    }

    private void buildUi() {
        LinearLayout root = Ui.root(this);
        root.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.MATCH_PARENT));
        // Timer bar pinned below the status bar; scroll area clear of
        // the navigation bar (edge-to-edge on Android 15+).
        Ui.applySystemBarInsets(root);

        // Timer bar (pinned top)
        LinearLayout timerBar = Ui.row(this);
        timerBar.setBackgroundColor(Ui.CARD);
        int p = Ui.dp(this, 10);
        timerBar.setPadding(p, p, p, p);
        android.widget.ImageView timerIcon = Assets.iconView(this, "stopwatch", 44);
        timerIcon.setContentDescription("טיימר מנוחה");
        LinearLayout.LayoutParams timerIconLp =
                (LinearLayout.LayoutParams) timerIcon.getLayoutParams();
        timerIconLp.setMarginEnd(Ui.dp(this, 8));
        timerIcon.setLayoutParams(timerIconLp);
        timerBar.addView(timerIcon);
        timerLabel = Ui.text(this, timerEndMs > 0 ? "מנוחה: …" : "מנוחה: —", 20, Ui.TEXT);
        timerLabel.setLayoutParams(Ui.weight(1f));
        timerBar.addView(timerLabel);
        Button plus30 = Ui.smallButton(this, "+30 שנ׳");
        plus30.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                if (timerEndMs == 0) startRest(30);
                else timerEndMs += 30000;
            }
        });
        timerBar.addView(plus30);
        Button skip = Ui.smallButton(this, "דלג");
        skip.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                handler.removeCallbacks(ticker);
                timerEndMs = 0;
                timerLabel.setText("מנוחה: —");
                timerLabel.setTextColor(Ui.TEXT);
            }
        });
        timerBar.addView(skip);
        root.addView(timerBar);

        LinearLayout content = Ui.padded(this);
        content.addView(Ui.title(this, dayName));
        if (blocks.isEmpty()) {
            content.addView(Ui.text(this,
                    "אין תרגילים ביום הזה. חזור למסך הראשי וערוך את התוכנית.", 16, Ui.MUTED));
        }
        for (int i = 0; i < blocks.size(); i++) {
            content.addView(blockView(blocks.get(i), i));
        }

        // Plate calculator + finish side by side, no full-width dead space.
        LinearLayout bottomRow = Ui.row(this);
        LinearLayout plates = Ui.iconTile(this, "kettlebell", "מחשבון פלטות", 64);
        plates.setLayoutParams(Ui.weight(1f));
        plates.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                PlateCalculator.show(SessionActivity.this, 0);
            }
        });
        bottomRow.addView(plates);

        LinearLayout finish = Ui.iconTile(this, "trophy", "סיים אימון ושמור", 64);
        finish.setLayoutParams(Ui.weight(1f));
        finish.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { finishWorkout(); }
        });
        bottomRow.addView(finish);
        content.addView(bottomRow);

        root.addView(Ui.scroll(this, content),
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));
        setContentView(root);
        if (timerEndMs > 0) {
            handler.removeCallbacks(ticker);
            handler.post(ticker);
        }
    }

    private View blockView(final Block b, final int blockIndex) {
        LinearLayout card = Ui.card(this);
        LinearLayout headerRow = Ui.row(this);
        headerRow.addView(Assets.exerciseThumb(this, b.nameHe, b.nameEn,
                b.muscle, b.custom, 84, true));
        LinearLayout headerTexts = Ui.column(this);
        headerTexts.setLayoutParams(Ui.weight(1f));
        TextView name = Ui.text(this, (blockIndex + 1) + ". " + b.nameHe, 20, Ui.TEXT);
        name.setTypeface(Ui.fontBold(this));
        Ui.ellipsize(name, 2);
        headerTexts.addView(name);
        TextView target = Ui.text(this,
                "יעד: " + Ui.setsReps(b.target.sets, b.target.repMin, b.target.repMax)
                        + " · מנוחה " + Ui.ltr(String.valueOf(b.target.restSec))
                        + " שנ׳ · " + b.muscle,
                15, Ui.ACCENT);
        Ui.ellipsize(target, 2);
        headerTexts.addView(target);
        headerRow.addView(headerTexts);
        card.addView(headerRow);

        String cue = Cues.cueFor(b.nameEn);
        if (cue != null) card.addView(Ui.text(this, "💡 " + cue, 14, Ui.MUTED));

        List<Db.SetRow> last = db.lastSetsFor(b.exerciseId);
        if (last.isEmpty()) {
            card.addView(Ui.text(this, "אין היסטוריה עדיין — הכנס משקל התחלתי.", 14, Ui.MUTED));
        } else {
            StringBuilder sb = new StringBuilder("בפעם הקודמת: ");
            for (int i = 0; i < last.size(); i++) {
                if (i > 0) sb.append(", ");
                sb.append(Ui.weightReps(last.get(i).weight, last.get(i).reps));
            }
            card.addView(Ui.text(this, sb.toString(), 14, Ui.MUTED));
        }
        String suggestion = db.suggestionFor(b.exerciseId, b.target.sets,
                b.target.repMin, b.target.repMax);
        if (suggestion != null) {
            card.addView(Ui.text(this, "🎯 " + suggestion, 15, Ui.GREEN));
        }

        // notes / machine setup
        b.notesEt = Ui.textInput(this, "הערה קבועה: גובה מושב, פין, אחיזה…");
        b.notesEt.setText(b.notes);
        card.addView(b.notesEt);

        // warm-up sets
        for (int i = 0; i < b.warmups.size(); i++) {
            card.addView(setRow(b, b.warmups.get(i), "חימום", true, i));
        }
        // working sets
        for (int i = 0; i < b.working.size(); i++) {
            card.addView(setRow(b, b.working.get(i), "סט " + (i + 1), false, i));
        }

        LinearLayout actions = Ui.row(this);
        LinearLayout addWarmup = Ui.iconButton(this, "flame",
                "הוסף סט חימום: " + b.nameHe);
        addWarmup.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                sync();
                SetInput in = new SetInput();
                double first = b.working.isEmpty() ? 0
                        : Ui.parseDouble(b.working.get(0).weightText, 0);
                if (first > 0) in.weightText = Ui.fmtWeight(Math.round(first * 0.5 / 2.5) * 2.5);
                in.repsText = "8";
                b.warmups.add(in);
                buildUi();
            }
        });
        actions.addView(addWarmup);

        LinearLayout swap = Ui.iconButton(this, "shoe",
                "החלף תרגיל רק לאימון הזה: " + b.nameHe);
        swap.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                sync();
                swapBlockIndex = blockIndex;
                Intent i = new Intent(SessionActivity.this, LibraryActivity.class);
                i.putExtra("swapMode", true);
                startActivityForResult(i, REQ_SWAP);
            }
        });
        actions.addView(swap);

        if ("מוט".equals(b.equipment)) {
            LinearLayout plates = Ui.iconButton(this, "kettlebell",
                    "מחשבון פלטות: " + b.nameHe);
            plates.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    sync();
                    double w = b.working.isEmpty() ? 0
                            : Ui.parseDouble(b.working.get(0).weightText, 0);
                    PlateCalculator.show(SessionActivity.this, w);
                }
            });
            actions.addView(plates);
        }
        card.addView(actions);
        return card;
    }

    private View setRow(final Block b, final SetInput in, String label,
                        final boolean warmup, final int index) {
        LinearLayout row = Ui.row(this);
        TextView lbl = Ui.text(this, label, 16, warmup ? Ui.MUTED : Ui.TEXT);
        Ui.ellipsize(lbl, 1);
        LinearLayout.LayoutParams lblLp = Ui.weight(0.9f);
        lblLp.setMarginEnd(Ui.dp(this, 8));
        lbl.setLayoutParams(lblLp);
        row.addView(lbl);

        in.weightEt = Ui.input(this, "ק\"ג", true);
        in.weightEt.setText(in.weightText);
        LinearLayout.LayoutParams wLp = Ui.weight(1f);
        wLp.setMargins(0, Ui.dp(this, 4), 0, Ui.dp(this, 4));
        wLp.setMarginEnd(Ui.dp(this, 8));
        in.weightEt.setLayoutParams(wLp);
        row.addView(in.weightEt);

        in.repsEt = Ui.input(this, "חזרות", false);
        in.repsEt.setText(in.repsText);
        LinearLayout.LayoutParams rLp = Ui.weight(1f);
        rLp.setMargins(0, Ui.dp(this, 4), 0, Ui.dp(this, 4));
        rLp.setMarginEnd(Ui.dp(this, 8));
        in.repsEt.setLayoutParams(rLp);
        row.addView(in.repsEt);

        in.cb = new CheckBox(this);
        in.cb.setChecked(in.done);
        in.cb.setMinHeight(Ui.dp(this, 56));
        in.cb.setMinWidth(Ui.dp(this, 56));
        in.cb.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                if (in.cb.isChecked()) startRest(b.target.restSec);
            }
        });
        row.addView(in.cb);

        if (warmup) {
            Button remove = Ui.smallButton(this, "✕");
            remove.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    sync();
                    b.warmups.remove(index);
                    buildUi();
                }
            });
            row.addView(remove);
        }
        return row;
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQ_SWAP && resultCode == RESULT_OK && data != null
                && swapBlockIndex >= 0 && swapBlockIndex < blocks.size()) {
            long exerciseId = data.getLongExtra("exerciseId", -1);
            if (exerciseId > 0) {
                // Swap for this session only; saved program unchanged.
                fillExercise(blocks.get(swapBlockIndex), exerciseId);
                Toast.makeText(this, "התרגיל הוחלף לאימון הזה בלבד",
                        Toast.LENGTH_SHORT).show();
            }
            swapBlockIndex = -1;
            buildUi();
        }
    }

    private void finishWorkout() {
        sync();
        List<Object[]> rows = new ArrayList<Object[]>();
        List<String> summary = new ArrayList<String>();
        int workingDone = 0;

        for (Block b : blocks) {
            // previous bests (before saving) for PR detection
            List<Db.ExerciseSession> hist = db.historyFor(b.exerciseId);
            double prevTop = 0, prevEst = 0;
            for (Db.ExerciseSession s : hist) {
                if (s.topWeight() > prevTop) prevTop = s.topWeight();
                if (s.bestEst1Rm() > prevEst) prevEst = s.bestEst1Rm();
            }

            int idx = 0;
            for (SetInput in : b.warmups) {
                int reps = Ui.parseInt(in.repsText, 0);
                if (in.done && reps > 0) {
                    rows.add(new Object[]{b.exerciseId, b.nameHe, idx++,
                            Ui.parseDouble(in.weightText, 0), reps, Boolean.TRUE});
                }
            }
            List<SetInput> doneWorking = new ArrayList<SetInput>();
            for (SetInput in : b.working) {
                int reps = Ui.parseInt(in.repsText, 0);
                if (in.done && reps > 0) {
                    doneWorking.add(in);
                    rows.add(new Object[]{b.exerciseId, b.nameHe, idx++,
                            Ui.parseDouble(in.weightText, 0), reps, Boolean.FALSE});
                    workingDone++;
                }
            }
            if (doneWorking.isEmpty()) continue;

            double top = 0, bestEst = 0;
            boolean allTop = doneWorking.size() >= b.target.sets;
            boolean missed = false;
            for (SetInput in : doneWorking) {
                double w = Ui.parseDouble(in.weightText, 0);
                int reps = Ui.parseInt(in.repsText, 0);
                if (w > top) top = w;
                double est = w * (1.0 + reps / 30.0);
                if (est > bestEst) bestEst = est;
                if (reps < b.target.repMax) allTop = false;
                if (reps < b.target.repMin) missed = true;
            }
            StringBuilder line = new StringBuilder(b.nameHe).append(": ");
            if (!hist.isEmpty() && top > 0 && (top > prevTop || bestEst > prevEst + 0.01)) {
                line.append("🏆 שיא אישי חדש! ");
            }
            if (top <= 0) {
                line.append("משקל גוף — נסה להוסיף חזרות בפעם הבאה.");
            } else if (allTop) {
                double inc = Db.isLowerBody(b.muscle) ? 5.0 : 2.5;
                line.append("כל הסטים ביעד העליון 💪 בפעם הבאה נסה ")
                        .append(Ui.fmtWeight(top + inc)).append(" ק\"ג.");
            } else if (missed) {
                line.append("הישאר על ").append(Ui.fmtWeight(top))
                        .append(" ק\"ג ונסה להוסיף חזרות.");
            } else {
                line.append("הישאר על ").append(Ui.fmtWeight(top))
                        .append(" ק\"ג ונסה להגיע ל־").append(b.target.repMax)
                        .append(" חזרות בכל הסטים.");
            }
            summary.add(line.toString());
        }

        if (workingDone == 0) {
            Toast.makeText(this, "סמן לפחות סט אחד כבוצע (✓) לפני השמירה",
                    Toast.LENGTH_LONG).show();
            return;
        }

        db.saveSession(dayId, dayName, rows, startedMs);
        long mins = Math.max(1, (System.currentTimeMillis() - startedMs) / 60000);
        StringBuilder msg = new StringBuilder();
        msg.append("משך האימון: ").append(mins).append(" דקות\n\n");
        for (String line : summary) msg.append("• ").append(line).append("\n");

        new AlertDialog.Builder(this)
                .setTitle("האימון נשמר ✓")
                .setMessage(msg.toString())
                .setPositiveButton("מעולה", new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int w) { finish(); }
                })
                .setCancelable(false)
                .show();
    }
}
