package com.philip.workout;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * Interactive muscle map (v1.7, Philip's concept; v1.8 Hebrew labels
 * exactly per his corrected Hebrew concept): front/back figure cropped
 * from his concept image (assets/musclemap/front.jpg|back.jpg, 410x945)
 * with transparent clickable hotspots over each muscle group, plus
 * native Hebrew muscle buttons beside the figure (below it on narrow
 * screens) so it stays usable even if a hotspot is slightly off.
 * Tapping a muscle opens the library filtered to that group.
 * Toggle: קדמי / אחורי. Front buttons: חזה, כתפיים,
 * יד קדמית (דו-ראשי), יד אחורית (תלת-ראשי), אמות ידיים, בטן.
 * Back buttons: גב, ישבן, ירכיים (ארבע ראשי),
 * שרירי הירך האחוריים, שרירי השוקיים. ישבן / שרירי הירך האחוריים
 * are sub-filters inside the combined "ירך אחורית וישבן" group.
 */
public class MuscleMapActivity extends Activity {

    // Figure aspect from the cropped assets (410x945 px).
    private static final float FIG_RATIO = 945f / 410f;

    private boolean front = true;
    private String selectedLabel = null;
    private LinearLayout contentBox;

    /**
     * One muscle-map entry: Hebrew button label (Philip's concept),
     * the library group it opens, and an optional sub-filter inside
     * that group (ישבן / שרירי הירך האחוריים, else null).
     */
    private static class Entry {
        final String label, muscle, sub;
        Entry(String label, String muscle, String sub) {
            this.label = label; this.muscle = muscle; this.sub = sub;
        }
    }

    private static final Entry E_CHEST = new Entry("חזה", "חזה", null);
    private static final Entry E_SHOULDERS = new Entry("כתפיים", "כתפיים", null);
    private static final Entry E_BICEPS =
            new Entry("יד קדמית (דו-ראשי)", "יד קדמית", null);
    private static final Entry E_TRICEPS =
            new Entry("יד אחורית (תלת-ראשי)", "יד אחורית", null);
    private static final Entry E_FOREARMS =
            new Entry("אמות ידיים", "אמות ידיים", null);
    private static final Entry E_ABS = new Entry("בטן", "בטן", null);
    private static final Entry E_BACK = new Entry("גב", "גב", null);
    private static final Entry E_GLUTES =
            new Entry(Db.SUB_GLUTES, "ירך אחורית וישבן", Db.SUB_GLUTES);
    private static final Entry E_QUADS =
            new Entry("ירכיים (ארבע ראשי)", "ארבע ראשי", null);
    private static final Entry E_HAMSTRINGS = new Entry(
            Db.SUB_HAMSTRINGS, "ירך אחורית וישבן", Db.SUB_HAMSTRINGS);
    private static final Entry E_CALVES =
            new Entry("שרירי השוקיים", "שוקיים", null);

    // Button order exactly as in Philip's Hebrew concept.
    private static final Entry[] FRONT_ENTRIES = {
            E_CHEST, E_SHOULDERS, E_BICEPS, E_TRICEPS, E_FOREARMS, E_ABS};
    private static final Entry[] BACK_ENTRIES = {
            E_BACK, E_GLUTES, E_QUADS, E_HAMSTRINGS, E_CALVES};

    /** One hotspot rectangle in relative figure coordinates (0..1). */
    private static class Spot {
        final Entry entry;
        final float x0, y0, x1, y1;
        Spot(Entry entry, float x0, float y0, float x1, float y1) {
            this.entry = entry; this.x0 = x0; this.y0 = y0;
            this.x1 = x1; this.y1 = y1;
        }
    }

    // Coordinates estimated against the cropped figures (documented in
    // README v1.7/v1.8). Paired muscles get one rectangle per side.
    // Front quads have no button in Philip's Hebrew concept (quads are
    // a back-view button there) but the green quads on the figure stay
    // tappable; likewise rear shoulders/triceps stay tappable on the
    // back figure. Forearm hotspots cover the lower arms (v1.8).
    private static final Spot[] FRONT_SPOTS = {
            new Spot(E_SHOULDERS, 0.02f, 0.155f, 0.25f, 0.265f),
            new Spot(E_SHOULDERS, 0.75f, 0.155f, 0.98f, 0.265f),
            new Spot(E_CHEST, 0.23f, 0.165f, 0.77f, 0.285f),
            new Spot(E_BICEPS, 0.04f, 0.265f, 0.23f, 0.40f),
            new Spot(E_BICEPS, 0.77f, 0.265f, 0.96f, 0.40f),
            new Spot(E_FOREARMS, 0.03f, 0.40f, 0.20f, 0.53f),
            new Spot(E_FOREARMS, 0.80f, 0.40f, 0.97f, 0.53f),
            new Spot(E_ABS, 0.30f, 0.285f, 0.70f, 0.435f),
            new Spot(E_QUADS, 0.17f, 0.555f, 0.47f, 0.765f),
            new Spot(E_QUADS, 0.53f, 0.555f, 0.83f, 0.765f),
    };

