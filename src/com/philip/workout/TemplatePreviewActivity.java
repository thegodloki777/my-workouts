package com.philip.workout;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Preview a template's days/exercises; apply it as the current program. */
public class TemplatePreviewActivity extends Activity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        final Db db = Db.get(this);
        int index = getIntent().getIntExtra("templateIndex", 0);
        final Templates.Template t = Templates.all().get(index);

        // English name -> Hebrew name, for display
        Map<String, String> heByEn = new HashMap<String, String>();
        for (Db.Exercise ex : db.getExercises(null, null)) {
            if (ex.nameEn != null) heByEn.put(ex.nameEn, ex.nameHe);
        }

        LinearLayout root = Ui.padded(this);
        root.addView(Ui.title(this, t.name));
        root.addView(Ui.text(this, t.description, 15, Ui.MUTED));

        for (Templates.DayDef day : t.days) {
            LinearLayout card = Ui.card(this);
            TextView name = Ui.text(this, day.name + " · " + day.weekday, 19, Ui.TEXT);
            name.setTypeface(Ui.fontBold(this));
            card.addView(name);
            card.addView(Ui.text(this, day.focus, 14, Ui.ACCENT));
            for (Templates.ExDef ex : day.exercises) {
                String he = heByEn.get(ex.nameEn);
                LinearLayout exRow = Ui.row(this);
                exRow.addView(Assets.exerciseThumb(this,
                        he != null ? he : ex.nameEn, ex.nameEn, null, false, 64));
                // Text column right beside the thumbnail, using the
                // full remaining row width (name + sets×reps lines).
                LinearLayout texts = Ui.column(this);
                texts.setLayoutParams(Ui.weight(1f));
                TextView exName = Ui.text(this,
                        he != null ? he : ex.nameEn, 17, Ui.TEXT);
                exName.setTypeface(Ui.fontBold(this));
                Ui.ellipsize(exName, 2);
                texts.addView(exName);
                TextView exMeta = Ui.text(this,
                        Ui.setsReps(ex.sets, ex.repMin, ex.repMax), 15, Ui.ACCENT);
                Ui.ellipsize(exMeta, 1);
                texts.addView(exMeta);
                exRow.addView(texts);
                LinearLayout.LayoutParams rowLp =
                        (LinearLayout.LayoutParams) exRow.getLayoutParams();
                rowLp.setMargins(0, Ui.dp(this, 4), 0, Ui.dp(this, 4));
                exRow.setLayoutParams(rowLp);
                card.addView(exRow);
            }
            root.addView(card);
        }

        LinearLayout apply = Ui.iconTile(this, "play", "הפעל תוכנית זו", 64);
        apply.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                new AlertDialog.Builder(TemplatePreviewActivity.this)
                        .setTitle("להפעיל את " + t.name + "?")
                        .setMessage("התוכנית הנוכחית שלך תוחלף בתוכנית הזו ("
                                + t.days.size() + " ימים). "
                                + "היסטוריית האימונים, המשקלים וההערות שלך יישמרו במלואם. "
                                + "אחרי ההפעלה תוכל לערוך כל יום ותרגיל כרצונך.")
                        .setPositiveButton("הפעל", new DialogInterface.OnClickListener() {
                            @Override public void onClick(DialogInterface d, int w) {
                                db.applyTemplate(t);
                                Toast.makeText(TemplatePreviewActivity.this,
                                        "התוכנית הופעלה ✓", Toast.LENGTH_LONG).show();
                                Intent home = new Intent(TemplatePreviewActivity.this,
                                        MainActivity.class);
                                home.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP);
                                startActivity(home);
                                finish();
                            }
                        })
                        .setNegativeButton("ביטול", null)
                        .show();
            }
        });
        root.addView(apply);
        setContentView(Ui.scroll(this, root));
    }
}
