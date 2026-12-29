package com.philip.workout;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.Outline;
import android.graphics.drawable.AnimatedImageDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.ImageDecoder;
import android.os.Build;
import android.view.View;
import android.view.ViewOutlineProvider;
import android.widget.ImageView;
import android.widget.LinearLayout;

import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;

/**
 * Bundled images (fully offline):
 * - assets/exercises/<slug>.jpg — wger demo images for built-in exercises
 *   (see image-credits.json; CC-BY-SA/CC-BY/CC0 per image).
 * - assets/anim/<slug>.webp — animated WebP loops converted from wger
 *   exercise videos (per-item Creative Commons licenses; see credits).
 * - assets/icons/<name>.png — icon tiles cropped from Philip's reference sheet.
 * Custom exercises and built-ins without a correct wger image get a
 * muscle-group placeholder icon, never a wrong-movement image.
 */
public class Assets {

    private static final Map<String, Bitmap> iconCache = new HashMap<String, Bitmap>();

    public static String slug(String nameEn) {
        if (nameEn == null) return "";
        String s = nameEn.toLowerCase().replaceAll("[^a-z0-9]+", "-");
        while (s.startsWith("-")) s = s.substring(1);
        while (s.endsWith("-")) s = s.substring(0, s.length() - 1);
        return s;
    }

    /** Asset path of the demo image, or null if none bundled. */
    public static String exerciseImagePath(Context ctx, String nameEn, boolean custom) {
        if (custom || nameEn == null || nameEn.length() == 0) return null;
        String path = "exercises/" + slug(nameEn) + ".jpg";
        try {
            InputStream in = ctx.getAssets().open(path);
            in.close();
            return path;
        } catch (Exception e) {
            return null;
        }
    }

    private static java.util.Set<String> animFiles = null;

    /** Asset path of the animated demo loop, or null if none bundled. */
    public static String exerciseAnimPath(Context ctx, String nameEn, boolean custom) {
        if (custom || nameEn == null || nameEn.length() == 0) return null;
        if (animFiles == null) {
            animFiles = new java.util.HashSet<String>();
            try {
                String[] list = ctx.getAssets().list("anim");
                if (list != null) for (String f : list) animFiles.add(f);
            } catch (Exception e) { /* no anim dir: static images only */ }
        }
        String fn = slug(nameEn) + ".webp";
        return animFiles.contains(fn) ? "anim/" + fn : null;
    }

    /**
     * Decode an animated WebP loop (API 28+). Returns null on older APIs
     * or any failure; callers fall back to the static demo image.
     */
    public static Drawable loadAnimated(Context ctx, String assetPath) {
        if (Build.VERSION.SDK_INT < 28 || assetPath == null) return null;
        try {
            ImageDecoder.Source src =
                    ImageDecoder.createSource(ctx.getAssets(), assetPath);
            Drawable d = ImageDecoder.decodeDrawable(src);
            if (d instanceof AnimatedImageDrawable) {
                AnimatedImageDrawable anim = (AnimatedImageDrawable) d;
                anim.setRepeatCount(AnimatedImageDrawable.REPEAT_INFINITE);
                return anim;
            }
        } catch (Exception e) { /* fall through to static */ }
        return null;
    }

