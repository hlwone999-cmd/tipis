package id.tipis.app.pdf;

import android.graphics.Bitmap;

import java.io.ByteArrayOutputStream;

/** Kompresi JPEG dengan target ukuran byte per halaman. */
public final class JpegCompressor {

    private JpegCompressor() {
    }

    public static byte[] encode(Bitmap bitmap, int quality) {
        ByteArrayOutputStream out = new ByteArrayOutputStream(96 * 1024);
        if (!bitmap.compress(Bitmap.CompressFormat.JPEG, quality, out)) {
            throw new IllegalStateException("Bitmap gagal dikompres");
        }
        return out.toByteArray();
    }

    /**
     * Cari kualitas tertinggi yang masih muat di anggaran byte.
     * Jika kualitas minimum masih terlalu besar, perkecil dimensi 18% dan ulangi.
     */
    public static byte[] compressToBudget(Bitmap source, int budgetBytes) {
        int budget = Math.max(4096, budgetBytes);
        Bitmap current = source;

        try {
            for (int attempt = 0; attempt < 4; attempt++) {
                byte[] atMax = encode(current, 90);
                if (atMax.length <= budget) {
                    return atMax;
                }

                int low = 28;
                int high = 88;
                byte[] best = null;
                while (low <= high) {
                    int mid = (low + high) >>> 1;
                    byte[] candidate = encode(current, mid);
                    if (candidate.length <= budget) {
                        best = candidate;
                        low = mid + 1;
                    } else {
                        high = mid - 1;
                    }
                }
                if (best != null) {
                    return best;
                }

                int longest = Math.max(current.getWidth(), current.getHeight());
                int nextLongest = Math.max(700, Math.round(longest * 0.82f));
                if (nextLongest >= longest) {
                    break;
                }
                float scale = nextLongest / (float) longest;
                int w = Math.max(1, Math.round(current.getWidth() * scale));
                int h = Math.max(1, Math.round(current.getHeight() * scale));
                Bitmap scaled = Bitmap.createScaledBitmap(current, w, h, true);
                if (current != source) {
                    current.recycle();
                }
                current = scaled;
            }

            byte[] fallback = encode(current, 28);
            if (current != source) {
                current.recycle();
            }
            return fallback;
        } finally {
            if (current != source && !current.isRecycled()) {
                current.recycle();
            }
        }
    }
}
