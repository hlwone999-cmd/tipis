package id.tipis.app.pdf;

import android.content.Context;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import id.tipis.app.R;
import id.tipis.app.data.PdfStore;
import id.tipis.app.util.BitmapLoader;
import id.tipis.app.util.Fmt;

/** Orkestrasi: foto -> kompres -> PDF -> simpan ke Downloads. */
public final class CompressionEngine {

    public static final class Result {
        public final Uri uri;
        public final String name;
        public final long sizeBytes;
        public final int pages;
        public final int targetBytes;

        Result(Uri uri, String name, long sizeBytes, int pages, int targetBytes) {
            this.uri = uri;
            this.name = name;
            this.sizeBytes = sizeBytes;
            this.pages = pages;
            this.targetBytes = targetBytes;
        }

        public boolean meetsTarget() {
            return targetBytes <= 0 || sizeBytes <= targetBytes;
        }
    }

    public interface Callback {
        void onProgress(int completed, int total);

        void onSuccess(Result result);

        void onError(String message);
    }

    private interface Progress {
        void onPage(int completed, int total);
    }

    private static final String TAG = "CompressionEngine";
    private static final ExecutorService EXECUTOR = Executors.newSingleThreadExecutor();

    private CompressionEngine() {
    }

    public static void run(Context context, List<Uri> uris, int targetBytes, boolean a4,
                           Callback callback) {
        final Context app = context.getApplicationContext();
        final Handler main = new Handler(Looper.getMainLooper());

        EXECUTOR.execute(() -> {
            try {
                Result result = process(app, uris, targetBytes, a4,
                        (completed, total) -> main.post(() -> callback.onProgress(completed, total)));
                main.post(() -> callback.onSuccess(result));
            } catch (Throwable t) {
                Log.e(TAG, "Gagal membuat PDF", t);
                final String message = friendly(app, t);
                main.post(() -> callback.onError(message));
            }
        });
    }

    private static Result process(Context app, List<Uri> uris, int targetBytes, boolean a4,
                                  Progress progress) throws IOException {
        if (uris.isEmpty()) {
            throw new IOException("Tidak ada foto");
        }

        int total = uris.size();
        int perPageBudget = targetBytes > 0
                ? Math.max(5000, (int) ((targetBytes * 0.96d - 2500d) / total) - 700)
                : -1;

        byte[] pdf = null;
        String fileName = Fmt.newFileName();
        for (int attempt = 0; attempt < 2; attempt++) {
            List<PdfBuilder.Page> pages = new ArrayList<>(total);
            for (int i = 0; i < total; i++) {
                int maxSide = a4 ? 2000 : 2400;
                android.graphics.Bitmap bitmap = BitmapLoader.load(app, uris.get(i), maxSide);
                try {
                    byte[] jpeg = perPageBudget > 0
                            ? JpegCompressor.compressToBudget(bitmap, perPageBudget)
                            : JpegCompressor.encode(bitmap, 85);
                    pages.add(new PdfBuilder.Page(jpeg, bitmap.getWidth(), bitmap.getHeight()));
                } finally {
                    bitmap.recycle();
                }
                progress.onPage(i + 1, total);
            }

            PdfBuilder builder = new PdfBuilder(a4, fileName);
            for (PdfBuilder.Page page : pages) {
                builder.addPage(page.jpeg, page.width, page.height);
            }
            pdf = builder.build();

            if (perPageBudget <= 0 || pdf.length <= targetBytes) {
                break;
            }
            // Target belum tercapai: coba sekali lagi dengan anggaran lebih ketat.
            perPageBudget = Math.max(4500, (int) (perPageBudget * 0.82));
        }

        if (pdf == null) {
            throw new IOException("PDF kosong");
        }

        String requestedName = fileName;
        Uri uri = PdfStore.save(app, pdf, requestedName);
        String actualName = PdfStore.displayName(app, uri, requestedName);
        return new Result(uri, actualName, pdf.length, total, targetBytes);
    }

    private static String friendly(Context app, Throwable t) {
        if (t instanceof OutOfMemoryError) {
            return app.getString(R.string.error_storage);
        }
        if (t instanceof IOException) {
            String msg = t.getMessage();
            String lower = msg == null ? "" : msg.toLowerCase(Locale.US);
            if (lower.contains("mediastore") || lower.contains("tujuan")
                    || lower.contains("menulis") || lower.contains("penyimpanan")
                    || lower.contains("enospc") || lower.contains("space")) {
                return app.getString(R.string.error_storage);
            }
            return app.getString(R.string.error_read);
        }
        return app.getString(R.string.error_generic);
    }
}
