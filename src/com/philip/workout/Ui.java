package com.philip.workout;

import android.app.Activity;
import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.text.InputType;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowInsets;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * Programmatic UI helpers: black + neon-green theme (Philip's icon
 * reference), big touch targets, Hebrew RTL.
 *
 * Layout rules (v1.2, after Philip's screenshots):
 * - Horizontal rows are MATCH_PARENT wide. A wrap-content row makes
 *   weighted children measure at intrinsic width, which in RTL pushed
 *   exercise text under the thumbnail. Weights only work in a row with
 *   a definite width.
 * - targetSdk 35 on Android 15+ draws edge-to-edge behind the status
 *   and navigation bars, so scroll screens pad for system-bar insets
 *   and every scroll content gets generous bottom padding so the last
 *   row scrolls fully clear of the navigation bar.
 * - Spacing scale 4/8/12/16dp, card padding 12dp, touch targets >=48dp.
 */
public class Ui {
    public static final int BG = Color.parseColor("#000000");
    public static final int CARD = Color.parseColor("#141414");
    public static final int CARD2 = Color.parseColor("#1F1F1F");
    public static final int ACCENT = Color.parseColor("#2BFF62");
    public static final int TEXT = Color.parseColor("#FFFFFF");
    public static final int MUTED = Color.parseColor("#B0B0B0");
    public static final int GREEN = Color.parseColor("#2BFF62");

    // ---- Heebo font (v1.8) ----
    // Bundled in assets/fonts (Heebo Regular + Bold, SIL Open Font
    // License 1.1, Hebrew+Latin; OFL.txt alongside). Loaded once via
    // Typeface.createFromAsset; any failure falls back to the system
    // default so text always renders. Missing glyphs (emoji, █, ✓)
    // fall back per-glyph to system fonts automatically.
    private static Typeface fontRegular;
    private static Typeface fontBold;
    private static boolean fontTried;

    private static void loadFonts(Context ctx) {
        if (fontTried) return;
        fontTried = true;
        try {
            fontRegular = Typeface.createFromAsset(ctx.getAssets(),
                    "fonts/Heebo-Regular.ttf");
        } catch (Exception e) { fontRegular = null; }
        try {
            fontBold = Typeface.createFromAsset(ctx.getAssets(),
                    "fonts/Heebo-Bold.ttf");
        } catch (Exception e) { fontBold = null; }
    }

    /** Heebo Regular, or the system default if loading failed. */
    public static Typeface font(Context ctx) {
        loadFonts(ctx);
        return fontRegular != null ? fontRegular : Typeface.DEFAULT;
    }

    /** Heebo Bold, or the system default bold if loading failed. */
    public static Typeface fontBold(Context ctx) {
        loadFonts(ctx);
        if (fontBold != null) return fontBold;
        if (fontRegular != null)
            return Typeface.create(fontRegular, Typeface.BOLD);
        return Typeface.DEFAULT_BOLD;
    }

    public static int dp(Activity a, int v) {
        return (int) (v * a.getResources().getDisplayMetrics().density + 0.5f);
    }

    public static LinearLayout root(Activity a) {
        LinearLayout l = new LinearLayout(a);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setBackgroundColor(BG);
        l.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        l.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT));
        return l;
    }

    /**
     * Pad a top-level view for the status/navigation bars. Only needed
     * (and only applied) on Android 15+, where targetSdk 35 forces
     * edge-to-edge; older versions already inset the window.
     * Consumes the insets so children don't double-pad.
     */
    public static void applySystemBarInsets(final View v) {
        if (Build.VERSION.SDK_INT < 35) return;
        v.setOnApplyWindowInsetsListener(new View.OnApplyWindowInsetsListener() {
            @Override
            public WindowInsets onApplyWindowInsets(View view, WindowInsets insets) {
                view.setPadding(view.getPaddingLeft(),
                        insets.getSystemWindowInsetTop(),
                        view.getPaddingRight(),
                        insets.getSystemWindowInsetBottom());
                return insets.consumeSystemWindowInsets();
            }
        });
        v.post(new Runnable() {
            @Override public void run() { v.requestApplyInsets(); }
        });
    }

    public static ScrollView scroll(Activity a, View content) {
        ScrollView s = new ScrollView(a);
        s.setBackgroundColor(BG);
        s.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        s.setClipToPadding(false);
        s.setFillViewport(true);
        // Last item must scroll fully clear of the navigation bar.
        content.setPadding(content.getPaddingLeft(), content.getPaddingTop(),
                content.getPaddingRight(),
                content.getPaddingBottom() + dp(a, 96));
        s.addView(content, new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        applySystemBarInsets(s);
        return s;
    }

    /**
     * Transparent vertical column for text beside a thumbnail/icon.
     * Do NOT use root() for this: root() paints the black page
     * background, which showed up as a black card-in-card rectangle
     * behind exercise text in v1.2 (Philip's recording).
     */
    public static LinearLayout column(Activity a) {
        LinearLayout l = new LinearLayout(a);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        l.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT));
        return l;
    }

    public static LinearLayout padded(Activity a) {
        LinearLayout l = root(a);
        int p = dp(a, 16);
        l.setPadding(p, p, p, p);
        return l;
    }

    public static TextView title(Activity a, String text) {
        TextView t = text(a, text, 24, TEXT);
        t.setTypeface(fontBold(a));
        t.setPadding(0, 0, 0, dp(a, 12));
        ellipsize(t, 2);
        return t;
    }

    public static TextView text(Activity a, String s, int sp, int color) {
        TextView t = new TextView(a);
        t.setText(s);
        t.setTextSize(sp);
        t.setTextColor(color);
        t.setTypeface(font(a));
        t.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        t.setTextDirection(View.TEXT_DIRECTION_RTL);
        t.setLineSpacing(0, 1.15f);
        return t;
    }

    /** Cap a TextView at maxLines with a clean ellipsis instead of clipping. */
    public static void ellipsize(TextView t, int maxLines) {
        t.setMaxLines(maxLines);
        t.setEllipsize(TextUtils.TruncateAt.END);
    }

    public static GradientDrawable rounded(int color, int radiusDp, Activity a) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(color);
        g.setCornerRadius(dp(a, radiusDp));
        return g;
    }

    public static LinearLayout card(Activity a) {
        LinearLayout l = new LinearLayout(a);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setBackground(rounded(CARD, 14, a));
        int p = dp(a, 12);
        l.setPadding(p, p, p, p);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.setMargins(0, 0, 0, dp(a, 12));
        l.setLayoutParams(lp);
        l.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        return l;
    }

    public static Button button(Activity a, String label, boolean primary) {
        Button b = new Button(a);
        b.setTypeface(font(a));
        b.setText(label);
        b.setTextSize(17);
        b.setAllCaps(false);
        b.setMinHeight(dp(a, 56));
        b.setTextColor(primary ? Color.BLACK : TEXT);
        b.setBackground(rounded(primary ? ACCENT : CARD2, 12, a));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.setMargins(0, dp(a, 6), 0, dp(a, 6));
        b.setLayoutParams(lp);
        return b;
    }

    public static Button smallButton(Activity a, String label) {
        Button b = new Button(a);
        b.setTypeface(font(a));
        b.setText(label);
        b.setTextSize(16);
        b.setAllCaps(false);
        b.setMinHeight(dp(a, 48));
        b.setMinWidth(dp(a, 48));
        b.setPadding(dp(a, 12), 0, dp(a, 12), 0);
        b.setTextColor(TEXT);
        b.setBackground(rounded(CARD2, 10, a));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.setMargins(dp(a, 4), dp(a, 4), dp(a, 4), dp(a, 4));
        b.setLayoutParams(lp);
        return b;
    }

    /**
     * Icon-only action tile (Philip's reference icons). The Hebrew
     * label lives in contentDescription + tooltipText (long-press).
     * Callers size the icon (~76dp main grid, ~64dp in-card actions);
     * tile padding is small so the tile hugs the icon.
     */
    public static LinearLayout iconTile(Activity a, String icon, String labelHe,
                                        int iconSizeDp) {
        LinearLayout tile = new LinearLayout(a);
        tile.setOrientation(LinearLayout.VERTICAL);
        tile.setGravity(Gravity.CENTER);
        tile.setBackground(rounded(CARD, 16, a));
        int p = dp(a, 6);
        tile.setPadding(p, p, p, p);
        tile.setClickable(true);
        tile.setFocusable(true);
        tile.setContentDescription(labelHe);
        tile.setTooltipText(labelHe);
        ImageView iv = Assets.iconView(a, icon, iconSizeDp);
        iv.setContentDescription(labelHe);
        tile.addView(iv);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.setMargins(dp(a, 4), dp(a, 4), dp(a, 4), dp(a, 4));
        tile.setLayoutParams(lp);
        return tile;
    }

    /** Small icon-only button for in-card actions (52dp tile, >=48dp target). */
    public static LinearLayout iconButton(Activity a, String icon, String labelHe) {
        LinearLayout b = iconTile(a, icon, labelHe, 40);
        b.setBackground(rounded(CARD2, 12, a));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.setMargins(dp(a, 4), dp(a, 4), dp(a, 4), dp(a, 4));
        b.setLayoutParams(lp);
        return b;
    }

    public static EditText input(Activity a, String hint, boolean decimal) {
        EditText e = new EditText(a);
        e.setTypeface(font(a));
        e.setHint(hint);
        e.setHintTextColor(MUTED);
        e.setTextColor(TEXT);
        e.setTextSize(18);
        e.setGravity(Gravity.CENTER);
        e.setMinHeight(dp(a, 56));
        e.setPadding(dp(a, 8), dp(a, 8), dp(a, 8), dp(a, 8));
        e.setBackground(rounded(CARD2, 10, a));
        e.setInputType(InputType.TYPE_CLASS_NUMBER
                | (decimal ? InputType.TYPE_NUMBER_FLAG_DECIMAL : 0));
        return e;
    }

    public static EditText textInput(Activity a, String hint) {
        EditText e = new EditText(a);
        e.setTypeface(font(a));
        e.setHint(hint);
        e.setHintTextColor(MUTED);
        e.setTextColor(TEXT);
        e.setTextSize(17);
        e.setMinHeight(dp(a, 52));
        e.setPadding(dp(a, 12), dp(a, 8), dp(a, 12), dp(a, 8));
        e.setBackground(rounded(CARD2, 10, a));
        e.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.setMargins(0, dp(a, 4), 0, dp(a, 4));
        e.setLayoutParams(lp);
        return e;
    }

    /**
     * Horizontal row, always MATCH_PARENT wide so weighted children get
     * the remaining space instead of their intrinsic width (the v1.1
     * text-under-thumbnail bug).
     */
    public static LinearLayout row(Activity a) {
        LinearLayout l = new LinearLayout(a);
        l.setOrientation(LinearLayout.HORIZONTAL);
        l.setGravity(Gravity.CENTER_VERTICAL);
        l.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        l.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT));
        return l;
    }

    public static LinearLayout.LayoutParams weight(float w) {
        return new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, w);
    }

    /**
     * Wrap a numeric run in a bidi isolate (LRI…PDI) so it keeps its
     * logical left-to-right order inside Hebrew text. Without this,
     * "3×6–8" rendered backwards as "8-6×3" (v1.2 recording).
     */
    public static String ltr(String s) {
        return "\u2066" + s + "\u2069";
    }

    /** "3 סטים × 6–8 חזרות" — unambiguous in RTL, everywhere. */
    public static String setsReps(int sets, int repMin, int repMax) {
        String reps = repMin == repMax
                ? String.valueOf(repMin)
                : repMin + "–" + repMax;
        return ltr(String.valueOf(sets)) + " סטים × " + ltr(reps) + " חזרות";
    }

    /** One logged set, e.g. "60×8", bidi-isolated. */
    public static String weightReps(double weight, int reps) {
        return ltr(fmtWeight(weight) + "×" + reps);
    }

    /** Card background with a neon-green border (next-workout highlight). */
    public static GradientDrawable roundedBorder(int color, int strokeColor,
                                                 int radiusDp, Activity a) {
        GradientDrawable g = rounded(color, radiusDp, a);
        g.setStroke(dp(a, 2), strokeColor);
        return g;
    }

    /** Small pill label, e.g. "הבא בתור". */
    public static TextView chipLabel(Activity a, String text) {
        TextView t = text(a, text, 13, Color.BLACK);
        t.setTypeface(fontBold(a));
        t.setBackground(rounded(ACCENT, 10, a));
        t.setPadding(dp(a, 10), dp(a, 3), dp(a, 10), dp(a, 3));
        t.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT));
        return t;
    }

    public static String fmtWeight(double w) {
        if (w == Math.floor(w)) return String.valueOf((long) w);
        return String.valueOf(w);
    }

    public static String fmtDate(long ms) {
        return new SimpleDateFormat("dd/MM/yyyy", Locale.US).format(new Date(ms));
    }

    public static String fmtDateTime(long ms) {
        return new SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.US).format(new Date(ms));
    }

    public static double parseDouble(String s, double fallback) {
        try {
            return Double.parseDouble(s.trim().replace(',', '.'));
        } catch (Exception e) {
            return fallback;
        }
    }

    public static int parseInt(String s, int fallback) {
        try {
            return Integer.parseInt(s.trim());
        } catch (Exception e) {
            return fallback;
        }
    }
}
