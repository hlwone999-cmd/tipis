package id.tipis.app.data;

import android.content.ContentResolver;
import android.content.ContentUris;
import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.net.Uri;
import android.os.Environment;
import android.provider.MediaStore;
import android.util.Log;

import java.io.IOException;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.List;

/** Simpan & kelola PDF di Download/Tipis lewat MediaStore (tanpa izin storage). */
public final class PdfStore {

    private static final String TAG = "PdfStore";
    private static final String FOLDER = Environment.DIRECTORY_DOWNLOADS + "/Tipis";

    public static final class PdfFile {
        public final Uri uri;
        public final String name;
        public final long sizeBytes;
        public final long dateAdded;

        PdfFile(Uri uri, String name, long sizeBytes, long dateAdded) {
            this.uri = uri;
            this.name = name;
            this.sizeBytes = sizeBytes;
            this.dateAdded = dateAdded;
        }
    }

    private PdfStore() {
    }

    public static Uri save(Context ctx, byte[] data, String fileName) throws IOException {
        ContentResolver resolver = ctx.getContentResolver();
        ContentValues values = new ContentValues();
        values.put(MediaStore.MediaColumns.DISPLAY_NAME, fileName);
        values.put(MediaStore.MediaColumns.MIME_TYPE, "application/pdf");
        values.put(MediaStore.MediaColumns.RELATIVE_PATH, FOLDER);
        values.put(MediaStore.MediaColumns.IS_PENDING, 1);

        Uri uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values);
        if (uri == null) {
            throw new IOException("Tidak bisa membuat entri MediaStore");
        }

        try (OutputStream out = resolver.openOutputStream(uri)) {
            if (out == null) {
                throw new IOException("Tidak bisa membuka file tujuan");
            }
            out.write(data);
            out.flush();
        } catch (IOException e) {
            resolver.delete(uri, null, null);
            throw e;
        }

        ContentValues done = new ContentValues();
        done.put(MediaStore.MediaColumns.IS_PENDING, 0);
        resolver.update(uri, done, null, null);
        return uri;
    }

    public static String displayName(Context ctx, Uri uri, String fallback) {
        try (Cursor c = ctx.getContentResolver().query(uri,
                new String[]{MediaStore.MediaColumns.DISPLAY_NAME}, null, null, null)) {
            if (c != null && c.moveToFirst()) {
                String name = c.getString(0);
                if (name != null && !name.isEmpty()) {
                    return name;
                }
            }
        } catch (Exception ignored) {
            // pakai fallback
        }
        return fallback;
    }

    public static List<PdfFile> list(Context ctx) {
        List<PdfFile> files = new ArrayList<>();
        String[] projection = {
                MediaStore.Downloads._ID,
                MediaStore.Downloads.DISPLAY_NAME,
                MediaStore.Downloads.SIZE,
                MediaStore.Downloads.DATE_ADDED
        };
        String selection = MediaStore.Downloads.RELATIVE_PATH + " = ? OR "
                + MediaStore.Downloads.RELATIVE_PATH + " LIKE ?";
        String[] args = {FOLDER, FOLDER + "/%"};
        String order = MediaStore.Downloads.DATE_ADDED + " DESC";

        try (Cursor c = ctx.getContentResolver().query(
                MediaStore.Downloads.EXTERNAL_CONTENT_URI,
                projection, selection, args, order)) {
            if (c == null) {
                return files;
            }
            while (c.moveToNext()) {
                long id = c.getLong(0);
                String name = c.getString(1);
                long size = c.getLong(2);
                long date = c.getLong(3);
                files.add(new PdfFile(
                        ContentUris.withAppendedId(MediaStore.Downloads.EXTERNAL_CONTENT_URI, id),
                        name == null ? "PDF" : name, size, date));
            }
        } catch (Exception e) {
            Log.w(TAG, "Riwayat tidak bisa dibaca: " + e.getClass().getSimpleName());
        }
        return files;
    }

    public static boolean delete(Context ctx, Uri uri) {
        try {
            return ctx.getContentResolver().delete(uri, null, null) > 0;
        } catch (Exception e) {
            Log.w(TAG, "Hapus gagal: " + e.getClass().getSimpleName());
            return false;
        }
    }

    /** Ganti nama file PDF milik aplikasi. */
    public static boolean rename(Context ctx, Uri uri, String newName) {
        String name = id.tipis.app.util.Fmt.pdfName(newName, "tipis");
        ContentValues values = new ContentValues();
        values.put(MediaStore.MediaColumns.DISPLAY_NAME, name);
        try {
            return ctx.getContentResolver().update(uri, values, null, null) > 0;
        } catch (Exception e) {
            Log.w(TAG, "Ganti nama gagal: " + e.getClass().getSimpleName());
            return false;
        }
    }
}
