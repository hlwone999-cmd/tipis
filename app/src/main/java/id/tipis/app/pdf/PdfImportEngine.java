package id.tipis.app.pdf;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.pdf.PdfRenderer;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.os.ParcelFileDescriptor;
import android.util.Log;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.TreeSet;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import id.tipis.app.R;
import id.tipis.app.data.PdfStore;
import id.tipis.app.util.Fmt;

/**
 * Kompres / gabung / pisah PDF yang sudah ada, tanpa library pihak ketiga.
 *
 * <p>Halaman dirender dengan {@link PdfRenderer} bawaan Android, difilter,
 * lalu dikompres menjadi JPEG dengan target byte yang sama seperti alur foto.
 * Konsekuensinya teks tidak lagi bisa dicari (menjadi gambar) — trade-off yang
 * disengaja agar ukuran file bisa dikendalikan sepenuhnya secara offline.</p>
 */
public final class PdfImportEngine {

    public static final int MAX_PAGES = 60;

    public static final class LockedPdfException extends IOException {
        public LockedPdfException(Throwable cause) {
            super("PDF terkunci atau tidak bisa dibuka", cause);
        }
    }

    public static final class TooManyPagesException extends IOException {
        public TooManyPagesException() {
            super("Terlalu banyak halaman");
        }
    }

    private static final String TAG = "PdfImportEngine";
    private static final ExecutorService EXECUTOR = Executors.newSingleThreadExecutor();

    private PdfImportEngine() {
    }

    /** @param selectedPages null = semua halaman; array 0-based untuk mode pisah. */
    public static void run(Context context, List<Uri> pdfs, int[] selectedPages,
                           JobOptions options, CompressionEngine.Callback callback) {
        final Context app = context.getApplicationContext();
        final Handler main = new Handler(Looper.getMainLooper());

        EXECUTOR.execute(() -> {
            try {
                CompressionEngine.Result result = process(app, pdfs, selectedPages, options,
                        (done, total) -> main.post(() -> callback.onProgress(done, total)));
                main.post(() -> callback.onSuccess(result));
            } catch (Throwable t) {
                Log.e(TAG, "Gagal memproses PDF", t);
                final String message = friendly(app, t);
                main.post(() -> callback.onError(message));
            }
        });
    }