    /** Set an animated drawable on a view; run only while attached. */
    public static void attachAnimated(final ImageView iv, Drawable d) {
        iv.setImageDrawable(d);
        if (!(d instanceof AnimatedImageDrawable)) return;
        final AnimatedImageDrawable anim = (AnimatedImageDrawable) d;
        iv.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener() {
            @Override public void onViewAttachedToWindow(View v) { anim.start(); }
            @Override public void onViewDetachedFromWindow(View v) { anim.stop(); }
        });
        if (iv.isAttachedToWindow()) anim.start();
    }

    public static String placeholderIcon(String muscle) {
        if (muscle == null) return "dumbbell";
        if (muscle.equals("חזה") || muscle.equals("גב") || muscle.equals("כתפיים"))
            return "torso";
        if (muscle.equals("יד קדמית") || muscle.equals("יד אחורית")
                || muscle.equals("אמות ידיים"))
            return "dumbbell";
        if (muscle.equals("ארבע ראשי") || muscle.equals("ירך אחורית וישבן")
                || muscle.equals("שוקיים"))
            return "shoe";
        if (muscle.equals("בטן")) return "flame";
        return "dumbbell";
    }

    public static Bitmap load(Context ctx, String assetPath, int targetWidthPx) {
        try {
            BitmapFactory.Options bounds = new BitmapFactory.Options();
            bounds.inJustDecodeBounds = true;
            InputStream in = ctx.getAssets().open(assetPath);
            BitmapFactory.decodeStream(in, null, bounds);
            in.close();
            int sample = 1;
            while (bounds.outWidth / (sample * 2) >= targetWidthPx) sample *= 2;
            BitmapFactory.Options opts = new BitmapFactory.Options();
            opts.inSampleSize = sample;
            in = ctx.getAssets().open(assetPath);
            Bitmap bmp = BitmapFactory.decodeStream(in, null, opts);
            in.close();
            return bmp;
        } catch (Exception e) {
            return null;
        }
    }

    public static Bitmap icon(Context ctx, String name) {
        Bitmap bmp = iconCache.get(name);
        if (bmp == null) {
            bmp = load(ctx, "icons/" + name + ".png", 288);
            if (bmp != null) iconCache.put(name, bmp);
        }
        return bmp;
    }

    /** Clip an ImageView to rounded corners so square bitmaps don't bleed. */
    public static void roundedClip(final ImageView iv, final int radiusPx) {
        iv.setClipToOutline(true);
        iv.setOutlineProvider(new ViewOutlineProvider() {
            @Override
            public void getOutline(View view, Outline outline) {
                outline.setRoundRect(0, 0, view.getWidth(), view.getHeight(),
                        radiusPx);
            }
        });
    }

    public static ImageView iconView(Activity a, String name, int sizeDp) {
        ImageView iv = new ImageView(a);
        iv.setImageBitmap(icon(a, name));
        iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
        int s = Ui.dp(a, sizeDp);
        iv.setLayoutParams(new LinearLayout.LayoutParams(s, s));
        roundedClip(iv, Ui.dp(a, Math.max(8, sizeDp / 5)));
        return iv;
    }

    /**
     * Exercise thumbnail (demo image or placeholder icon), square, tap to
     * enlarge when a real demo image exists.
     */
    public static ImageView exerciseThumb(Activity a, String nameHe,
                                          String nameEn, String muscle,
                                          boolean custom, int sizeDp) {
        return exerciseThumb(a, nameHe, nameEn, muscle, custom, sizeDp, false);
    }

    /**
     * @param animate play the animated loop in-place. Only for small
     *                numbers of views (workout session); long lists stay
     *                static and animate in the tap-to-enlarge dialog.
     */
    public static ImageView exerciseThumb(final Activity a, final String nameHe,
                                          String nameEn, String muscle,
                                          boolean custom, int sizeDp,
                                          boolean animate) {
        final String path = exerciseImagePath(a, nameEn, custom);
        final String animPath = exerciseAnimPath(a, nameEn, custom);
        ImageView iv = new ImageView(a);
        int s = Ui.dp(a, sizeDp);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(s, s);
        // Gap between thumbnail and the text beside it. In RTL the thumb
        // is first (right), so the gap is its END margin; a physical
        // right margin (v1.1) padded the card edge and left text
        // touching/overlapping the image.
        lp.setMarginEnd(Ui.dp(a, 12));
        iv.setLayoutParams(lp);
        iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
        iv.setBackground(Ui.rounded(Color.WHITE, 12, a));
        roundedClip(iv, Ui.dp(a, 12));
        if (path != null || animPath != null) {
            Drawable anim = animate ? loadAnimated(a, animPath) : null;
            if (anim != null) {
                iv.setBackground(Ui.rounded(Color.BLACK, 12, a));
                attachAnimated(iv, anim);
            } else if (path != null) {
                iv.setImageBitmap(load(a, path, s * 2));
            } else {
                // Animation exists but no static image (e.g. kickback):
                // first frame via static decode of the WebP.
                iv.setImageBitmap(load(a, animPath, s * 2));
            }
            iv.setContentDescription("הדגמת ביצוע: " + nameHe);
            iv.setTooltipText("הדגמת ביצוע: " + nameHe);
            iv.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    showLarge(a, nameHe, path, animPath);
                }
            });
        } else {
            iv.setImageBitmap(icon(a, placeholderIcon(muscle)));
            iv.setContentDescription(nameHe);
        }
        return iv;
    }

    /** Large demo image for the exercise detail screen; tap to enlarge. */
    public static ImageView exerciseLarge(final Activity a, final String nameHe,
                                          String nameEn, String muscle,
                                          boolean custom) {
        final String path = exerciseImagePath(a, nameEn, custom);
        final String animPath = exerciseAnimPath(a, nameEn, custom);
        ImageView iv = new ImageView(a);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, Ui.dp(a, 240));
        lp.setMargins(0, Ui.dp(a, 8), 0, Ui.dp(a, 8));
        iv.setLayoutParams(lp);
        roundedClip(iv, Ui.dp(a, 12));
        Drawable anim = loadAnimated(a, animPath);
        if (anim != null || path != null) {
            // Whole movement visible inside the frame, no side cropping.
            iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
            if (anim != null) {
                iv.setBackground(Ui.rounded(Color.BLACK, 12, a));
                attachAnimated(iv, anim);
            } else {
                iv.setBackground(Ui.rounded(Color.WHITE, 12, a));
                iv.setImageBitmap(load(a, path, Ui.dp(a, 480)));
            }
            iv.setContentDescription("הדגמת ביצוע: " + nameHe + ". לחץ להגדלה");
            iv.setTooltipText("לחץ להגדלה");
            iv.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    showLarge(a, nameHe, path, animPath);
                }
            });
        } else {
            iv.setBackground(Ui.rounded(Ui.CARD2, 12, a));
            iv.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
            iv.setImageBitmap(icon(a, placeholderIcon(muscle)));
            iv.setContentDescription(nameHe);
        }
        return iv;
    }

    public static void showLarge(Activity a, String nameHe, String assetPath,
                                 String animPath) {
        ImageView iv = new ImageView(a);
        Drawable anim = loadAnimated(a, animPath);
        if (anim != null) {
            iv.setBackgroundColor(Color.BLACK);
            attachAnimated(iv, anim);
        } else if (assetPath != null) {
            iv.setImageBitmap(load(a, assetPath, Ui.dp(a, 720)));
        } else if (animPath != null) {
            iv.setImageBitmap(load(a, animPath, Ui.dp(a, 720)));
        }
        iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
        iv.setAdjustViewBounds(true);
        iv.setContentDescription("הדגמת ביצוע: " + nameHe);
        new AlertDialog.Builder(a)
                .setTitle(nameHe)
                .setView(iv)
                .setPositiveButton("סגור", null)
                .show();
    }
}
