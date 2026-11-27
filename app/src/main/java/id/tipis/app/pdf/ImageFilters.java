package id.tipis.app.pdf;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.ColorMatrix;
import android.graphics.ColorMatrixColorFilter;
import android.graphics.Paint;

/** Filter dokumen sebelum foto/gambar dikompres menjadi JPEG. */
public final class ImageFilters {

    public enum Mode {
        COLOR,
        GRAY,
        BW,
        ENHANCE
    }

    private ImageFilters() {
    }

    public static Mode fromKey(String key, Mode fallback) {
        if (key == null) {
            return fallback;
        }
        try {
            return Mode.valueOf(key);
        } catch (IllegalArgumentException e) {
            return fallback;
        }
    }

    /**
     * Mengembalikan bitmap baru untuk GRAY/BW/ENHANCE (bitmap sumber di-recycle),
     * atau bitmap yang sama untuk COLOR.
     */
    public static Bitmap apply(Bitmap src, Mode mode) {
        if (src == null || mode == null || mode == Mode.COLOR) {
            return src;
        }

        Bitmap out = Bitmap.createBitmap(src.getWidth(), src.getHeight(), Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(out);
        Paint paint = new Paint(Paint.FILTER_BITMAP_FLAG | Paint.ANTI_ALIAS_FLAG);

        ColorMatrix matrix = new ColorMatrix();
        if (mode == Mode.GRAY || mode == Mode.BW) {
            matrix.setSaturation(0f);
        } else {
            // Sedikit kontras + kecerahan agar foto buram lebih terbaca.
            float contrast = 1.18f;
            float translate = -12f;
            matrix.set(new float[]{
                    contrast, 0, 0, 0, translate,
                    0, contrast, 0, 0, translate,
                    0, 0, contrast, 0, translate,
                    0, 0, 0, 1, 0
            });
        }
        paint.setColorFilter(new ColorMatrixColorFilter(matrix));
        canvas.drawBitmap(src, 0f, 0f, paint);

        if (mode == Mode.BW) {
            threshold(out);
        }
        if (out != src) {
            src.recycle();
        }
        return out;
    }

    private static void threshold(Bitmap bitmap) {
        int width = bitmap.getWidth();
        int height = bitmap.getHeight();
        int[] row = new int[width];
        for (int y = 0; y < height; y++) {
            bitmap.getPixels(row, 0, width, 0, y, width, 1);
            for (int x = 0; x < width; x++) {
                int color = row[x];
                int r = (color >> 16) & 0xFF;
                int g = (color >> 8) & 0xFF;
                int b = color & 0xFF;
                int luminance = (r * 30 + g * 59 + b * 11) / 100;
                row[x] = luminance < 165 ? 0xFF000000 : 0xFFFFFFFF;
            }
            bitmap.setPixels(row, 0, width, 0, y, width, 1);
        }
    }
}
