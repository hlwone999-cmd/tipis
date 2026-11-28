package id.tipis.app;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.pdf.PdfRenderer;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.ParcelFileDescriptor;
import android.text.InputType;
import android.view.View;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import id.tipis.app.data.PdfStore;
import id.tipis.app.editor.EditMark;
import id.tipis.app.editor.OcrText;
import id.tipis.app.editor.PdfEditView;
import id.tipis.app.pdf.JpegCompressor;
import id.tipis.app.pdf.PdfBuilder;
import id.tipis.app.util.BitmapLoader;
import id.tipis.app.util.Fmt;
import id.tipis.app.util.InputDialog;

/** Editor anotasi PDF: teks, sorot, tutup, gambar/TTD, undo, simpan. */
public final class PdfEditorActivity extends AppCompatActivity {

    public static final String EXTRA_URI = "extra_edit_uri";
    private static final int DISPLAY_SIDE = 1400;
    private static final int EXPORT_SIDE = 1800;

    private final ExecutorService io = Executors.newSingleThreadExecutor();
    private final Handler main = new Handler(Looper.getMainLooper());
    private final List<List<EditMark>> pageMarks = new ArrayList<>();
    private final List<List<OcrText.Line>> ocrLines = new ArrayList<>();
    private final List<Boolean> ocrRunning = new ArrayList<>();

    private boolean hasPendingTap;
    private float pendingTapX;
    private float pendingTapY;
    private int pendingTapPage = -1;

    private Uri sourceUri;
    private File cacheFile;
    private ParcelFileDescriptor descriptor;
    private PdfRenderer renderer;
    private int pageCount;
    private int currentPage;
    private boolean loading;
    private boolean exporting;
    private volatile boolean destroyed;
    private Bitmap currentBitmap;

    private PdfEditView editView;
    private TextView tvPage;
    private TextView tvProgress;
    private View overlay;
    private ImageButton btnPrev;
    private ImageButton btnNext;
    private View btnSave;
    private Chip chipText;

