package com.philip.workout;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.Outline;
import android.graphics.Rect;
import android.graphics.drawable.AnimatedImageDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.ImageDecoder;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.view.ViewOutlineProvider;
import android.view.ViewTreeObserver;
import android.widget.ImageView;
import android.widget.LinearLayout;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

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
        return loadAnimated(ctx, assetPath, 0);
    }

    /**
     * As above, but decode frames scaled so the smaller dimension is
     * about targetPx (thumbnail display size) instead of the native
     * 288px — much cheaper decode/memory when many rows animate.
     */
    public static Drawable loadAnimated(Context ctx, String assetPath,
                                        final int targetPx) {
        if (Build.VERSION.SDK_INT < 28 || assetPath == null) return null;
        try {
            ImageDecoder.Source src =
                    ImageDecoder.createSource(ctx.getAssets(), assetPath);
            Drawable d;
            if (targetPx > 0) {
                d = ImageDecoder.decodeDrawable(src,
                        new ImageDecoder.OnHeaderDecodedListener() {
                            @Override
                            public void onHeaderDecoded(ImageDecoder decoder,
                                    ImageDecoder.ImageInfo info,
                                    ImageDecoder.Source source) {
                                int w = info.getSize().getWidth();
                                int h = info.getSize().getHeight();
                                if (w <= 0 || h <= 0) return;
                                float scale = Math.max(
                                        (float) targetPx / w,
                                        (float) targetPx / h);
                                if (scale < 1f) {
                                    decoder.setTargetSize(
                                            Math.max(1, Math.round(w * scale)),
                                            Math.max(1, Math.round(h * scale)));
                                }
                            }
                        });
            } else {
                d = ImageDecoder.decodeDrawable(src);
            }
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

    // ---- Animated list thumbnails (v1.9) ----
    // Lists are ScrollView+LinearLayout (no recycling), so every row
    // exists at once; animating all of them would decode dozens of
    // WebP loops concurrently. Instead each thumbnail registers here
    // and only thumbnails actually on screen animate: the drawable is
    // decoded lazily on first visibility (at display size), stopped
    // the moment it scrolls off, and released when too many are cached.
    // Starts are debounced until scrolling settles so a fling stays
    // smooth; stops are immediate. At most MAX_RUNNING loops run at
    // once (a screenful of rows is ~6-9).
    private static final int MAX_RUNNING = 10;
    private static final int MAX_CACHED = 16;

    private static class ThumbState {
        String animPath;
        Bitmap staticBmp;
        int targetPx;
        AnimatedImageDrawable anim;
        boolean running;
        boolean failed;
    }

    private static final Map<ImageView, ThumbState> thumbStates =
            Collections.synchronizedMap(
                    new WeakHashMap<ImageView, ThumbState>());
    private static final java.util.Set<View> scrollRoots =
            Collections.newSetFromMap(new WeakHashMap<View, Boolean>());
    private static final Handler mainHandler =
            new Handler(Looper.getMainLooper());
    private static Runnable pendingCheck = null;

    private static void registerAnimatedThumb(final ImageView iv,
                                              String animPath,
                                              Bitmap staticBmp,
                                              int targetPx) {
        if (Build.VERSION.SDK_INT < 28 || animPath == null) return;
        final ThumbState st = new ThumbState();
        st.animPath = animPath;
        st.staticBmp = staticBmp;
        st.targetPx = targetPx;
        thumbStates.put(iv, st);
        iv.addOnAttachStateChangeListener(
                new View.OnAttachStateChangeListener() {
                    @Override
                    public void onViewAttachedToWindow(View v) {
                        ensureScrollListener(iv);
                        scheduleThumbCheck(0);
                    }
                    @Override
                    public void onViewDetachedFromWindow(View v) {
                        stopThumb(st);
                    }
                });
        // Layout changes (first layout, filter rebuild, rotation) can
        // move rows on/off screen without a scroll event.
        iv.getViewTreeObserver().addOnGlobalLayoutListener(
                new ViewTreeObserver.OnGlobalLayoutListener() {
                    @Override public void onGlobalLayout() {
                        scheduleThumbCheck(0);
                    }
                });
        if (iv.isAttachedToWindow()) {
            ensureScrollListener(iv);
            scheduleThumbCheck(0);
        }
    }

    private static void ensureScrollListener(ImageView iv) {
        final View root = iv.getRootView();
        if (root == null || !scrollRoots.add(root)) return;
        ViewTreeObserver obs = root.getViewTreeObserver();
        obs.addOnScrollChangedListener(
                new ViewTreeObserver.OnScrollChangedListener() {
                    @Override public void onScrollChanged() {
                        stopOffscreenThumbs();
                        scheduleThumbCheck(120);
                    }
                });
        // Dialogs / another activity take window focus: pause list
        // loops behind them, resume when focus returns.
        obs.addOnWindowFocusChangeListener(
                new ViewTreeObserver.OnWindowFocusChangeListener() {
                    @Override public void onWindowFocusChanged(boolean has) {
                        if (has) scheduleThumbCheck(0);
                        else stopOffscreenThumbs();
                    }
                });
    }

    private static void scheduleThumbCheck(long delayMs) {
        if (pendingCheck != null) mainHandler.removeCallbacks(pendingCheck);
        pendingCheck = new Runnable() {
            @Override public void run() {
                pendingCheck = null;
                checkThumbs();
            }
        };
        mainHandler.postDelayed(pendingCheck, delayMs);
    }

    private static boolean thumbVisible(ImageView iv, Rect r) {
        return iv.isAttachedToWindow() && iv.isShown()
                && iv.hasWindowFocus()
                && iv.getGlobalVisibleRect(r)
                && r.height() >= Math.max(1, iv.getHeight() / 2)
                && r.width() >= Math.max(1, iv.getWidth() / 2);
    }

    private static void stopThumb(ThumbState st) {
        if (st.anim != null && st.running) st.anim.stop();
        st.running = false;
    }

    private static void stopOffscreenThumbs() {
        Rect r = new Rect();
        synchronized (thumbStates) {
            for (Map.Entry<ImageView, ThumbState> e
                    : thumbStates.entrySet()) {
                if (e.getValue().running
                        && !thumbVisible(e.getKey(), r)) {
                    stopThumb(e.getValue());
                }
            }
        }
    }

    private static void checkThumbs() {
        Rect r = new Rect();
        List<Object[]> visible = new ArrayList<Object[]>();
        synchronized (thumbStates) {
            for (Map.Entry<ImageView, ThumbState> e
                    : thumbStates.entrySet()) {
                ImageView iv = e.getKey();
                ThumbState st = e.getValue();
                if (thumbVisible(iv, r)) {
                    visible.add(new Object[]{iv, st, r.top});
                } else {
                    stopThumb(st);
                }
            }
        }
        // Topmost rows first when more are visible than the cap.
        Collections.sort(visible, new Comparator<Object[]>() {
            @Override public int compare(Object[] a, Object[] b) {
                return ((Integer) a[2]).compareTo((Integer) b[2]);
            }
        });
        int running = 0;
        for (Object[] item : visible) {
            ImageView iv = (ImageView) item[0];
            ThumbState st = (ThumbState) item[1];
            if (running >= MAX_RUNNING) {
                stopThumb(st);
                continue;
            }
            if (st.anim == null && !st.failed) {
                Drawable d = loadAnimated(iv.getContext(), st.animPath,
                        st.targetPx);
                if (d instanceof AnimatedImageDrawable) {
                    st.anim = (AnimatedImageDrawable) d;
                } else {
                    st.failed = true;
                }
            }
            if (st.anim != null) {
                if (iv.getDrawable() != st.anim) {
                    iv.setBackground(Ui.rounded(Color.BLACK, 12,
                            (Activity) iv.getContext()));
                    iv.setImageDrawable(st.anim);
                }
                if (!st.running) {
                    st.anim.start();
                    st.running = true;
                }
                running++;
            }
        }
        evictCachedThumbs();
    }

    /** Release decoded loops beyond the cache cap (static frame back). */
    private static void evictCachedThumbs() {
        synchronized (thumbStates) {
            int cached = 0;
            for (ThumbState st : thumbStates.values()) {
                if (st.anim != null) cached++;
            }
            if (cached <= MAX_CACHED) return;
            for (Map.Entry<ImageView, ThumbState> e
                    : thumbStates.entrySet()) {
                if (cached <= MAX_CACHED) break;
                ThumbState st = e.getValue();
                if (st.anim != null && !st.running) {
                    ImageView iv = e.getKey();
                    if (iv.getDrawable() == st.anim
                            && st.staticBmp != null) {
                        iv.setBackground(Ui.rounded(Color.WHITE, 12,
                                (Activity) iv.getContext()));
                        iv.setImageBitmap(st.staticBmp);
                    }
                    st.anim = null;
                    cached--;
                }
            }
        }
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
     * @param animate kept for call-site compatibility; since v1.9 every
     *                thumbnail with a bundled loop animates in place,
     *                but only while actually on screen (see the thumb
     *                manager above), so long lists stay smooth.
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
            // Static frame first (instant, no decode jank while
            // scrolling); the loop takes over once the row is on
            // screen and scrolling settles. Animation without a
            // static image (e.g. kickback): first frame via static
            // decode of the WebP.
            Bitmap staticBmp = load(a, path != null ? path : animPath,
                    s * 2);
            iv.setImageBitmap(staticBmp);
            if (animPath != null) {
                registerAnimatedThumb(iv, animPath, staticBmp, s);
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
