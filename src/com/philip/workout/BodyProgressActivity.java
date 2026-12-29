package com.philip.workout;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.DialogInterface;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.Matrix;
import android.graphics.Typeface;
import android.media.ExifInterface;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * תמונות התקדמות + מדידות גוף (v1.6).
 *
 * Honest boundary, also stated in-app: the offline app cannot reliably
 * judge muscle growth from a photo alone (lighting/pose/pump confound
 * everything). Photos are for Philip's own eyes in the compare view;
 * the coach's emphasis call comes from measurement changes + logged
 * weekly volume (Coach.emphasisInsights). He can send a photo to Ziggy
 * in chat for a visual opinion.
 *
 * Privacy: photos are compressed copies in app-internal storage only,
 * never uploaded, no network, no new permissions (camera/gallery via
 * intents; PhotoFileProvider serves only the capture temp file).
 * Photos are NOT part of the JSON backup; measurements are.
 */
public class BodyProgressActivity extends Activity {

    private static final int REQ_CAMERA = 201;
    private static final int REQ_GALLERY = 202;
    private static final String[] POSES = {"חזית", "צד", "גב"};
    private static final int MAX_PHOTO_DIM = 1280;

    private Db db;
    private String selectedPose = POSES[0];
    private final Map<String, Button> poseButtons = new HashMap<String, Button>();
    private final List<Long> selectedPhotoIds = new ArrayList<Long>();
    private final Map<Long, LinearLayout> photoCells = new HashMap<Long, LinearLayout>();
    private LinearLayout emphasisContainer;
    private LinearLayout compareContainer;
    private LinearLayout measureChartContainer;
    private LinearLayout measureHistoryContainer;
    private String selectedMeasure = "arm";
    private final Map<String, Button> measureButtons = new HashMap<String, Button>();
    private EditText inWeight, inArm, inChest, inWaist, inThigh;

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

    private TextView cardTitle(String s) {
        TextView t = Ui.text(this, s, 18, Ui.TEXT);
        t.setTypeface(Ui.fontBold(this));
        t.setPadding(0, 0, 0, Ui.dp(this, 6));
        Ui.ellipsize(t, 2);
        return t;
    }

    private void buildUi() {
        photoCells.clear();
        poseButtons.clear();
        measureButtons.clear();
        LinearLayout root = Ui.padded(this);

        LinearLayout header = Ui.row(this);
        header.addView(Assets.iconView(this, "trophy", 48));
        TextView title = Ui.title(this, "תמונות התקדמות");
        title.setLayoutParams(Ui.weight(1f));
        title.setPadding(Ui.dp(this, 8), 0, 0, 0);
        header.addView(title);
        root.addView(header);
        root.addView(Ui.text(this,
                "תמונות ומדידות גוף, כדי לראות אם גדלת ועל איזה שריר לתת דגש.",
                14, Ui.MUTED));

        root.addView(guidanceCard());

        // Coach emphasis (refreshable without rebuilding the screen).
        LinearLayout emphasisCard = Ui.card(this);
        emphasisCard.setBackground(Ui.roundedBorder(Ui.CARD, Ui.ACCENT, 14, this));
        emphasisCard.addView(cardTitle("על איזה שריר לתת דגש?"));
        emphasisContainer = Ui.column(this);
        emphasisContainer.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        emphasisCard.addView(emphasisContainer);
        root.addView(emphasisCard);
        refreshEmphasis();

        root.addView(addPhotoCard());
        root.addView(galleryCard());

        LinearLayout compareCard = Ui.card(this);
        compareCard.addView(cardTitle("השוואת תמונות"));
        compareContainer = Ui.column(this);
        compareContainer.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        compareCard.addView(compareContainer);
        root.addView(compareCard);
        refreshCompare();

        root.addView(measurementsCard());
        root.addView(privacyCard());

        setContentView(Ui.scroll(this, root));
    }

    private LinearLayout guidanceCard() {
        LinearLayout card = Ui.card(this);
        card.addView(cardTitle("איך זה עובד, בכנות"));
        card.addView(Ui.text(this,
                "האפליקציה לא יכולה לדעת מתמונה אם גדלת — תאורה, זווית ופאמפ אחרי "
                        + "אימון משנים הכול. התמונות כאן הן בשביל העיניים שלך בהשוואה, "
                        + "והמאמן מחליט על דגש לפי המדידות והנפח שרשמת. רוצה חוות דעת "
                        + "ויזואלית על תמונה? שלח אותה לזיגי בצ׳אט.",
                15, Ui.TEXT));
        TextView how = Ui.text(this,
                "איך לצלם נכון: אותה תאורה, אותה זווית, אותו מרחק מהמצלמה, בבוקר "
                        + "לפני אימון, כל " + Ui.ltr("2–4") + " שבועות. שלוש זוויות: "
                        + "חזית, צד וגב. ככה ההשוואה באמת אומרת משהו.",
                15, Ui.MUTED);
        how.setPadding(0, Ui.dp(this, 6), 0, 0);
        card.addView(how);
        return card;
    }