    /** Jumlah halaman; dipakai untuk dialog rentang sebelum memproses. */
    public static int pageCount(Context context, Uri uri) throws IOException {
        File file = copyToCache(context, uri);
        ParcelFileDescriptor descriptor = null;
        PdfRenderer renderer = null;
        try {
            descriptor = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY);
            renderer = new PdfRenderer(descriptor);
            return renderer.getPageCount();
        } catch (IOException | SecurityException e) {
            throw new LockedPdfException(e);
        } finally {
            closeQuietly(renderer);
            closeQuietly(descriptor);
            //noinspection ResultOfMethodCallIgnored
            file.delete();
        }
    }

    private interface Progress {
        void onPage(int completed, int total);
    }

    private static final class Doc {
        final File file;
        final ParcelFileDescriptor descriptor;
        final PdfRenderer renderer;
        final int[] pages;

        Doc(File file, ParcelFileDescriptor descriptor, PdfRenderer renderer, int[] pages) {
            this.file = file;
            this.descriptor = descriptor;
            this.renderer = renderer;
            this.pages = pages;
        }
    }

    private static CompressionEngine.Result process(Context app, List<Uri> pdfs,
                                                    int[] selectedPages, JobOptions options,
                                                    Progress progress) throws IOException {
        if (pdfs == null || pdfs.isEmpty()) {
            throw new IOException("Tidak ada PDF");
        }

        List<Doc> docs = new ArrayList<>();
        try {
            int totalPages = 0;
            for (Uri uri : pdfs) {
                File file = copyToCache(app, uri);
                ParcelFileDescriptor descriptor = null;
                PdfRenderer renderer = null;
                try {
                    descriptor = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY);
                    renderer = new PdfRenderer(descriptor);
                } catch (IOException | SecurityException e) {
                    closeQuietly(renderer);
                    closeQuietly(descriptor);
                    //noinspection ResultOfMethodCallIgnored
                    file.delete();
                    throw new LockedPdfException(e);
                }
                int[] pages = sanitizePages(selectedPages, renderer.getPageCount());
                docs.add(new Doc(file, descriptor, renderer, pages));
                totalPages += pages.length;
            }

            if (totalPages == 0) {
                throw new IOException("Tidak ada halaman yang dipilih");
            }
            if (totalPages > MAX_PAGES) {
                throw new TooManyPagesException();
            }

            int targetBytes = options.targetBytes;
            int perPageBudget = targetBytes > 0
                    ? Math.max(5000, (int) ((targetBytes * 0.96d - 2500d) / totalPages) - 700)
                    : -1;
            String fileName = Fmt.pdfName(options.fileName, Fmt.newFileName("tipis-pdf"));

            byte[] pdf = null;
            for (int attempt = 0; attempt < 2; attempt++) {
                PdfBuilder builder = new PdfBuilder(options.pageMode, options.marginPt, fileName);
                int done = 0;
                for (Doc doc : docs) {
                    for (int pageIndex : doc.pages) {
                        Bitmap bitmap = render(doc.renderer, pageIndex, 1700);
                        bitmap = ImageFilters.apply(bitmap, options.filter);
                        try {
                            byte[] jpeg = perPageBudget > 0
                                    ? JpegCompressor.compressToBudget(bitmap, perPageBudget)
                                    : JpegCompressor.encode(bitmap, 85);
                            builder.addPage(jpeg, bitmap.getWidth(), bitmap.getHeight());
                        } finally {
                            bitmap.recycle();
                        }
                        progress.onPage(++done, totalPages);
                    }
                }
                pdf = builder.build();
                if (perPageBudget <= 0 || pdf.length <= targetBytes) {
                    break;
                }
                perPageBudget = Math.max(4500, (int) (perPageBudget * 0.82));
            }

            if (pdf == null) {
                throw new IOException("PDF kosong");
            }

            Uri outUri = PdfStore.save(app, pdf, fileName);
            String actualName = PdfStore.displayName(app, outUri, fileName);
            return new CompressionEngine.Result(outUri, actualName, pdf.length, totalPages, targetBytes);

        } finally {
            for (Doc doc : docs) {
                closeQuietly(doc.renderer);
                closeQuietly(doc.descriptor);
                //noinspection ResultOfMethodCallIgnored
                doc.file.delete();
            }
        }
    }

    private static int[] sanitizePages(int[] pages, int count) throws IOException {
        if (pages == null || pages.length == 0) {
            int[] all = new int[count];
            for (int i = 0; i < count; i++) {
                all[i] = i;
            }
            return all;
        }
        TreeSet<Integer> unique = new TreeSet<>();
        for (int page : pages) {
            if (page >= 0 && page < count) {
                unique.add(page);
            }
        }
        if (unique.isEmpty()) {
            throw new IOException("Halaman tidak valid");
        }
        int[] out = new int[unique.size()];
        int i = 0;
        for (Integer page : unique) {
            out[i++] = page;
        }
        return out;
    }

    private static Bitmap render(PdfRenderer renderer, int index, int maxSide) throws IOException {
        PdfRenderer.Page page = renderer.openPage(index);
        try {
            int sourceWidth = page.getWidth();
            int sourceHeight = page.getHeight();
            if (sourceWidth <= 0 || sourceHeight <= 0) {
                throw new IOException("Halaman kosong");
            }
            float scale = maxSide / (float) Math.max(sourceWidth, sourceHeight);
            int width = Math.max(1, Math.round(sourceWidth * scale));
            int height = Math.max(1, Math.round(sourceHeight * scale));
            Bitmap bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
            bitmap.eraseColor(Color.WHITE);
            page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY);
            return bitmap;
        } finally {
            page.close();
        }
    }

    private static File copyToCache(Context ctx, Uri uri) throws IOException {
        File dir = new File(ctx.getCacheDir(), "pdfimport");
        if (!dir.exists() && !dir.mkdirs()) {
            throw new IOException("Folder cache tidak bisa dibuat");
        }
        cleanup(dir);
        File out = File.createTempFile("doc-", ".pdf", dir);
        try (InputStream in = ctx.getContentResolver().openInputStream(uri);
             OutputStream os = new FileOutputStream(out)) {
            if (in == null) {
                throw new IOException("PDF tidak bisa dibaca");
            }
            byte[] buffer = new byte[64 * 1024];
            int read;
            while ((read = in.read(buffer)) > 0) {
                os.write(buffer, 0, read);
            }
        } catch (IOException e) {
            //noinspection ResultOfMethodCallIgnored
            out.delete();
            throw e;
        }
        if (out.length() == 0) {
            //noinspection ResultOfMethodCallIgnored
            out.delete();
            throw new IOException("File PDF kosong");
        }
        return out;
    }

    private static void cleanup(File dir) {
        File[] files = dir.listFiles();
        if (files == null) {
            return;
        }
        long cutoff = System.currentTimeMillis() - 60 * 60 * 1000L;
        for (File file : files) {
            if (file.lastModified() < cutoff) {
                //noinspection ResultOfMethodCallIgnored
                file.delete();
            }
        }
    }

    private static void closeQuietly(AutoCloseable closeable) {
        if (closeable == null) {
            return;
        }
        try {
            closeable.close();
        } catch (Exception ignored) {
            // tidak apa-apa
        }
    }

    private static String friendly(Context app, Throwable t) {
        if (t instanceof TooManyPagesException) {
            return app.getString(R.string.error_pdf_limit, MAX_PAGES);
        }
        if (t instanceof LockedPdfException) {
            return app.getString(R.string.error_pdf_locked);
        }
        if (t instanceof OutOfMemoryError) {
            return app.getString(R.string.error_storage);
        }
        if (t instanceof IOException) {
            String lower = t.getMessage() == null ? ""
                    : t.getMessage().toLowerCase(Locale.US);
            if (lower.contains("halaman")) {
                return app.getString(R.string.error_pdf_pages);
            }
            return app.getString(R.string.error_read);
        }
        return app.getString(R.string.error_generic);
    }
}
