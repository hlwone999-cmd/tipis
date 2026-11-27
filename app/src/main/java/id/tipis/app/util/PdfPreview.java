package id.tipis.app.util;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.pdf.PdfRenderer;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.os.ParcelFileDescriptor;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;

/** Render halaman pertama PDF untuk pratinjau. */
public final class PdfPreview {

    private static final ExecutorService EXECUTOR = Executors.newSingleThreadExecutor();
    private static final Handler MAIN = new Handler(Looper.getMainLooper());

    private PdfPreview() {
    }

    public static void loadFirstPage(Context context, Uri uri, int maxWidth,
                                     Consumer<Bitmap> callback) {
        final Context app = context.getApplicationContext();
        EXECUTOR.execute(() -> {
            Bitmap bitmap = null;
            ParcelFileDescriptor descriptor = null;
            PdfRenderer renderer = null;
            try {
                descriptor = app.getContentResolver().openFileDescriptor(uri, "r");
                if (descriptor != null) {
                    renderer = new PdfRenderer(descriptor);
                    if (renderer.getPageCount() > 0) {
                        PdfRenderer.Page page = renderer.openPage(0);
                        try {
                            float scale = maxWidth / (float) page.getWidth();
                            int width = Math.max(1, maxWidth);
                            int height = Math.max(1, Math.round(page.getHeight() * scale));
                            bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
                            bitmap.eraseColor(Color.WHITE);
                            page.render(bitmap, null, null,
                                    PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY);
                        } finally {
                            page.close();
                        }
                    }
                }
            } catch (Throwable ignored) {
                bitmap = null;
            } finally {
                if (renderer != null) {
                    try {
                        renderer.close();
                    } catch (Exception ignored) {
                    }
                }
                if (descriptor != null) {
                    try {
                        descriptor.close();
                    } catch (Exception ignored) {
                    }
                }
            }
            final Bitmap result = bitmap;
            MAIN.post(() -> callback.accept(result));
        });
    }
}
