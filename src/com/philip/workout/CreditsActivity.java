package com.philip.workout;

import android.app.Activity;
import android.os.Bundle;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

/**
 * Image credits: exercise demo images come from wger (wger.de) under
 * per-image Creative Commons licenses (CC-BY-SA / CC-BY / CC0).
 * Data is bundled in assets/credits.json; same file as image-credits.json
 * in the source tree.
 */
public class CreditsActivity extends Activity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        LinearLayout root = Ui.padded(this);
        root.addView(Ui.title(this, "קרדיטים לתמונות"));
        root.addView(Ui.text(this,
                "תמונות ואנימציות ביצוע התרגילים מגיעות מפרויקט wger (wger.de) "
                        + "תחת רישיונות Creative Commons, כמפורט ליד כל פריט. "
                        + "התמונות הוקטנו ונדחסו, והאנימציות נחתכו לקטע חוזר מתוך סרטוני wger, "
                        + "לצורך שילוב באפליקציה. "
                        + "האייקונים נחתכו מתמונת הרפרנס של פיליפ. "
                        + "הגופן באפליקציה הוא Heebo (רישיון SIL Open Font License).",
                15, Ui.MUTED));

        try {
            InputStream in = getAssets().open("credits.json");
            BufferedReader r = new BufferedReader(
                    new InputStreamReader(in, StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = r.readLine()) != null) sb.append(line);
            r.close();
            JSONObject creditsRoot = new JSONObject(sb.toString());
            JSONArray images = creditsRoot.getJSONArray("images");
            for (int i = 0; i < images.length(); i++) {
                JSONObject c = images.getJSONObject(i);
                LinearLayout card = Ui.card(this);
                TextView name = Ui.text(this, c.optString("exercise_en"), 16, Ui.TEXT);
                name.setTypeface(Ui.fontBold(this));
                card.addView(name);
                String author = c.optString("author");
                card.addView(Ui.text(this,
                        "מקור: wger.de · תרגיל: " + c.optString("wger_exercise_name")
                                + "\nרישיון: " + c.optString("license")
                                + (author.length() > 0 ? "\nמחבר: " + author : ""),
                        14, Ui.MUTED));
                root.addView(card);
            }
            JSONArray anims = creditsRoot.optJSONArray("animations");
            if (anims != null && anims.length() > 0) {
                root.addView(Ui.title(this, "קרדיטים לאנימציות"));
                for (int i = 0; i < anims.length(); i++) {
                    JSONObject c = anims.getJSONObject(i);
                    LinearLayout card = Ui.card(this);
                    TextView name = Ui.text(this, c.optString("exercise_en"),
                            16, Ui.TEXT);
                    name.setTypeface(Ui.fontBold(this));
                    card.addView(name);
                    String author = c.optString("author");
                    card.addView(Ui.text(this,
                            "מקור: wger.de (סרטון) · תרגיל: "
                                    + c.optString("wger_exercise_name")
                                    + "\nרישיון: " + c.optString("license")
                                    + (author.length() > 0
                                            ? "\nמחבר: " + author : ""),
                            14, Ui.MUTED));
                    root.addView(card);
                }
            }
        } catch (Exception e) {
            root.addView(Ui.text(this, "לא ניתן לטעון את רשימת הקרדיטים.",
                    15, Ui.MUTED));
        }
        setContentView(Ui.scroll(this, root));
    }
}
