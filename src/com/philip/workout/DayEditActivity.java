package com.philip.workout;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.List;

/** Program builder for one day: add/remove/reorder, sets/reps/rest. */
public class DayEditActivity extends Activity {

    private Db db;
    private long dayId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        db = Db.get(this);
        dayId = getIntent().getLongExtra("dayId", 1);
    }

    @Override
    protected void onResume() {
        super.onResume();
        buildUi();
    }

    private void buildUi() {
        Db.Day day = db.getDay(dayId);
        LinearLayout root = Ui.padded(this);
        root.addView(Ui.title(this, day != null ? day.name : "עריכת תוכנית"));
        root.addView(Ui.text(this,
                "בנה את האימון שלך: הוסף תרגילים מהמאגר, סדר אותם, וקבע סטים, חזרות ומנוחה. "
                        + "שינוי התוכנית לא מוחק היסטוריית אימונים.",
                15, Ui.MUTED));

        final List<Db.DayExercise> items = db.getDayExercises(dayId);
        if (items.isEmpty()) {
            root.addView(Ui.text(this, "אין תרגילים ביום הזה עדיין.", 16, Ui.MUTED));
        }
        for (int idx = 0; idx < items.size(); idx++) {
            final int i = idx;
            final Db.DayExercise de = items.get(idx);
            LinearLayout card = Ui.card(this);
            LinearLayout cardRow = Ui.row(this);
            Db.Exercise full = db.getExercise(de.exerciseId);
            cardRow.addView(Assets.exerciseThumb(this, de.nameHe, de.nameEn,
                    de.muscle, full != null && full.custom, 72));
            LinearLayout texts = Ui.column(this);
            texts.setLayoutParams(Ui.weight(1f));
            TextView name = Ui.text(this, (i + 1) + ". " + de.nameHe, 18, Ui.TEXT);
            name.setTypeface(Ui.fontBold(this));
            Ui.ellipsize(name, 2);
            texts.addView(name);
            TextView meta = Ui.text(this,
                    Ui.setsReps(de.sets, de.repMin, de.repMax)
                            + " · מנוחה " + Ui.ltr(String.valueOf(de.restSec))
                            + " שנ׳ · " + de.muscle,
                    15, Ui.MUTED);
            Ui.ellipsize(meta, 2);
            texts.addView(meta);
            cardRow.addView(texts);
            card.addView(cardRow);

            LinearLayout row = Ui.row(this);
            row.setPadding(0, Ui.dp(this, 4), 0, 0);
            Button up = Ui.smallButton(this, "▲");
            up.setEnabled(i > 0);
            up.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    db.swapPositions(items.get(i), items.get(i - 1));
                    buildUi();
                }
            });
            Button down = Ui.smallButton(this, "▼");
            down.setEnabled(i < items.size() - 1);
            down.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    db.swapPositions(items.get(i), items.get(i + 1));
                    buildUi();
                }
            });
            LinearLayout edit = Ui.iconButton(this, "gear",
                    "עריכת סטים וחזרות: " + de.nameHe);
            edit.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) { showEditDialog(de); }
            });
            Button remove = Ui.smallButton(this, "הסר");
            remove.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    new AlertDialog.Builder(DayEditActivity.this)
                            .setMessage("להסיר את " + de.nameHe + " מהיום הזה? ההיסטוריה שלו תישמר.")
                            .setPositiveButton("הסר", new DialogInterface.OnClickListener() {
                                @Override public void onClick(DialogInterface d, int w) {
                                    db.removeFromDay(de.id);
                                    buildUi();
                                }
                            })
                            .setNegativeButton("ביטול", null)
                            .show();
                }
            });
            row.addView(up);
            row.addView(down);
            row.addView(edit);
            row.addView(remove);
            card.addView(row);
            root.addView(card);
        }

        LinearLayout add = Ui.iconTile(this, "dumbbell",
                "הוסף תרגיל מהמאגר", 56);
        LinearLayout.LayoutParams addLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        addLp.setMargins(0, Ui.dp(this, 8), 0, Ui.dp(this, 4));
        add.setLayoutParams(addLp);
        add.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                Intent intent = new Intent(DayEditActivity.this, LibraryActivity.class);
                intent.putExtra("dayId", dayId);
                startActivity(intent);
            }
        });
        root.addView(add);

        setContentView(Ui.scroll(this, root));
    }

    private void showEditDialog(final Db.DayExercise de) {
        LinearLayout box = Ui.padded(this);
        final EditText sets = labeledNumber(box, "מספר סטים", de.sets);
        final EditText repMin = labeledNumber(box, "חזרות — מינימום", de.repMin);
        final EditText repMax = labeledNumber(box, "חזרות — מקסימום", de.repMax);
        final EditText rest = labeledNumber(box, "מנוחה בין סטים (שניות)", de.restSec);

        new AlertDialog.Builder(this)
                .setTitle(de.nameHe)
                .setView(box)
                .setPositiveButton("שמור", new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int w) {
                        int s = Math.max(1, Math.min(10, Ui.parseInt(sets.getText().toString(), de.sets)));
                        int rMin = Math.max(1, Ui.parseInt(repMin.getText().toString(), de.repMin));
                        int rMax = Math.max(rMin, Ui.parseInt(repMax.getText().toString(), de.repMax));
                        int r = Math.max(0, Ui.parseInt(rest.getText().toString(), de.restSec));
                        db.updateDayExercise(de.id, s, rMin, rMax, r);
                        buildUi();
                    }
                })
                .setNegativeButton("ביטול", null)
                .show();
    }

    private EditText labeledNumber(LinearLayout box, String label, int value) {
        box.addView(Ui.text(this, label, 15, Ui.MUTED));
        EditText e = Ui.input(this, "", false);
        e.setText(String.valueOf(value));
        e.setSelectAllOnFocus(true);
        box.addView(e);
        return e;
    }
}