    private ActivityResultLauncher<Intent> imagePicker;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_pdf_editor);

        sourceUri = getIntent().getStringExtra(EXTRA_URI) != null
                ? Uri.parse(getIntent().getStringExtra(EXTRA_URI)) : null;
        if (sourceUri == null) {
            finish();
            return;
        }

        bindViews();
        setupPickers();
        setupTools();

        overlay.setVisibility(View.VISIBLE);
        tvProgress.setText(R.string.editor_loading);
        io.execute(this::openSource);
    }

    private void bindViews() {
        editView = findViewById(R.id.editView);
        tvPage = findViewById(R.id.tvPage);
        tvProgress = findViewById(R.id.tvProgress);
        overlay = findViewById(R.id.overlay);
        btnPrev = findViewById(R.id.btnPrev);
        btnNext = findViewById(R.id.btnNext);
        btnSave = findViewById(R.id.btnSave);
        chipText = findViewById(R.id.chipEditorText);

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
        btnPrev.setOnClickListener(v -> movePage(-1));
        btnNext.setOnClickListener(v -> movePage(1));
        findViewById(R.id.btnUndo).setOnClickListener(v -> editView.undo());
        btnSave.setOnClickListener(v -> savePdf());

        editView.setListener(new PdfEditView.Listener() {
            @Override
            public void onTextTap(float x, float y, int editingIndex) {
                handleTextTap(x, y, editingIndex);
            }

            @Override
            public void onReplaceTap(float x1, float y1, float x2, float y2) {
                showReplaceDialog(x1, y1, x2, y2);
            }

            @Override
            public void onImagePlaced() {
                toast(getString(R.string.editor_image_placed));
                chipText.setChecked(true);
            }
        });
    }

    private void setupPickers() {
        imagePicker = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(), result -> {
                    Uri uri = null;
                    if (result.getResultCode() == Activity.RESULT_OK && result.getData() != null) {
                        uri = result.getData().getData();
                    }
                    if (uri == null) {
                        chipText.setChecked(true);
                        return;
                    }
                    final Uri imageUri = uri;
                    io.execute(() -> {
                        Bitmap bitmap = null;
                        try {
                            bitmap = BitmapLoader.load(getApplicationContext(), imageUri, 900);
                        } catch (Exception ignored) {
                            // ditangani di bawah
                        }
                        final Bitmap loaded = bitmap;
                        main.post(() -> {
                            if (destroyed) {
                                if (loaded != null) {
                                    loaded.recycle();
                                }
                                return;
                            }
                            if (loaded == null) {
                                toast(getString(R.string.editor_image_error));
                                chipText.setChecked(true);
                                return;
                            }
                            editView.setPendingImage(loaded);
                            toast(getString(R.string.editor_image_hint));
                        });
                    });
                });
    }

    private void setupTools() {
        ChipGroup tools = findViewById(R.id.chipTools);
        tools.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (checkedIds.isEmpty()) {
                return;
            }
            int id = checkedIds.get(0);
            if (id == R.id.chipEditorHighlight) {
                editView.setTool(PdfEditView.TOOL_HIGHLIGHT);
            } else if (id == R.id.chipEditorWhite) {
                editView.setTool(PdfEditView.TOOL_WHITE);
            } else if (id == R.id.chipEditorReplace) {
                editView.setTool(PdfEditView.TOOL_REPLACE);
                toast(getString(R.string.editor_replace_hint));
            } else if (id == R.id.chipEditorImage) {
                editView.setTool(PdfEditView.TOOL_IMAGE);
                pickImage();
            } else if (id == R.id.chipEditorErase) {
                editView.setTool(PdfEditView.TOOL_ERASE);
            } else {
                editView.setTool(PdfEditView.TOOL_TEXT);
            }
        });
    }

    private void pickImage() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("image/*");
        try {
            imagePicker.launch(intent);
        } catch (Exception e) {
            toast(getString(R.string.editor_image_error));
            chipText.setChecked(true);
        }
    }

    private void showTextDialog(float x, float y, int editingIndex, OcrText.Line ocrLine) {
        boolean editing = editingIndex >= 0 || ocrLine != null;
        String initial = ocrLine != null ? ocrLine.text
                : editingIndex >= 0 ? editView.textAt(editingIndex) : "";
        InputDialog.show(this,
                getString(editing ? R.string.editor_edit_text_title : R.string.editor_text_title),
                getString(R.string.editor_text_hint),
                initial,
                getString(R.string.editor_text_helper),
                InputType.TYPE_CLASS_TEXT,
                value -> value.trim().isEmpty()
                        ? getString(R.string.editor_text_empty) : null,
                value -> {
                    if (ocrLine != null) {
                        editView.addReplacement(ocrLine.x1, ocrLine.y1, ocrLine.x2, ocrLine.y2, value);
                    } else if (editingIndex >= 0) {
                        editView.replaceTextAt(editingIndex, value);
                    } else {
                        editView.addText(x, y, value);
                    }
                });
    }

    /** Ketuk teks: prioritaskan anotasi sendiri, lalu baris hasil OCR. */
    private void handleTextTap(float x, float y, int editingIndex) {
        if (editingIndex >= 0) {
            showTextDialog(x, y, editingIndex, null);
            return;
        }
        if (currentPage < 0 || currentPage >= ocrLines.size()) {
            showTextDialog(x, y, -1, null);
            return;
        }
        List<OcrText.Line> lines = ocrLines.get(currentPage);
        if (lines.isEmpty() && ocrRunning.get(currentPage)) {
            hasPendingTap = true;
            pendingTapX = x;
            pendingTapY = y;
            pendingTapPage = currentPage;
            toast(getString(R.string.editor_ocr_wait));
            return;
        }
        OcrText.Line hit = findLine(lines, x, y);
        showTextDialog(x, y, -1, hit);
    }

    private OcrText.Line findLine(List<OcrText.Line> lines, float x, float y) {
        OcrText.Line best = null;
        float bestDistance = Float.MAX_VALUE;
        for (OcrText.Line line : lines) {
            float pad = 0.012f;
            if (x >= line.x1 - pad && x <= line.x2 + pad
                    && y >= line.y1 - pad && y <= line.y2 + pad) {
                float cx = (line.x1 + line.x2) / 2f;
                float cy = (line.y1 + line.y2) / 2f;
                float distance = (x - cx) * (x - cx) + (y - cy) * (y - cy);
                if (distance < bestDistance) {
                    bestDistance = distance;
                    best = line;
                }
            }
        }
        return best;
    }

    private void startOcr(int index, Bitmap pageBitmap) {
        if (index < 0 || index >= ocrLines.size() || ocrRunning.get(index)) {
            return;
        }
        Bitmap copy;
        try {
            copy = pageBitmap.copy(Bitmap.Config.ARGB_8888, false);
        } catch (Throwable t) {
            copy = null;
        }
        if (copy == null) {
            return;
        }
        ocrRunning.set(index, true);
        OcrText.recognize(copy, lines -> {
            if (index < ocrLines.size() && index < ocrRunning.size()) {
                ocrRunning.set(index, false);
                ocrLines.set(index, lines);
            }
            if (destroyed) {
                return;
            }
            if (hasPendingTap && pendingTapPage == index && currentPage == index) {
                hasPendingTap = false;
                handleTextTap(pendingTapX, pendingTapY, -1);
            }
        });
    }

    private void showReplaceDialog(float x1, float y1, float x2, float y2) {
        InputDialog.show(this,
                getString(R.string.editor_replace_title),
                getString(R.string.editor_replace_hint),
                "",
                getString(R.string.editor_replace_helper),
                InputType.TYPE_CLASS_TEXT,
                value -> value.trim().isEmpty()
                        ? getString(R.string.editor_text_empty) : null,
                value -> editView.addReplacement(x1, y1, x2, y2, value));
    }

    private void openSource() {
        File dir = new File(getCacheDir(), "editor");
        if (!dir.exists() && !dir.mkdirs()) {
            main.post(this::failOpen);
            return;
        }
        cacheFile = new File(dir, "source.pdf");
        try (InputStream in = getContentResolver().openInputStream(sourceUri);
             OutputStream out = new FileOutputStream(cacheFile)) {
            if (in == null) {
                throw new IOException("stream");
            }
            byte[] buffer = new byte[64 * 1024];
            int read;
            while ((read = in.read(buffer)) > 0) {
                out.write(buffer, 0, read);
            }
            descriptor = ParcelFileDescriptor.open(cacheFile, ParcelFileDescriptor.MODE_READ_ONLY);
            renderer = new PdfRenderer(descriptor);
            pageCount = renderer.getPageCount();
            if (pageCount <= 0) {
                throw new IOException("kosong");
            }
        } catch (Throwable t) {
            main.post(this::failOpen);
            return;
        }

        if (pageCount <= 0) {
            main.post(() -> {
                overlay.setVisibility(View.GONE);
                toast(getString(R.string.editor_open_error));
                finish();
            });
            return;
        }

        main.post(() -> {
            if (destroyed) {
                return;
            }
            for (int i = 0; i < pageCount; i++) {
                pageMarks.add(new ArrayList<>());
                ocrLines.add(new ArrayList<>());
                ocrRunning.add(false);
            }
            currentPage = 0;
            overlay.setVisibility(View.GONE);
            btnSave.setEnabled(true);
            loadPage(0);
        });
    }

    private void failOpen() {
        if (destroyed) {
            return;
        }
        overlay.setVisibility(View.GONE);
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.toast_generic_fail)
                .setMessage(R.string.editor_open_error)
                .setPositiveButton(R.string.about_ok, (dialog, which) -> finish())
                .setCancelable(false)
                .show();
    }

    private void movePage(int delta) {
        if (loading || exporting) {
            return;
        }
        int target = currentPage + delta;
        if (target < 0 || target >= pageCount) {
            return;
        }
        currentPage = target;
        loadPage(target);
    }

    private void loadPage(int index) {
        if (renderer == null || loading || exporting) {
            return;
        }
        loading = true;
        updateNav();
        final int requested = index;
        io.execute(() -> {
            Bitmap bitmap;
            try {
                bitmap = renderPage(requested, DISPLAY_SIDE);
            } catch (Throwable t) {
                main.post(() -> {
                    loading = false;
                    updateNav();
                    toast(getString(R.string.editor_open_error));
                });
                return;
            }
            main.post(() -> {
                loading = false;
                updateNav();
                if (destroyed || isFinishing()) {
                    bitmap.recycle();
                    return;
                }
                if (requested != currentPage) {
                    bitmap.recycle();
                    return;
                }
                if (currentBitmap != null && !currentBitmap.isRecycled()) {
                    currentBitmap.recycle();
                }
                currentBitmap = bitmap;
                editView.setPage(bitmap, pageMarks.get(requested));
                tvPage.setText(getString(R.string.editor_page, requested + 1, pageCount));
                startOcr(requested, bitmap);
            });
        });
    }

    private void updateNav() {
        btnPrev.setEnabled(!loading && !exporting && currentPage > 0);
        btnNext.setEnabled(!loading && !exporting && currentPage < pageCount - 1);
        btnPrev.setAlpha(btnPrev.isEnabled() ? 1f : 0.25f);
        btnNext.setAlpha(btnNext.isEnabled() ? 1f : 0.25f);
    }

    private Bitmap renderPage(int index, int maxSide) throws IOException {
        PdfRenderer.Page page = renderer.openPage(index);
        try {
            int sourceWidth = page.getWidth();
            int sourceHeight = page.getHeight();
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

    private void savePdf() {
        if (renderer == null || exporting || loading) {
            return;
        }
        exporting = true;
        updateNav();
        overlay.setVisibility(View.VISIBLE);
        tvProgress.setText(R.string.editor_exporting);
        btnSave.setEnabled(false);

        final String fileName = Fmt.newFileName("tipis-edit");
        io.execute(() -> {
            try {
                PdfBuilder builder = new PdfBuilder(PdfBuilder.PageMode.AUTO, 0f, fileName);
                for (int i = 0; i < pageCount; i++) {
                    Bitmap bitmap = renderPage(i, EXPORT_SIDE);
                    drawMarks(bitmap, pageMarks.get(i));
                    byte[] jpeg = JpegCompressor.encode(bitmap, 84);
                    builder.addPage(jpeg, bitmap.getWidth(), bitmap.getHeight());
                    bitmap.recycle();
                    final int done = i + 1;
                    main.post(() -> {
                        if (!destroyed) {
                            tvProgress.setText(getString(R.string.progress_pdf, done, pageCount));
                        }
                    });
                }
                byte[] pdf = builder.build();
                Uri uri = PdfStore.save(getApplicationContext(), pdf, fileName);
                String actualName = PdfStore.displayName(getApplicationContext(), uri, fileName);
                main.post(() -> {
                    if (destroyed) {
                        return;
                    }
                    overlay.setVisibility(View.GONE);
                    exporting = false;
                    Intent intent = new Intent(this, ResultActivity.class);
                    intent.putExtra(ResultActivity.EXTRA_URI, uri.toString());
                    intent.putExtra(ResultActivity.EXTRA_NAME, actualName);
                    intent.putExtra(ResultActivity.EXTRA_SIZE, (long) pdf.length);
                    intent.putExtra(ResultActivity.EXTRA_PAGES, pageCount);
                    intent.putExtra(ResultActivity.EXTRA_TARGET, 0);
                    startActivity(intent);
                    finish();
                });
            } catch (Throwable t) {
                main.post(() -> {
                    if (destroyed) {
                        return;
                    }
                    overlay.setVisibility(View.GONE);
                    exporting = false;
                    btnSave.setEnabled(true);
                    updateNav();
                    new MaterialAlertDialogBuilder(this)
                            .setTitle(R.string.toast_generic_fail)
                            .setMessage(R.string.error_storage)
                            .setPositiveButton(R.string.about_ok, null)
                            .show();
                });
            }
        });
    }

    static void drawMarks(Bitmap bitmap, List<EditMark> marks) {
        if (marks == null || marks.isEmpty()) {
            return;
        }
        Canvas canvas = new Canvas(bitmap);
        float width = bitmap.getWidth();
        float height = bitmap.getHeight();
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        Paint bitmapPaint = new Paint(Paint.FILTER_BITMAP_FLAG | Paint.ANTI_ALIAS_FLAG);
        canvas.save();
        canvas.clipRect(0f, 0f, width, height);

        for (EditMark mark : marks) {
            RectF rect = new RectF(mark.x1 * width, mark.y1 * height,
                    mark.x2 * width, mark.y2 * height);
            switch (mark.type) {
                case EditMark.TEXT: {
                    String[] lines = mark.text == null
                            ? new String[]{""} : mark.text.split("\n", -1);
                    int longest = 1;
                    for (String line : lines) {
                        longest = Math.max(longest, line.length());
                    }
                    float textSize;
                    if (mark.fitBox) {
                        textSize = Math.min(
                                rect.width() / Math.max(1f, longest * 0.58f),
                                rect.height() / Math.max(1f, lines.length * 1.28f));
                    } else {
                        textSize = mark.textSize * width;
                    }
                    textSize = Math.max(6f, textSize);

                    paint.setColor(Color.WHITE);
                    canvas.drawRect(rect, paint);
                    paint.setColor(Color.BLACK);
                    paint.setTextSize(textSize);
                    paint.setTypeface(Typeface.create("sans-serif", Typeface.NORMAL));

                    int save = canvas.save();
                    canvas.clipRect(rect);
                    float lineHeight = textSize * 1.28f;
                    float baseline = rect.top + textSize;
                    for (String line : lines) {
                        canvas.drawText(line, rect.left + textSize * 0.15f, baseline, paint);
                        baseline += lineHeight;
                    }
                    canvas.restoreToCount(save);
                    break;
                }
                case EditMark.HIGHLIGHT:
                    paint.setColor(0x66FFEB3B);
                    canvas.drawRect(rect, paint);
                    break;
                case EditMark.WHITE:
                    paint.setColor(Color.WHITE);
                    canvas.drawRect(rect, paint);
                    break;
                case EditMark.IMAGE:
                    if (mark.bitmap != null && !mark.bitmap.isRecycled()) {
                        canvas.drawBitmap(mark.bitmap, null, rect, bitmapPaint);
                    }
                    break;
                default:
                    break;
            }
        }
        canvas.restore();
    }

    private void toast(String message) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
    }

    @Override
    public void onBackPressed() {
        if (exporting) {
            return;
        }
        super.onBackPressed();
    }

    @Override
    protected void onDestroy() {
        destroyed = true;
        if (currentBitmap != null && !currentBitmap.isRecycled()) {
            currentBitmap.recycle();
        }
        io.execute(() -> {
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
            if (cacheFile != null) {
                //noinspection ResultOfMethodCallIgnored
                cacheFile.delete();
            }
        });
        io.shutdown();
        super.onDestroy();
    }
}
