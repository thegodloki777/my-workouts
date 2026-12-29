package com.philip.workout;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import java.util.List;

/**
 * Exercise library. Normal mode: tap an exercise to see its progress.
 * Picker mode (extra dayId >= 0): tap adds it to that day's program.
 */
public class LibraryActivity extends Activity {

    private Db db;
    private long pickerDayId = -1;
    private boolean swapMode = false;
    private String muscleFilter = null;
    private String subFilter = null;   // ישבן / שרירי הירך האחוריים (v1.8)
    private String titleLabel = null;  // muscle-map label for the title
    private String search = "";
    private LinearLayout listBox;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        db = Db.get(this);
        pickerDayId = getIntent().getLongExtra("dayId", -1);
        swapMode = getIntent().getBooleanExtra("swapMode", false);
        // Preset filter from the muscle map (v1.7); validated against
        // the known groups so a bad extra can never hide everything.
        String preset = getIntent().getStringExtra("muscleFilter");
        if (preset != null) {
            for (String m : Db.MUSCLES) {
                if (m.equals(preset)) muscleFilter = preset;
            }
        }
        // Sub-filter from the muscle map, only inside the combined
        // glutes/hamstrings group; validated like the preset above.
        String sub = getIntent().getStringExtra("subFilter");
        if (sub != null && "ירך אחורית וישבן".equals(muscleFilter)
                && (Db.SUB_GLUTES.equals(sub) || Db.SUB_HAMSTRINGS.equals(sub))) {
            subFilter = sub;
        }
        if (muscleFilter != null) {
            titleLabel = getIntent().getStringExtra("titleLabel");
        }
        buildUi();
    }

    private void buildUi() {
        LinearLayout root = Ui.padded(this);
        root.addView(Ui.title(this,
                swapMode ? "בחר תרגיל חלופי לאימון הזה"
                        : (pickerDayId >= 0 ? "בחר תרגיל להוספה"
                        : (muscleFilter != null ? "תרגילי " + (titleLabel != null
                                ? titleLabel : Db.displayName(muscleFilter))
                        : "מאגר תרגילים"))));

        final EditText searchBox = Ui.textInput(this, "חיפוש תרגיל…");
        if (search.length() > 0) {
            searchBox.setText(search);
            searchBox.setSelection(search.length());
        }
        searchBox.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) {
                search = s.toString();
                refreshList();
            }
            @Override public void afterTextChanged(Editable s) {}
        });
        root.addView(searchBox);

        // Muscle filter chips
        HorizontalScrollView hsv = new HorizontalScrollView(this);
        hsv.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        hsv.setHorizontalFadingEdgeEnabled(true);
        hsv.setFadingEdgeLength(Ui.dp(this, 56));
        hsv.setClipToPadding(false);
        // Clear end padding: the partially visible chip at the edge
        // reads as "scroll for more", not as a clipped/broken chip.
        hsv.setPadding(Ui.dp(this, 16), 0, Ui.dp(this, 16), 0);
        hsv.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT));
        LinearLayout chips = Ui.row(this);
        // Chips row is wider than the screen by design; wrap width here
        // (the one row that must NOT be match-parent) + end padding so
        // the last chip scrolls fully into view.
        chips.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT));
        chips.setPadding(Ui.dp(this, 24), Ui.dp(this, 4),
                Ui.dp(this, 24), Ui.dp(this, 4));
        chips.addView(chip("הכל", null));
        for (String m : Db.MUSCLES) chips.addView(chip(m, m));
        hsv.addView(chips);
        root.addView(hsv);

        LinearLayout addCustom = Ui.iconTile(this, "dumbbell",
                "הוסף תרגיל משלי", 56);
        // Compact action, not a full-width mostly-empty card.
        LinearLayout.LayoutParams addLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        addLp.setMargins(0, Ui.dp(this, 8), 0, Ui.dp(this, 4));
        addCustom.setLayoutParams(addLp);
        addCustom.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { showAddCustomDialog(); }
        });
        root.addView(addCustom);

        listBox = Ui.root(this);
        root.addView(listBox);
        setContentView(Ui.scroll(this, root));
        refreshList();
    }

    private Button chip(final String label, final String muscle) {
        Button b = Ui.smallButton(this, label);
        boolean selected = (muscle == null && muscleFilter == null)
                || (muscle != null && muscle.equals(muscleFilter));
        if (selected) {
            b.setBackground(Ui.rounded(Ui.ACCENT, 10, this));
            b.setTextColor(android.graphics.Color.BLACK);
        }
        b.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                muscleFilter = muscle;
                subFilter = null;
                titleLabel = null;
                buildUi();
            }
        });
        return b;
    }

    private void refreshList() {
        if (listBox == null) return;
        listBox.removeAllViews();
        List<Db.Exercise> exercises =
                db.getExercises(muscleFilter, search, subFilter);
        if (exercises.isEmpty()) {
            listBox.addView(Ui.text(this, "לא נמצאו תרגילים.", 16, Ui.MUTED));
            return;
        }
        String currentMuscle = null;
        for (final Db.Exercise ex : exercises) {
            if (muscleFilter == null && !ex.muscle.equals(currentMuscle)) {
                currentMuscle = ex.muscle;
                TextView h = Ui.text(this, Db.displayName(currentMuscle),
                        19, Ui.ACCENT);
                h.setTypeface(Ui.fontBold(this));
                h.setPadding(0, Ui.dp(this, 14), 0, Ui.dp(this, 6));
                listBox.addView(h);
            }
            LinearLayout card = Ui.card(this);
            LinearLayout cardRow = Ui.row(this);
            cardRow.addView(Assets.exerciseThumb(this, ex.nameHe, ex.nameEn,
                    ex.muscle, ex.custom, 80));
            LinearLayout texts = Ui.column(this);
            texts.setLayoutParams(Ui.weight(1f));
            TextView name = Ui.text(this, ex.nameHe + (ex.custom ? "  (שלי)" : ""), 18, Ui.TEXT);
            name.setTypeface(Ui.fontBold(this));
            Ui.ellipsize(name, 2);
            texts.addView(name);
            String sub = (ex.nameEn != null && ex.nameEn.length() > 0 ? ex.nameEn + " · " : "")
                    + ex.muscle + " · " + ex.equipment;
            TextView subView = Ui.text(this, sub, 14, Ui.MUTED);
            Ui.ellipsize(subView, 2);
            texts.addView(subView);
            String cue = Cues.cueFor(ex.nameEn);
            if (cue != null) {
                TextView cueView = Ui.text(this, "💡 " + cue, 14, Ui.MUTED);
                Ui.ellipsize(cueView, 2);
                texts.addView(cueView);
            }
            cardRow.addView(texts);
            card.addView(cardRow);
            card.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) { onExerciseTapped(ex); }
            });
            listBox.addView(card);
        }
    }

    private void onExerciseTapped(Db.Exercise ex) {
        if (swapMode) {
            Intent result = new Intent();
            result.putExtra("exerciseId", ex.id);
            setResult(RESULT_OK, result);
            finish();
        } else if (pickerDayId >= 0) {
            if (db.dayHasExercise(pickerDayId, ex.id)) {
                Toast.makeText(this, "התרגיל כבר בתוכנית של היום הזה",
                        Toast.LENGTH_SHORT).show();
                return;
            }
            db.addToDay(pickerDayId, ex.id);
            Toast.makeText(this, ex.nameHe + " נוסף לתוכנית ✓ (" + Ui.setsReps(3, 8, 12) + ", אפשר לערוך)",
                    Toast.LENGTH_LONG).show();
            finish();
        } else {
            Intent i = new Intent(this, ExerciseProgressActivity.class);
            i.putExtra("exerciseId", ex.id);
            startActivity(i);
        }
    }

    private void showAddCustomDialog() {
        LinearLayout box = Ui.padded(this);
        final EditText nameHe = Ui.textInput(this, "שם התרגיל בעברית *");
        final EditText nameEn = Ui.textInput(this, "שם באנגלית (לא חובה)");
        final Spinner muscleSpinner = new Spinner(this);
        muscleSpinner.setAdapter(new ArrayAdapter<String>(this,
                android.R.layout.simple_spinner_dropdown_item, Db.MUSCLES));
        final Spinner equipSpinner = new Spinner(this);
        equipSpinner.setAdapter(new ArrayAdapter<String>(this,
                android.R.layout.simple_spinner_dropdown_item, Db.EQUIPMENT));
        box.addView(nameHe);
        box.addView(nameEn);
        box.addView(Ui.text(this, "קבוצת שריר:", 15, Ui.MUTED));
        box.addView(muscleSpinner);
        box.addView(Ui.text(this, "ציוד:", 15, Ui.MUTED));
        box.addView(equipSpinner);

        new AlertDialog.Builder(this)
                .setTitle("תרגיל חדש")
                .setView(box)
                .setPositiveButton("הוסף", new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int w) {
                        String he = nameHe.getText().toString().trim();
                        if (he.length() == 0) {
                            Toast.makeText(LibraryActivity.this,
                                    "צריך שם לתרגיל", Toast.LENGTH_SHORT).show();
                            return;
                        }
                        db.addCustomExercise(he, nameEn.getText().toString().trim(),
                                Db.MUSCLES[muscleSpinner.getSelectedItemPosition()],
                                Db.EQUIPMENT[equipSpinner.getSelectedItemPosition()]);
                        Toast.makeText(LibraryActivity.this, "התרגיל נוסף ✓",
                                Toast.LENGTH_SHORT).show();
                        refreshList();
                    }
                })
                .setNegativeButton("ביטול", null)
                .show();
    }
}
