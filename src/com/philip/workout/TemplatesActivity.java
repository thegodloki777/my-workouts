package com.philip.workout;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.List;

/** List of ready-made program templates. Tap to preview. */
public class TemplatesActivity extends Activity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        LinearLayout root = Ui.padded(this);
        root.addView(Ui.title(this, "תוכניות מוכנות"));
        root.addView(Ui.text(this,
                "התוכניות הכי מוכרות בעולם האימונים. בחר תוכנית כדי לראות את הימים והתרגילים, "
                        + "ואפשר להפעיל אותה כתוכנית הנוכחית שלך. ההיסטוריה והמשקלים תמיד נשמרים.",
                15, Ui.MUTED));

        List<Templates.Template> templates = Templates.all();
        for (int i = 0; i < templates.size(); i++) {
            final int index = i;
            Templates.Template t = templates.get(i);
            LinearLayout card = Ui.card(this);
            // Icon + weighted text column: the icon can never overlap
            // the title or the green days-per-week line.
            LinearLayout titleRow = Ui.row(this);
            android.widget.ImageView icon = Assets.iconView(this, "checklist", 48);
            icon.setContentDescription(t.name);
            LinearLayout.LayoutParams iconLp =
                    (LinearLayout.LayoutParams) icon.getLayoutParams();
            iconLp.setMarginEnd(Ui.dp(this, 12));
            icon.setLayoutParams(iconLp);
            titleRow.addView(icon);
            LinearLayout texts = Ui.column(this);
            texts.setLayoutParams(Ui.weight(1f));
            TextView name = Ui.text(this, t.name, 20, Ui.TEXT);
            name.setTypeface(Ui.fontBold(this));
            Ui.ellipsize(name, 2);
            texts.addView(name);
            TextView daysLine = Ui.text(this,
                    Ui.ltr(String.valueOf(t.days.size())) + " ימי אימון בשבוע",
                    15, Ui.ACCENT);
            Ui.ellipsize(daysLine, 1);
            texts.addView(daysLine);
            titleRow.addView(texts);
            card.addView(titleRow);
            TextView desc = Ui.text(this, t.description, 15, Ui.MUTED);
            desc.setPadding(0, Ui.dp(this, 6), 0, 0);
            card.addView(desc);
            card.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    Intent intent = new Intent(TemplatesActivity.this,
                            TemplatePreviewActivity.class);
                    intent.putExtra("templateIndex", index);
                    startActivity(intent);
                }
            });
            root.addView(card);
        }
        setContentView(Ui.scroll(this, root));
    }
}