    private void refreshEmphasis() {
        if (emphasisContainer == null) return;
        emphasisContainer.removeAllViews();
        for (Coach.Insight in : Coach.emphasisInsights(db)) {
            TextView t = Ui.text(this, in.title, 16, Ui.ACCENT);
            t.setTypeface(Ui.fontBold(this));
            t.setPadding(0, Ui.dp(this, 6), 0, 0);
            Ui.ellipsize(t, 2);
            emphasisContainer.addView(t);
            emphasisContainer.addView(Ui.text(this, in.body, 15, Ui.TEXT));
        }
    }

    // ================= add photo =================
    private LinearLayout addPhotoCard() {
        LinearLayout card = Ui.card(this);
        card.addView(cardTitle("הוסף תמונת התקדמות"));
        card.addView(Ui.text(this, "איזו זווית?", 15, Ui.MUTED));
        LinearLayout poseRow = Ui.row(this);
        for (final String pose : POSES) {
            Button b = Ui.smallButton(this, pose);
            b.setMinHeight(Ui.dp(this, 56));
            b.setTextSize(17);
            b.setLayoutParams(Ui.weight(1f));
            b.setContentDescription("זווית צילום: " + pose);
            b.setTooltipText("זווית צילום: " + pose);
            b.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    selectedPose = pose;
                    refreshPoseButtons();
                }
            });
            poseButtons.put(pose, b);
            poseRow.addView(b);
        }
        card.addView(poseRow);
        refreshPoseButtons();

        LinearLayout btnRow = Ui.row(this);
        Button camera = Ui.button(this, "📷 צלם עכשיו", true);
        camera.setLayoutParams(Ui.weight(1f));
        camera.setContentDescription("צלם תמונת התקדמות");
        camera.setTooltipText("צלם תמונת התקדמות");
        camera.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { launchCamera(); }
        });
        Button gallery = Ui.button(this, "בחר מהגלריה", false);
        gallery.setLayoutParams(Ui.weight(1f));
        gallery.setContentDescription("בחר תמונת התקדמות מהגלריה");
        gallery.setTooltipText("בחר תמונת התקדמות מהגלריה");
        gallery.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { launchGallery(); }
        });
        btnRow.addView(camera);
        btnRow.addView(gallery);
        card.addView(btnRow);
        card.addView(Ui.text(this,
                "התמונה נשמרת רק על הטלפון הזה, בתוך האפליקציה. היא לא נשלחת לשום מקום.",
                13, Ui.MUTED));
        return card;
    }

    private void refreshPoseButtons() {
        for (Map.Entry<String, Button> e : poseButtons.entrySet()) {
            boolean sel = e.getKey().equals(selectedPose);
            e.getValue().setBackground(Ui.rounded(sel ? Ui.ACCENT : Ui.CARD2, 10, this));
            e.getValue().setTextColor(sel ? Color.BLACK : Ui.TEXT);
            e.getValue().setTypeface(sel ? Ui.fontBold(this) : Ui.font(this));
        }
    }

    private void launchCamera() {
        try {
            File tmp = new File(PhotoFileProvider.photosDir(this),
                    PhotoFileProvider.CAPTURE_FILE);
            if (tmp.exists()) tmp.delete();
            Uri uri = PhotoFileProvider.captureUri();
            Intent i = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
            i.putExtra(MediaStore.EXTRA_OUTPUT, uri);
            i.addFlags(Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                    | Intent.FLAG_GRANT_READ_URI_PERMISSION);
            // Some camera apps only honor the grant via ClipData.
            i.setClipData(ClipData.newRawUri("progress photo", uri));
            startActivityForResult(i, REQ_CAMERA);
        } catch (Exception e) {
            Toast.makeText(this, "לא נמצאה אפליקציית מצלמה. נסה לבחור מהגלריה.",
                    Toast.LENGTH_LONG).show();
        }
    }

    private void launchGallery() {
        try {
            Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
            i.addCategory(Intent.CATEGORY_OPENABLE);
            i.setType("image/*");
            startActivityForResult(i, REQ_GALLERY);
        } catch (Exception e) {
            Toast.makeText(this, "לא נמצא בוחר תמונות במכשיר.", Toast.LENGTH_LONG).show();
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (resultCode != RESULT_OK) return;
        try {
            if (requestCode == REQ_CAMERA) {
                File tmp = new File(PhotoFileProvider.photosDir(this),
                        PhotoFileProvider.CAPTURE_FILE);
                if (!tmp.exists() || tmp.length() == 0) {
                    // Camera returned only a thumbnail (some OEM cameras).
                    Bitmap thumb = data != null && data.getExtras() != null
                            ? (Bitmap) data.getExtras().get("data") : null;
                    if (thumb == null) {
                        Toast.makeText(this, "הצילום לא נשמר. נסה שוב או בחר מהגלריה.",
                                Toast.LENGTH_LONG).show();
                        return;
                    }
                    saveBitmapAsPhoto(thumb);
                    return;
                }
                processImageFile(tmp);
                tmp.delete();
            } else if (requestCode == REQ_GALLERY && data != null && data.getData() != null) {
                File tmp = new File(getCacheDir(), "gallery_tmp.jpg");
                InputStream in = getContentResolver().openInputStream(data.getData());
                OutputStream out = new FileOutputStream(tmp);
                byte[] buf = new byte[8192];
                int n;
                while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
                in.close();
                out.close();
                processImageFile(tmp);
                tmp.delete();
            }
        } catch (Exception e) {
            Toast.makeText(this, "שמירת התמונה נכשלה: " + e.getMessage(),
                    Toast.LENGTH_LONG).show();
        }
    }

    /** Decode (sampled), apply EXIF rotation, downscale, compress, store. */
    private void processImageFile(File src) throws Exception {
        BitmapFactory.Options bounds = new BitmapFactory.Options();
        bounds.inJustDecodeBounds = true;
        BitmapFactory.decodeFile(src.getAbsolutePath(), bounds);
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
            throw new IllegalArgumentException("קובץ תמונה לא תקין");
        }
        int sample = 1;
        while (Math.max(bounds.outWidth, bounds.outHeight) / (sample * 2)
                >= MAX_PHOTO_DIM) {
            sample *= 2;
        }
        BitmapFactory.Options opts = new BitmapFactory.Options();
        opts.inSampleSize = sample;
        Bitmap bmp = BitmapFactory.decodeFile(src.getAbsolutePath(), opts);
        if (bmp == null) throw new IllegalArgumentException("קובץ תמונה לא תקין");
        bmp = applyExifRotation(src, bmp);
        saveBitmapAsPhoto(bmp);
    }

    private Bitmap applyExifRotation(File src, Bitmap bmp) {
        try {
            ExifInterface exif = new ExifInterface(src.getAbsolutePath());
            int orientation = exif.getAttributeInt(ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL);
            Matrix m = new Matrix();
            switch (orientation) {
                case ExifInterface.ORIENTATION_ROTATE_90: m.postRotate(90); break;
                case ExifInterface.ORIENTATION_ROTATE_180: m.postRotate(180); break;
                case ExifInterface.ORIENTATION_ROTATE_270: m.postRotate(270); break;
                case ExifInterface.ORIENTATION_FLIP_HORIZONTAL: m.postScale(-1, 1); break;
                case ExifInterface.ORIENTATION_FLIP_VERTICAL: m.postScale(1, -1); break;
                default: return bmp;
            }
            Bitmap rotated = Bitmap.createBitmap(bmp, 0, 0,
                    bmp.getWidth(), bmp.getHeight(), m, true);
            if (rotated != bmp) bmp.recycle();
            return rotated;
        } catch (Exception e) {
            return bmp; // rotation is best-effort; the photo still saves
        }
    }

    private void saveBitmapAsPhoto(Bitmap bmp) throws Exception {
        int w = bmp.getWidth(), h = bmp.getHeight();
        int maxDim = Math.max(w, h);
        if (maxDim > MAX_PHOTO_DIM) {
            float scale = (float) MAX_PHOTO_DIM / maxDim;
            Bitmap scaled = Bitmap.createScaledBitmap(bmp,
                    Math.round(w * scale), Math.round(h * scale), true);
            if (scaled != bmp) bmp.recycle();
            bmp = scaled;
        }
        long now = System.currentTimeMillis();
        String fileName = "photo_" + now + ".jpg";
        File dest = new File(PhotoFileProvider.photosDir(this), fileName);
        FileOutputStream out = new FileOutputStream(dest);
        bmp.compress(Bitmap.CompressFormat.JPEG, 82, out);
        out.close();
        bmp.recycle();
        db.addProgressPhoto(now, selectedPose, fileName);
        Toast.makeText(this, "התמונה נשמרה ✓ (" + selectedPose + ")",
                Toast.LENGTH_LONG).show();
        // onResume rebuilds the screen with the new photo.
    }

    private File photoFile(Db.ProgressPhoto ph) {
        return new File(PhotoFileProvider.photosDir(this), ph.fileName);
    }

    /** Sampled decode of a stored photo, roughly targetPx on the long side. */
    private Bitmap loadPhoto(Db.ProgressPhoto ph, int targetPx) {
        File f = photoFile(ph);
        if (!f.exists()) return null;
        BitmapFactory.Options bounds = new BitmapFactory.Options();
        bounds.inJustDecodeBounds = true;
        BitmapFactory.decodeFile(f.getAbsolutePath(), bounds);
        int sample = 1;
        while (Math.max(bounds.outWidth, bounds.outHeight) / (sample * 2)
                >= targetPx) {
            sample *= 2;
        }
        BitmapFactory.Options opts = new BitmapFactory.Options();
        opts.inSampleSize = sample;
        return BitmapFactory.decodeFile(f.getAbsolutePath(), opts);
    }

    // ================= gallery + compare =================
    private LinearLayout galleryCard() {
        LinearLayout card = Ui.card(this);
        card.addView(cardTitle("התמונות שלי"));
        List<Db.ProgressPhoto> photos = db.progressPhotos(); // newest first
        if (photos.isEmpty()) {
            card.addView(Ui.text(this,
                    "עוד אין תמונות. צלם היום חזית, צד וגב — זו נקודת ההתחלה שלך.",
                    15, Ui.MUTED));
            return card;
        }
        card.addView(Ui.text(this,
                "לחץ על שתי תמונות מאותה זווית כדי להשוות ביניהן למטה.",
                14, Ui.MUTED));
        LinearLayout row = null;
        for (int i = 0; i < photos.size(); i++) {
            if (i % 2 == 0) {
                row = Ui.row(this);
                row.setGravity(Gravity.TOP);
                card.addView(row);
            }
            row.addView(photoCell(photos.get(i)));
            if (i == photos.size() - 1 && photos.size() % 2 == 1) {
                // Keep the last cell half-width like the others.
                View spacer = new View(this);
                spacer.setLayoutParams(Ui.weight(1f));
                row.addView(spacer);
            }
        }
        return card;
    }

    private LinearLayout photoCell(final Db.ProgressPhoto ph) {
        LinearLayout cell = Ui.column(this);
        LinearLayout.LayoutParams lp = Ui.weight(1f);
        lp.setMargins(Ui.dp(this, 4), Ui.dp(this, 4), Ui.dp(this, 4), Ui.dp(this, 4));
        cell.setLayoutParams(lp);
        cell.setPadding(Ui.dp(this, 6), Ui.dp(this, 6), Ui.dp(this, 6), Ui.dp(this, 6));
        cell.setBackground(selectedPhotoIds.contains(ph.id)
                ? Ui.roundedBorder(Ui.CARD2, Ui.ACCENT, 12, this)
                : Ui.rounded(Ui.CARD2, 12, this));
        photoCells.put(ph.id, cell);

        ImageView iv = new ImageView(this);
        iv.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(this, 200)));
        iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
        iv.setBackground(Ui.rounded(Color.BLACK, 10, this));
        Assets.roundedClip(iv, Ui.dp(this, 10));
        Bitmap bmp = loadPhoto(ph, Ui.dp(this, 320));
        if (bmp != null) iv.setImageBitmap(bmp);
        String label = "תמונת " + ph.pose + " מ־" + Ui.fmtDate(ph.dateMs)
                + ". לחץ לבחירה להשוואה";
        iv.setContentDescription(label);
        iv.setTooltipText(label);
        iv.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { togglePhotoSelection(ph); }
        });
        cell.addView(iv);

        TextView meta = Ui.text(this,
                ph.pose + " · " + Ui.ltr(Ui.fmtDate(ph.dateMs)), 14, Ui.TEXT);
        meta.setGravity(Gravity.CENTER);
        Ui.ellipsize(meta, 1);
        cell.addView(meta);

        Button del = Ui.smallButton(this, "מחק");
        del.setMinHeight(Ui.dp(this, 48));
        del.setContentDescription("מחק תמונת " + ph.pose + " מ־" + Ui.fmtDate(ph.dateMs));
        del.setTooltipText("מחק תמונה");
        LinearLayout.LayoutParams delLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        del.setLayoutParams(delLp);
        del.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { confirmDeletePhoto(ph); }
        });
        cell.addView(del);
        return cell;
    }

    private void togglePhotoSelection(Db.ProgressPhoto ph) {
        if (selectedPhotoIds.contains(ph.id)) {
            selectedPhotoIds.remove(Long.valueOf(ph.id));
        } else {
            // Both compared photos must be the same pose.
            for (Long id : selectedPhotoIds) {
                Db.ProgressPhoto other = findPhoto(id);
                if (other != null && !other.pose.equals(ph.pose)) {
                    Toast.makeText(this,
                            "להשוואה הוגנת בחר שתי תמונות מאותה זווית ("
                                    + other.pose + " מול " + ph.pose + " לא עובד).",
                            Toast.LENGTH_LONG).show();
                    return;
                }
            }
            selectedPhotoIds.add(ph.id);
            if (selectedPhotoIds.size() > 2) selectedPhotoIds.remove(0);
        }
        for (Map.Entry<Long, LinearLayout> e : photoCells.entrySet()) {
            e.getValue().setBackground(selectedPhotoIds.contains(e.getKey())
                    ? Ui.roundedBorder(Ui.CARD2, Ui.ACCENT, 12, this)
                    : Ui.rounded(Ui.CARD2, 12, this));
        }
        refreshCompare();
    }

    private Db.ProgressPhoto findPhoto(long id) {
        for (Db.ProgressPhoto ph : db.progressPhotos()) {
            if (ph.id == id) return ph;
        }
        return null;
    }

    private void confirmDeletePhoto(final Db.ProgressPhoto ph) {
        new AlertDialog.Builder(this)
                .setTitle("מחיקת תמונה")
                .setMessage("למחוק את תמונת ה" + ph.pose + " מ־"
                        + Ui.fmtDate(ph.dateMs) + "? אי אפשר לשחזר אותה.")
                .setPositiveButton("מחק", new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int w) {
                        File f = photoFile(ph);
                        if (f.exists()) f.delete();
                        db.deleteProgressPhoto(ph.id);
                        selectedPhotoIds.remove(Long.valueOf(ph.id));
                        Toast.makeText(BodyProgressActivity.this, "התמונה נמחקה",
                                Toast.LENGTH_SHORT).show();
                        buildUi();
                    }
                })
                .setNegativeButton("ביטול", null)
                .show();
    }

    private void refreshCompare() {
        if (compareContainer == null) return;
        compareContainer.removeAllViews();
        if (selectedPhotoIds.size() < 2) {
            compareContainer.addView(Ui.text(this,
                    selectedPhotoIds.isEmpty()
                            ? "עוד לא בחרת תמונות. לחץ על שתי תמונות מאותה זווית למעלה."
                            : "בחרת תמונה אחת. לחץ על עוד אחת מאותה זווית.",
                    15, Ui.MUTED));
            return;
        }
        Db.ProgressPhoto a = findPhoto(selectedPhotoIds.get(0));
        Db.ProgressPhoto b = findPhoto(selectedPhotoIds.get(1));
        if (a == null || b == null) return;
        final Db.ProgressPhoto older = a.dateMs <= b.dateMs ? a : b;
        final Db.ProgressPhoto newer = older == a ? b : a;
        long days = Math.abs(newer.dateMs - older.dateMs) / (24L * 60 * 60 * 1000);
        compareContainer.addView(Ui.text(this,
                "זווית " + older.pose + " · " + Ui.ltr(Ui.fmtDate(older.dateMs))
                        + " מול " + Ui.ltr(Ui.fmtDate(newer.dateMs)) + " · "
                        + Ui.ltr(String.valueOf(days)) + " ימים ביניהן",
                15, Ui.TEXT));

        // Side by side (older first = right in RTL, labels say which is which).
        LinearLayout sideRow = Ui.row(this);
        sideRow.setGravity(Gravity.TOP);
        sideRow.addView(compareCell(older, "לפני"));
        sideRow.addView(compareCell(newer, "אחרי"));
        compareContainer.addView(sideRow);

        // Overlay with opacity slider.
        TextView overlayTitle = Ui.text(this,
                "שכבה על שכבה — גרור כדי לראות את החדשה מעל הישנה:", 15, Ui.MUTED);
        overlayTitle.setPadding(0, Ui.dp(this, 10), 0, Ui.dp(this, 4));
        compareContainer.addView(overlayTitle);
        FrameLayout frame = new FrameLayout(this);
        frame.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(this, 420)));
        frame.setBackground(Ui.rounded(Color.BLACK, 12, this));
        ImageView base = new ImageView(this);
        base.setLayoutParams(new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        base.setScaleType(ImageView.ScaleType.CENTER_CROP);
        Bitmap baseBmp = loadPhoto(older, Ui.dp(this, 640));
        if (baseBmp != null) base.setImageBitmap(baseBmp);
        base.setContentDescription("התמונה הישנה, " + Ui.fmtDate(older.dateMs));
        frame.addView(base);
        final ImageView top = new ImageView(this);
        top.setLayoutParams(new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        top.setScaleType(ImageView.ScaleType.CENTER_CROP);
        Bitmap topBmp = loadPhoto(newer, Ui.dp(this, 640));
        if (topBmp != null) top.setImageBitmap(topBmp);
        top.setAlpha(0.5f);
        top.setContentDescription("התמונה החדשה, " + Ui.fmtDate(newer.dateMs));
        frame.addView(top);
        compareContainer.addView(frame);

        SeekBar slider = new SeekBar(this);
        slider.setMax(100);
        slider.setProgress(50);
        slider.setMinHeight(Ui.dp(this, 56));
        slider.setContentDescription("שקיפות התמונה החדשה מעל הישנה");
        slider.setTooltipText("שקיפות התמונה החדשה");
        slider.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar s, int progress,
                                                    boolean fromUser) {
                top.setAlpha(progress / 100f);
            }
            @Override public void onStartTrackingTouch(SeekBar s) { }
            @Override public void onStopTrackingTouch(SeekBar s) { }
        });
        compareContainer.addView(slider);
        compareContainer.addView(Ui.text(this,
                "אם התנאים היו זהים (תאורה, זווית, מרחק), מה שאתה רואה כאן הוא "
                        + "השינוי האמיתי. שלח לזיגי בצ׳אט אם אתה רוצה עין נוספת.",
                13, Ui.MUTED));
    }

    private LinearLayout compareCell(Db.ProgressPhoto ph, String tag) {
        LinearLayout cell = Ui.column(this);
        LinearLayout.LayoutParams lp = Ui.weight(1f);
        lp.setMargins(Ui.dp(this, 4), Ui.dp(this, 4), Ui.dp(this, 4), Ui.dp(this, 4));
        cell.setLayoutParams(lp);
        ImageView iv = new ImageView(this);
        iv.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(this, 260)));
        iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
        iv.setBackground(Ui.rounded(Color.BLACK, 10, this));
        Assets.roundedClip(iv, Ui.dp(this, 10));
        Bitmap bmp = loadPhoto(ph, Ui.dp(this, 480));
        if (bmp != null) iv.setImageBitmap(bmp);
        iv.setContentDescription(tag + ": תמונת " + ph.pose + " מ־" + Ui.fmtDate(ph.dateMs));
        cell.addView(iv);
        TextView label = Ui.text(this,
                tag + " · " + Ui.ltr(Ui.fmtDate(ph.dateMs)), 14, Ui.TEXT);
        label.setGravity(Gravity.CENTER);
        Ui.ellipsize(label, 1);
        cell.addView(label);
        return cell;
    }

    // ================= measurements =================
    private LinearLayout measurementsCard() {
        LinearLayout card = Ui.card(this);
        card.addView(cardTitle("מדידות גוף"));
        card.addView(Ui.text(this,
                "סרט מדידה, בבוקר, בלי לכווץ ובלי לנפח. לא חייב למלא הכול בכל פעם. "
                        + "יד: באמצע הזרוע, מכווצת. חזה: בקו הפטמות. מותן: בקו הטבור. "
                        + "ירך: בחלק הרחב ביותר.",
                14, Ui.MUTED));

        inWeight = measureInput("משקל (ק\"ג)");
        inArm = measureInput("יד (ס\"מ)");
        inChest = measureInput("חזה (ס\"מ)");
        inWaist = measureInput("מותן (ס\"מ)");
        inThigh = measureInput("ירך (ס\"מ)");
        card.addView(inputRow("משקל ק\"ג", inWeight, "יד ס\"מ", inArm));
        card.addView(inputRow("חזה ס\"מ", inChest, "מותן ס\"מ", inWaist));
        LinearLayout lastRow = Ui.row(this);
        lastRow.addView(labeledInput("ירך ס\"מ", inThigh));
        View spacer = new View(this);
        spacer.setLayoutParams(Ui.weight(1f));
        lastRow.addView(spacer);
        card.addView(lastRow);

        Button save = Ui.button(this, "שמור מדידות של היום", true);
        save.setContentDescription("שמור מדידות גוף של היום");
        save.setTooltipText("שמור מדידות");
        save.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { saveMeasurements(); }
        });
        card.addView(save);

        // Trend chart with measurement selector.
        TextView trendTitle = Ui.text(this, "מגמה לאורך זמן", 16, Ui.TEXT);
        trendTitle.setTypeface(Ui.fontBold(this));
        trendTitle.setPadding(0, Ui.dp(this, 10), 0, Ui.dp(this, 4));
        card.addView(trendTitle);
        LinearLayout chipRow = Ui.row(this);
        String[][] chips = {{"weight", "משקל"}, {"arm", "יד"}, {"chest", "חזה"},
                {"waist", "מותן"}, {"thigh", "ירך"}};
        for (final String[] chip : chips) {
            Button b = Ui.smallButton(this, chip[1]);
            b.setMinHeight(Ui.dp(this, 52));
            b.setLayoutParams(Ui.weight(1f));
            b.setContentDescription("גרף מגמה: " + chip[1]);
            b.setTooltipText("גרף מגמה: " + chip[1]);
            b.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    selectedMeasure = chip[0];
                    refreshMeasureButtons();
                    refreshMeasureChart();
                }
            });
            measureButtons.put(chip[0], b);
            chipRow.addView(b);
        }
        card.addView(chipRow);
        refreshMeasureButtons();
        measureChartContainer = Ui.column(this);
        measureChartContainer.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        card.addView(measureChartContainer);

        TextView histTitle = Ui.text(this, "היסטוריית מדידות", 16, Ui.TEXT);
        histTitle.setTypeface(Ui.fontBold(this));
        histTitle.setPadding(0, Ui.dp(this, 10), 0, Ui.dp(this, 4));
        card.addView(histTitle);
        measureHistoryContainer = Ui.column(this);
        measureHistoryContainer.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        card.addView(measureHistoryContainer);

        refreshMeasureChart();
        refreshMeasureHistory();
        return card;
    }

    private EditText measureInput(String hint) {
        EditText e = Ui.input(this, hint, true);
        e.setTextSize(20);
        e.setMinHeight(Ui.dp(this, 64));
        e.setContentDescription(hint);
        return e;
    }

    private LinearLayout labeledInput(String label, EditText input) {
        LinearLayout col = Ui.column(this);
        LinearLayout.LayoutParams lp = Ui.weight(1f);
        lp.setMargins(Ui.dp(this, 4), Ui.dp(this, 4), Ui.dp(this, 4), Ui.dp(this, 4));
        col.setLayoutParams(lp);
        TextView l = Ui.text(this, label, 14, Ui.MUTED);
        Ui.ellipsize(l, 1);
        col.addView(l);
        input.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        col.addView(input);
        return col;
    }

    private LinearLayout inputRow(String labelA, EditText a, String labelB, EditText b) {
        LinearLayout row = Ui.row(this);
        row.addView(labeledInput(labelA, a));
        row.addView(labeledInput(labelB, b));
        return row;
    }

    private Double parseMeasure(EditText e, double min, double max, String name) {
        String s = e.getText().toString().trim();
        if (s.length() == 0) return null;
        double v = Ui.parseDouble(s, -1);
        if (v < min || v > max) {
            throw new IllegalArgumentException(name + " לא נראה תקין. בדוק את המספר.");
        }
        return v;
    }

    private void saveMeasurements() {
        try {
            Double weight = parseMeasure(inWeight, 30, 400, "המשקל");
            Double arm = parseMeasure(inArm, 15, 80, "מדידת היד");
            Double chest = parseMeasure(inChest, 50, 200, "מדידת החזה");
            Double waist = parseMeasure(inWaist, 40, 200, "מדידת המותן");
            Double thigh = parseMeasure(inThigh, 25, 120, "מדידת הירך");
            if (weight == null && arm == null && chest == null
                    && waist == null && thigh == null) {
                Toast.makeText(this, "מלא לפחות מדידה אחת", Toast.LENGTH_SHORT).show();
                return;
            }
            db.addMeasurement(weight, arm, chest, waist, thigh);
            inWeight.setText(""); inArm.setText(""); inChest.setText("");
            inWaist.setText(""); inThigh.setText("");
            Toast.makeText(this, "המדידות נשמרו ✓", Toast.LENGTH_LONG).show();
            refreshEmphasis();
            refreshMeasureChart();
            refreshMeasureHistory();
        } catch (IllegalArgumentException e) {
            Toast.makeText(this, e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    private void refreshMeasureButtons() {
        for (Map.Entry<String, Button> e : measureButtons.entrySet()) {
            boolean sel = e.getKey().equals(selectedMeasure);
            e.getValue().setBackground(Ui.rounded(sel ? Ui.ACCENT : Ui.CARD2, 10, this));
            e.getValue().setTextColor(sel ? Color.BLACK : Ui.TEXT);
            e.getValue().setTypeface(sel ? Ui.fontBold(this) : Ui.font(this));
        }
    }

    private Double measureValue(Db.Measurement m, String key) {
        if ("weight".equals(key)) return m.weightKg;
        if ("arm".equals(key)) return m.armCm;
        if ("chest".equals(key)) return m.chestCm;
        if ("waist".equals(key)) return m.waistCm;
        return m.thighCm;
    }

    private String measureName(String key) {
        if ("weight".equals(key)) return "משקל";
        if ("arm".equals(key)) return "יד";
        if ("chest".equals(key)) return "חזה";
        if ("waist".equals(key)) return "מותן";
        return "ירך";
    }

    private void refreshMeasureChart() {
        if (measureChartContainer == null) return;
        measureChartContainer.removeAllViews();
        List<Double> values = new ArrayList<Double>();
        List<Long> dates = new ArrayList<Long>();
        for (Db.Measurement m : db.measurementsHistory()) {
            Double v = measureValue(m, selectedMeasure);
            if (v != null) { values.add(v); dates.add(m.dateMs); }
        }
        String unit = "weight".equals(selectedMeasure) ? "ק\"ג" : "ס\"מ";
        if (values.isEmpty()) {
            measureChartContainer.addView(Ui.text(this,
                    "עוד אין מדידות " + measureName(selectedMeasure) + ".",
                    14, Ui.MUTED));
            return;
        }
        if (values.size() >= 2) {
            ChartView chart = new ChartView(this);
            chart.setData(values, null);
            chart.setContentDescription("גרף מגמת " + measureName(selectedMeasure));
            measureChartContainer.addView(chart);
        }
        double first = values.get(0);
        double last = values.get(values.size() - 1);
        String line = "אחרון: " + Ui.ltr(Coach.fmt1(last)) + " " + unit
                + " (" + Ui.ltr(Ui.fmtDate(dates.get(dates.size() - 1))) + ")";
        if (values.size() >= 2) {
            long days = (dates.get(dates.size() - 1) - dates.get(0))
                    / (24L * 60 * 60 * 1000);
            line += " · שינוי מהמדידה הראשונה: " + Coach.fmtDelta(last - first)
                    + " " + unit + " ב־" + Ui.ltr(String.valueOf(days)) + " ימים";
        }
        measureChartContainer.addView(Ui.text(this, line, 15, Ui.TEXT));
    }

    private void refreshMeasureHistory() {
        if (measureHistoryContainer == null) return;
        measureHistoryContainer.removeAllViews();
        List<Db.Measurement> ms = db.measurementsHistory(); // oldest first
        if (ms.isEmpty()) {
            measureHistoryContainer.addView(Ui.text(this,
                    "עוד אין מדידות שמורות.", 14, Ui.MUTED));
            return;
        }
        for (int i = ms.size() - 1; i >= 0; i--) {
            final Db.Measurement m = ms.get(i);
            LinearLayout row = Ui.row(this);
            TextView t = Ui.text(this, measurementSummary(m), 14, Ui.TEXT);
            t.setLayoutParams(Ui.weight(1f));
            row.addView(t);
            Button del = Ui.smallButton(this, "מחק");
            del.setMinHeight(Ui.dp(this, 48));
            del.setContentDescription("מחק מדידות מ־" + Ui.fmtDate(m.dateMs));
            del.setTooltipText("מחק מדידות");
            del.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) { confirmDeleteMeasurement(m); }
            });
            row.addView(del);
            measureHistoryContainer.addView(row);
        }
    }

    private String measurementSummary(Db.Measurement m) {
        StringBuilder sb = new StringBuilder(Ui.ltr(Ui.fmtDate(m.dateMs)));
        if (m.weightKg != null) sb.append(" · משקל ").append(Ui.ltr(Coach.fmt1(m.weightKg))).append(" ק\"ג");
        if (m.armCm != null) sb.append(" · יד ").append(Ui.ltr(Coach.fmt1(m.armCm))).append(" ס\"מ");
        if (m.chestCm != null) sb.append(" · חזה ").append(Ui.ltr(Coach.fmt1(m.chestCm))).append(" ס\"מ");
        if (m.waistCm != null) sb.append(" · מותן ").append(Ui.ltr(Coach.fmt1(m.waistCm))).append(" ס\"מ");
        if (m.thighCm != null) sb.append(" · ירך ").append(Ui.ltr(Coach.fmt1(m.thighCm))).append(" ס\"מ");
        return sb.toString();
    }

    private void confirmDeleteMeasurement(final Db.Measurement m) {
        new AlertDialog.Builder(this)
                .setTitle("מחיקת מדידות")
                .setMessage("למחוק את המדידות מ־" + Ui.fmtDate(m.dateMs) + "?")
                .setPositiveButton("מחק", new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int w) {
                        db.deleteMeasurement(m.id);
                        refreshEmphasis();
                        refreshMeasureChart();
                        refreshMeasureHistory();
                    }
                })
                .setNegativeButton("ביטול", null)
                .show();
    }

    private LinearLayout privacyCard() {
        LinearLayout card = Ui.card(this);
        card.addView(cardTitle("פרטיות וגיבוי"));
        card.addView(Ui.text(this,
                "התמונות נשארות רק על הטלפון הזה, בתוך האפליקציה, ולא נכללות בקובץ "
                        + "הגיבוי (הן גדולות מדי). המדידות כן נכללות בגיבוי. שים לב: "
                        + "אם תמחק את האפליקציה, התמונות יימחקו איתה.",
                14, Ui.MUTED));
        return card;
    }
}
