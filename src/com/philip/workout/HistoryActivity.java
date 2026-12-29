package com.philip.workout;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.List;

/** Past workouts list with duration and per-exercise detail. */
public class HistoryActivity extends Activity {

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
        root.addView(Ui.title(this, "אימונים קודמים"));
        List<Db.SessionInfo> sessions = db.getSessions();
        if (sessions.isEmpty()) {
            root.addView(Ui.text(this, "עדיין אין אימונים שמורים.", 16, Ui.MUTED));
        }
        for (final Db.SessionInfo s : sessions) {
            LinearLayout card = Ui.card(this);
            TextView name = Ui.text(this,
                    (s.dayName != null ? s.dayName : "אימון") + " · " + Ui.fmtDateTime(s.dateMs),
                    18, Ui.TEXT);
            name.setTypeface(Ui.fontBold(this));
            Ui.ellipsize(name, 2);
            card.addView(name);
            StringBuilder meta = new StringBuilder();
            meta.append(s.setCount).append(" סטים");
            if (s.startedMs > 0 && s.finishedMs > s.startedMs) {
                long mins = Math.max(1, (s.finishedMs - s.startedMs) / 60000);
                meta.append(" · משך: ").append(mins).append(" דקות");
            }
            card.addView(Ui.text(this, meta.toString(), 15, Ui.ACCENT));
            for (String line : db.sessionDetail(s.id)) {
                card.addView(Ui.text(this, "• " + line, 15, Ui.MUTED));
            }
            Button delete = Ui.smallButton(this, "מחק אימון");
            LinearLayout.LayoutParams delLp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT);
            delLp.setMargins(0, Ui.dp(this, 8), 0, 0);
            delete.setLayoutParams(delLp);
            delete.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    new AlertDialog.Builder(HistoryActivity.this)
                            .setMessage("למחוק את האימון הזה מההיסטוריה?")
                            .setPositiveButton("מחק", new DialogInterface.OnClickListener() {
                                @Override public void onClick(DialogInterface d, int w) {
                                    db.deleteSession(s.id);
                                    buildUi();
                                }
                            })
                            .setNegativeButton("ביטול", null)
                            .show();
                }
            });
            card.addView(delete);
            root.addView(card);
        }
        setContentView(Ui.scroll(this, root));
    }
}