    private static final Spot[] BACK_SPOTS = {
            new Spot(E_SHOULDERS, 0.04f, 0.165f, 0.26f, 0.275f),
            new Spot(E_SHOULDERS, 0.74f, 0.165f, 0.96f, 0.275f),
            new Spot(E_BACK, 0.23f, 0.125f, 0.77f, 0.405f),
            new Spot(E_TRICEPS, 0.03f, 0.275f, 0.23f, 0.43f),
            new Spot(E_TRICEPS, 0.77f, 0.275f, 0.97f, 0.43f),
            new Spot(E_FOREARMS, 0.03f, 0.43f, 0.20f, 0.56f),
            new Spot(E_FOREARMS, 0.80f, 0.43f, 0.97f, 0.56f),
            // Glutes (buttocks) vs hamstrings (back of thigh): separate
            // hotspots for the two sub-filters (v1.8).
            new Spot(E_GLUTES, 0.19f, 0.43f, 0.81f, 0.585f),
            new Spot(E_HAMSTRINGS, 0.19f, 0.585f, 0.47f, 0.725f),
            new Spot(E_HAMSTRINGS, 0.53f, 0.585f, 0.81f, 0.725f),
            new Spot(E_CALVES, 0.17f, 0.71f, 0.47f, 0.885f),
            new Spot(E_CALVES, 0.53f, 0.71f, 0.83f, 0.885f),
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        LinearLayout root = Ui.padded(this);
        root.addView(Ui.title(this, "מפת שרירים"));
        TextView hint = Ui.text(this,
                "לחץ על שריר בגוף או על הכפתור שלו, ותראה את התרגילים שלו.",
                15, Ui.MUTED);
        hint.setPadding(0, 0, 0, Ui.dp(this, 10));
        root.addView(hint);
        contentBox = Ui.column(this);
        contentBox.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT));
        root.addView(contentBox);
        setContentView(Ui.scroll(this, root));
        rebuild();
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Refresh the selected-muscle glow after returning from library.
        if (contentBox != null) rebuild();
    }

    private Entry[] entries() { return front ? FRONT_ENTRIES : BACK_ENTRIES; }
    private Spot[] spots() { return front ? FRONT_SPOTS : BACK_SPOTS; }

    private void rebuild() {
        contentBox.removeAllViews();

        // קדמי/אחורי toggle (Philip's Hebrew concept), neon outline
        // on the active side.
        LinearLayout toggle = Ui.row(this);
        toggle.setGravity(Gravity.CENTER);
        toggle.addView(toggleButton("קדמי", true));
        toggle.addView(toggleButton("אחורי", false));
        contentBox.addView(toggle);

        int screenDp = (int) (getResources().getDisplayMetrics().widthPixels
                / getResources().getDisplayMetrics().density);
        boolean sideButtons = screenDp >= 340;

        if (sideButtons) {
            // Buttons column (104dp) + figure. Root padding is 16dp/side.
            int figW = Math.min(screenDp - 32 - 104 - 8, 240);
            FrameLayout figure = buildFigure(figW);
            LinearLayout row = Ui.row(this);
            row.setGravity(Gravity.CENTER_VERTICAL);
            LinearLayout btnCol = Ui.column(this);
            btnCol.setLayoutParams(new LinearLayout.LayoutParams(
                    Ui.dp(this, 104), LinearLayout.LayoutParams.WRAP_CONTENT));
            for (Entry e : entries()) btnCol.addView(muscleButton(e, true));
            row.addView(btnCol);
            LinearLayout figWrap = Ui.column(this);
            figWrap.setGravity(Gravity.CENTER_HORIZONTAL);
            figWrap.setLayoutParams(Ui.weight(1f));
            figWrap.addView(figure);
            row.addView(figWrap);
            contentBox.addView(row);
        } else {
            int figW = Math.min(screenDp - 64, 220);
            LinearLayout figWrap = Ui.column(this);
            figWrap.setGravity(Gravity.CENTER_HORIZONTAL);
            figWrap.setLayoutParams(new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT));
            figWrap.addView(buildFigure(figW));
            contentBox.addView(figWrap);
            // Buttons below, two per row.
            Entry[] ms = entries();
            for (int i = 0; i < ms.length; i += 2) {
                LinearLayout r = Ui.row(this);
                Button b1 = muscleButton(ms[i], false);
                b1.setLayoutParams(Ui.weight(1f));
                r.addView(b1);
                if (i + 1 < ms.length) {
                    Button b2 = muscleButton(ms[i + 1], false);
                    b2.setLayoutParams(Ui.weight(1f));
                    r.addView(b2);
                } else {
                    View spacer = new View(this);
                    spacer.setLayoutParams(Ui.weight(1f));
                    r.addView(spacer);
                }
                contentBox.addView(r);
            }
        }
    }

    private Button toggleButton(String label, final boolean isFront) {
        Button b = Ui.smallButton(this, label);
        b.setMinWidth(Ui.dp(this, 120));
        b.setMinHeight(Ui.dp(this, 52));
        b.setTextSize(17);
        if (front == isFront) {
            b.setBackground(Ui.roundedBorder(Ui.CARD2, Ui.ACCENT, 12, this));
            b.setTextColor(Ui.ACCENT);
            b.setTypeface(Ui.fontBold(this));
        }
        b.setContentDescription(isFront ? "מבט קדמי" : "מבט אחורי");
        b.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                if (front == isFront) return;
                front = isFront;
                // Keep selection only if visible on the new side.
                boolean visible = false;
                for (Entry e : entries())
                    if (e.label.equals(selectedLabel)) visible = true;
                if (!visible) selectedLabel = null;
                rebuild();
            }
        });
        return b;
    }

    private Button muscleButton(final Entry entry, boolean inColumn) {
        Button b = Ui.smallButton(this, entry.label);
        b.setMinHeight(Ui.dp(this, 56));
        // Long concept labels (יד קדמית (דו-ראשי)) wrap to two lines
        // in the narrow side column.
        b.setTextSize(inColumn ? 15 : 16);
        if (inColumn) {
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.setMargins(0, Ui.dp(this, 5), 0, Ui.dp(this, 5));
            b.setLayoutParams(lp);
        }
        if (entry.label.equals(selectedLabel)) {
            b.setBackground(Ui.roundedBorder(Ui.CARD2, Ui.ACCENT, 12, this));
            b.setTextColor(Ui.ACCENT);
            b.setTypeface(Ui.fontBold(this));
        }
        b.setContentDescription("תרגילי " + entry.label);
        b.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { openEntry(entry, null); }
        });
        return b;
    }

    /** Figure image at exact aspect + transparent hotspot layer over it. */
    private FrameLayout buildFigure(int figWDp) {
        int wPx = Ui.dp(this, figWDp);
        int hPx = Math.round(wPx * FIG_RATIO);
        FrameLayout frame = new FrameLayout(this);
        // Physical coordinates: hotspots are positioned by left margin.
        frame.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        frame.setLayoutParams(new LinearLayout.LayoutParams(wPx, hPx));
        frame.setBackgroundColor(Color.BLACK);

        ImageView iv = new ImageView(this);
        iv.setImageBitmap(Assets.load(this,
                front ? "musclemap/front.jpg" : "musclemap/back.jpg", wPx * 2));
        // Frame matches the asset aspect exactly, so FIT_XY = no distortion.
        iv.setScaleType(ImageView.ScaleType.FIT_XY);
        iv.setContentDescription(front ? "גוף במבט קדמי" : "גוף במבט אחורי");
        frame.addView(iv, new FrameLayout.LayoutParams(wPx, hPx));

        for (final Spot s : spots()) {
            final View spot = new View(this);
            int sw = Math.round((s.x1 - s.x0) * wPx);
            int sh = Math.round((s.y1 - s.y0) * hPx);
            FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(sw, sh);
            lp.leftMargin = Math.round(s.x0 * wPx);
            lp.topMargin = Math.round(s.y0 * hPx);
            spot.setLayoutParams(lp);
            spot.setClickable(true);
            spot.setFocusable(true);
            spot.setContentDescription("תרגילי " + s.entry.label);
            spot.setTooltipText(s.entry.label);
            spot.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) { openEntry(s.entry, spot); }
            });
            frame.addView(spot);
        }
        return frame;
    }

    /**
     * Select the muscle (neon glow on its button), flash the hotspot if
     * tapped on the figure, then open the library filtered to it.
     */
    private void openEntry(final Entry entry, final View spotView) {
        selectedLabel = entry.label;
        if (spotView != null) {
            GradientDrawable flash = new GradientDrawable();
            flash.setColor(Color.argb(70, 43, 255, 98));
            flash.setStroke(Ui.dp(this, 2), Ui.ACCENT);
            flash.setCornerRadius(Ui.dp(this, 14));
            spotView.setBackground(flash);
        } else {
            rebuild(); // show the glow on the tapped button
        }
        final View anchor = spotView;
        contentBox.postDelayed(new Runnable() {
            @Override public void run() {
                if (anchor != null) anchor.setBackground(null);
                Intent i = new Intent(MuscleMapActivity.this, LibraryActivity.class);
                i.putExtra("muscleFilter", entry.muscle);
                if (entry.sub != null) i.putExtra("subFilter", entry.sub);
                i.putExtra("titleLabel", entry.label);
                startActivity(i);
            }
        }, spotView != null ? 300 : 120);
    }
}
