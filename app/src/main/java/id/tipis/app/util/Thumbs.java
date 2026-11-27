package id.tipis.app.util;

import android.content.Context;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.util.LruCache;
import android.util.Size;
import android.widget.ImageView;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Thumbnail asinkron dengan cache memori sederhana. */
public final class Thumbs {

    private static final ExecutorService EXEC = Executors.newFixedThreadPool(2);
    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    private static final LruCache<String, Bitmap> CACHE =
            new LruCache<String, Bitmap>(10 * 1024 * 1024) {
                @Override
                protected int sizeOf(String key, Bitmap value) {
                    return value.getByteCount();
                }
            };

    private Thumbs() {
    }

    public static void load(Context ctx, Uri uri, ImageView view, int px) {
        String key = uri + "@" + px;
        Bitmap cached = CACHE.get(key);
        if (cached != null && !cached.isRecycled()) {
            view.setImageBitmap(cached);
            return;
        }

        view.setTag(key);
        view.setImageDrawable(null);
        Context app = ctx.getApplicationContext();

        EXEC.execute(() -> {
            Bitmap bitmap = null;
            try {
                bitmap = app.getContentResolver().loadThumbnail(uri, new Size(px, px), null);
            } catch (Exception ignored) {
                // fallback di bawah
            }
            if (bitmap == null) {
                try {
                    bitmap = BitmapLoader.load(app, uri, px);
                } catch (Exception ignored) {
                    // biarkan kosong
                }
            }
            final Bitmap result = bitmap;
            MAIN.post(() -> {
                if (result == null || !key.equals(view.getTag())) {
                    return;
                }
                CACHE.put(key, result);
                view.setImageBitmap(result);
            });
        });
    }
}
