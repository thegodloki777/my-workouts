package com.philip.workout;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.database.Cursor;
import android.database.MatrixCursor;
import android.net.Uri;
import android.os.ParcelFileDescriptor;
import android.provider.OpenableColumns;

import java.io.File;
import java.io.FileNotFoundException;

/**
 * Dependency-free stand-in for AndroidX FileProvider (the manual build has
 * no AndroidX). It serves exactly ONE file — the temporary camera-capture
 * target inside app-internal storage — so the system camera app can write
 * a full-size progress photo there via ACTION_IMAGE_CAPTURE +
 * EXTRA_OUTPUT. That needs no CAMERA permission and no storage permission.
 * The provider is not exported; access is granted per-intent only
 * (FLAG_GRANT_WRITE_URI_PERMISSION). Any other path is refused, so it can
 * never be used to read the workout database or saved photos.
 */
public class PhotoFileProvider extends ContentProvider {

    public static final String AUTHORITY = "com.philip.workout.fileprovider";
    public static final String CAPTURE_FILE = "capture_tmp.jpg";
    public static final String PHOTOS_DIR = "progress_photos";

    public static Uri captureUri() {
        return Uri.parse("content://" + AUTHORITY + "/" + CAPTURE_FILE);
    }

    /** Directory holding progress photos (app-internal, on-device only). */
    public static File photosDir(android.content.Context ctx) {
        File dir = new File(ctx.getFilesDir(), PHOTOS_DIR);
        if (!dir.exists()) dir.mkdirs();
        return dir;
    }

    private File captureFile() {
        return new File(photosDir(getContext()), CAPTURE_FILE);
    }

    @Override
    public boolean onCreate() {
        return true;
    }

    @Override
    public ParcelFileDescriptor openFile(Uri uri, String mode)
            throws FileNotFoundException {
        if (!CAPTURE_FILE.equals(uri.getLastPathSegment())) {
            throw new FileNotFoundException("unknown path: " + uri);
        }
        File f = captureFile();
        // Same mode mapping AndroidX FileProvider uses.
        int m;
        if ("r".equals(mode)) {
            m = ParcelFileDescriptor.MODE_READ_ONLY;
        } else if ("w".equals(mode) || "wt".equals(mode)) {
            m = ParcelFileDescriptor.MODE_WRITE_ONLY
                    | ParcelFileDescriptor.MODE_CREATE
                    | ParcelFileDescriptor.MODE_TRUNCATE;
        } else if ("wa".equals(mode)) {
            m = ParcelFileDescriptor.MODE_WRITE_ONLY
                    | ParcelFileDescriptor.MODE_CREATE
                    | ParcelFileDescriptor.MODE_APPEND;
        } else if ("rw".equals(mode)) {
            m = ParcelFileDescriptor.MODE_READ_WRITE
                    | ParcelFileDescriptor.MODE_CREATE;
        } else if ("rwt".equals(mode)) {
            m = ParcelFileDescriptor.MODE_READ_WRITE
                    | ParcelFileDescriptor.MODE_CREATE
                    | ParcelFileDescriptor.MODE_TRUNCATE;
        } else {
            throw new IllegalArgumentException("bad mode: " + mode);
        }
        return ParcelFileDescriptor.open(f, m);
    }

    @Override
    public String getType(Uri uri) {
        return "image/jpeg";
    }

    @Override
    public Cursor query(Uri uri, String[] projection, String selection,
                        String[] selectionArgs, String sortOrder) {
        // Some camera apps ask for display name / size before writing.
        MatrixCursor c = new MatrixCursor(new String[]{
                OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE});
        File f = captureFile();
        c.addRow(new Object[]{CAPTURE_FILE, f.exists() ? f.length() : 0L});
        return c;
    }

    @Override
    public Uri insert(Uri uri, ContentValues values) {
        return null;
    }

    @Override
    public int delete(Uri uri, String selection, String[] selectionArgs) {
        return 0;
    }

    @Override
    public int update(Uri uri, ContentValues values, String selection,
                      String[] selectionArgs) {
        return 0;
    }
}
