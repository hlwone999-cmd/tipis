package id.tipis.app;

import android.app.Activity;
import android.content.ClipData;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Bundle;
import android.text.InputType;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.TreeSet;

import id.tipis.app.pdf.CompressionEngine;
import id.tipis.app.pdf.ImageFilters;
import id.tipis.app.pdf.JobOptions;
import id.tipis.app.pdf.PdfBuilder;
import id.tipis.app.pdf.PdfImportEngine;
import id.tipis.app.util.Fmt;
import id.tipis.app.util.InputDialog;

/** Kompres / gabung / pisah PDF yang sudah ada — tanpa upload. */
public final class PdfToolsActivity extends AppCompatActivity {

    private static final int DEFAULT_TARGET = 200 * 1024;
    private static final String PREFS = "tipis";
    private static final String KEY_TARGET = "target_bytes";
    private static final String KEY_FILTER = "filter_mode";

    private SharedPreferences prefs;
    private int targetBytes = DEFAULT_TARGET;
    private ImageFilters.Mode filterMode = ImageFilters.Mode.COLOR;
    private Chip chipCustom;
    private boolean syncingChips;

    private View overlay;
    private TextView tvProgress;

    private ActivityResultLauncher<Intent> compressPicker;
    private ActivityResultLauncher<Intent> mergePicker;
    private ActivityResultLauncher<Intent> splitPicker;
    private ActivityResultLauncher<Intent> editPicker;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_pdf_tools);

        prefs = getSharedPreferences(PREFS, MODE_PRIVATE);
        targetBytes = prefs.getInt(KEY_TARGET, DEFAULT_TARGET);
        filterMode = ImageFilters.fromKey(
                prefs.getString(KEY_FILTER, ImageFilters.Mode.COLOR.name()),
                ImageFilters.Mode.COLOR);

        overlay = findViewById(R.id.overlay);
        tvProgress = findViewById(R.id.tvProgress);
        chipCustom = findViewById(R.id.chipCustom);

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
        findViewById(R.id.cardCompress).setOnClickListener(v -> pickPdf(false, compressPicker));
        findViewById(R.id.cardMerge).setOnClickListener(v -> pickPdf(true, mergePicker));
        findViewById(R.id.cardSplit).setOnClickListener(v -> pickPdf(false, splitPicker));
        findViewById(R.id.cardEdit).setOnClickListener(v -> pickPdf(false, editPicker));

        registerPickers();
        setupChips();
    }

    private void registerPickers() {
        compressPicker = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(), result -> {
                    Uri uri = singleUri(result);
                    if (uri != null) {
                        startJob(Collections.singletonList(uri), null, "tipis-kompres");
                    }
                });

        mergePicker = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(), result -> {
                    List<Uri> uris = allUris(result);
                    if (uris.isEmpty()) {
                        return;
                    }
                    if (uris.size() < 2) {
                        toast(getString(R.string.toast_need_two_pdf));
                        return;
                    }
                    startJob(uris, null, "tipis-gabung");
                });

        splitPicker = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(), result -> {
                    Uri uri = singleUri(result);
                    if (uri != null) {
                        loadPageCount(uri);
                    }
                });

        editPicker = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(), result -> {
                    Uri uri = singleUri(result);
                    if (uri != null) {
                        Intent intent = new Intent(this, PdfEditorActivity.class);
                        intent.putExtra(PdfEditorActivity.EXTRA_URI, uri.toString());
                        startActivity(intent);
                    }
                });
    }

    private void setupChips() {
        chipCustom.setText(targetBytes > 0 && !isStandardTarget(targetBytes)
                ? Fmt.targetLabel(targetBytes) : getString(R.string.target_custom));
        checkTargetChip();

        ChipGroup chipTarget = findViewById(R.id.chipTarget);
        chipTarget.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (syncingChips || checkedIds.isEmpty()) {
                return;
            }
            int id = checkedIds.get(0);
            if (id == R.id.chipCustom) {
                showCustomTargetDialog();
                return;
            }
            if (id == R.id.chip100) {
                setTarget(100 * 1024);
            } else if (id == R.id.chip500) {
                setTarget(500 * 1024);
            } else if (id == R.id.chip1mb) {
                setTarget(1024 * 1024);
            } else if (id == R.id.chipFree) {
                setTarget(0);
            } else {
                setTarget(DEFAULT_TARGET);
            }
        });

        checkFilterChip();
        ChipGroup chipFilter = findViewById(R.id.chipFilter);
        chipFilter.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (checkedIds.isEmpty()) {
                return;
            }
            int id = checkedIds.get(0);
            if (id == R.id.chipGray) {
                filterMode = ImageFilters.Mode.GRAY;
            } else if (id == R.id.chipBw) {
                filterMode = ImageFilters.Mode.BW;
            } else if (id == R.id.chipEnhance) {
                filterMode = ImageFilters.Mode.ENHANCE;
            } else {
                filterMode = ImageFilters.Mode.COLOR;
            }
            prefs.edit().putString(KEY_FILTER, filterMode.name()).apply();
        });
    }

    private boolean isStandardTarget(int value) {
        return value == 0 || value == 100 * 1024 || value == 200 * 1024
                || value == 500 * 1024 || value == 1024 * 1024;
    }

    private void checkTargetChip() {
        syncingChips = true;
        int id = -1;
        if (targetBytes == 100 * 1024) {
            id = R.id.chip100;
        } else if (targetBytes == 200 * 1024) {
            id = R.id.chip200;
        } else if (targetBytes == 500 * 1024) {
            id = R.id.chip500;
        } else if (targetBytes == 1024 * 1024) {
            id = R.id.chip1mb;
        } else if (targetBytes <= 0) {
            id = R.id.chipFree;
        }
        if (id != -1) {
            ((Chip) findViewById(id)).setChecked(true);
            chipCustom.setText(R.string.target_custom);
        } else {
            chipCustom.setText(Fmt.targetLabel(targetBytes));
            chipCustom.setChecked(true);
        }
        syncingChips = false;
    }

    private void checkFilterChip() {
        int id;
        switch (filterMode) {
            case GRAY:
                id = R.id.chipGray;
                break;
            case BW:
                id = R.id.chipBw;
                break;
            case ENHANCE:
                id = R.id.chipEnhance;
                break;
            default:
                id = R.id.chipColor;
                break;
        }
        ((Chip) findViewById(id)).setChecked(true);
    }

    private void setTarget(int value) {
        targetBytes = value;
        prefs.edit().putInt(KEY_TARGET, value).apply();
        chipCustom.setText(getString(R.string.target_custom));
    }

    private void showCustomTargetDialog() {
        int currentKb = targetBytes > 0 ? targetBytes / 1024 : 200;
        InputDialog.show(this,
                getString(R.string.target_custom_title),
                getString(R.string.target_custom_hint),
                String.valueOf(currentKb),
                getString(R.string.target_custom_helper),
                InputType.TYPE_CLASS_NUMBER,
                value -> {
                    if (value.isEmpty()) {
                        return getString(R.string.target_custom_error_number);
                    }
                    try {
                        int kb = Integer.parseInt(value);
                        if (kb < 20) {
                            return getString(R.string.target_custom_error_min);
                        }
                        if (kb > 102400) {
                            return getString(R.string.target_custom_error_max);
                        }
                        return null;
                    } catch (NumberFormatException e) {
                        return getString(R.string.target_custom_error_number);
                    }
                },
                this::checkTargetChip,
                value -> {
                    targetBytes = Integer.parseInt(value) * 1024;
                    prefs.edit().putInt(KEY_TARGET, targetBytes).apply();
                    syncingChips = true;
                    chipCustom.setText(Fmt.targetLabel(targetBytes));
                    chipCustom.setChecked(true);
                    syncingChips = false;
                });
    }

    private void pickPdf(boolean multiple, ActivityResultLauncher<Intent> launcher) {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("application/pdf");
        if (multiple) {
            intent.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true);
        }
        try {
            launcher.launch(intent);
        } catch (Exception e) {
            toast(getString(R.string.tool_pick_failed));
        }
    }

    @Nullable
    private Uri singleUri(androidx.activity.result.ActivityResult result) {
        if (result.getResultCode() != Activity.RESULT_OK) {
            return null;
        }
        Intent data = result.getData();
        if (data == null) {
            return null;
        }
        if (data.getData() != null) {
            return data.getData();
        }
        ClipData clip = data.getClipData();
        if (clip != null && clip.getItemCount() > 0) {
            return clip.getItemAt(0).getUri();
        }
        return null;
    }

    private List<Uri> allUris(androidx.activity.result.ActivityResult result) {
        List<Uri> uris = new ArrayList<>();
        if (result.getResultCode() != Activity.RESULT_OK) {
            return uris;
        }
        Intent data = result.getData();
        if (data == null) {
            return uris;
        }
        ClipData clip = data.getClipData();
        if (clip != null) {
            for (int i = 0; i < clip.getItemCount(); i++) {
                Uri uri = clip.getItemAt(i).getUri();
                if (uri != null) {
                    uris.add(uri);
                }
            }
        } else if (data.getData() != null) {
            uris.add(data.getData());
        }
        return uris;
    }

    private void loadPageCount(Uri uri) {
        overlay.setVisibility(View.VISIBLE);
        tvProgress.setText(R.string.progress_preparing);
        final android.content.Context app = getApplicationContext();
        new Thread(() -> {
            try {
                int count = PdfImportEngine.pageCount(app, uri);
                runOnUiThread(() -> {
                    if (isFinishing() || isDestroyed()) {
                        return;
                    }
                    overlay.setVisibility(View.GONE);
                    showSplitDialog(uri, count);
                });
            } catch (Exception e) {
                runOnUiThread(() -> {
                    if (isFinishing() || isDestroyed()) {
                        return;
                    }
                    overlay.setVisibility(View.GONE);
                    toast(getString(R.string.error_pdf_locked));
                });
            }
        }).start();
    }

    private void showSplitDialog(Uri uri, int count) {
        if (count <= 0) {
            toast(getString(R.string.error_pdf_pages));
            return;
        }
        InputDialog.show(this,
                getString(R.string.split_title),
                getString(R.string.split_hint),
                "1-" + count,
                getString(R.string.split_helper, count),
                InputType.TYPE_CLASS_TEXT,
                value -> {
                    try {
                        parsePages(value, count);
                        return null;
                    } catch (IllegalArgumentException e) {
                        return e.getMessage();
                    }
                },
                value -> startJob(Collections.singletonList(uri),
                        parsePages(value, count), "tipis-pisah"));
    }

    private int[] parsePages(String raw, int count) {
        TreeSet<Integer> pages = new TreeSet<>();
        String[] parts = raw.split(",");
        boolean any = false;

        for (String part : parts) {
            String token = part.trim();
            if (token.isEmpty()) {
                continue;
            }
            any = true;
            if (token.contains("-")) {
                String[] bounds = token.split("-");
                if (bounds.length != 2) {
                    throw new IllegalArgumentException(getString(R.string.split_error_format));
                }
                int start;
                int end;
                try {
                    start = Integer.parseInt(bounds[0].trim());
                    end = Integer.parseInt(bounds[1].trim());
                } catch (NumberFormatException e) {
                    throw new IllegalArgumentException(getString(R.string.split_error_format));
                }
                if (start > end) {
                    int swap = start;
                    start = end;
                    end = swap;
                }
                if (start < 1 || end > count) {
                    throw new IllegalArgumentException(getString(R.string.split_error_range, count));
                }
                for (int i = start; i <= end; i++) {
                    pages.add(i - 1);
                }
            } else {
                int page;
                try {
                    page = Integer.parseInt(token);
                } catch (NumberFormatException e) {
                    throw new IllegalArgumentException(getString(R.string.split_error_format));
                }
                if (page < 1 || page > count) {
                    throw new IllegalArgumentException(getString(R.string.split_error_range, count));
                }
                pages.add(page - 1);
            }
        }

        if (!any) {
            throw new IllegalArgumentException(getString(R.string.split_error_empty));
        }
        if (pages.isEmpty()) {
            throw new IllegalArgumentException(getString(R.string.split_error_pages));
        }
        int[] out = new int[pages.size()];
        int index = 0;
        for (Integer page : pages) {
            out[index++] = page;
        }
        return out;
    }

    private void startJob(List<Uri> pdfs, int[] pages, String prefix) {
        JobOptions options = new JobOptions(targetBytes, PdfBuilder.PageMode.AUTO, 0f,
                filterMode, Fmt.newFileName(prefix));
        overlay.setVisibility(View.VISIBLE);
        tvProgress.setText(R.string.progress_preparing);

        PdfImportEngine.run(this, pdfs, pages, options, new CompressionEngine.Callback() {
            @Override
            public void onProgress(int completed, int total) {
                if (isFinishing() || isDestroyed()) {
                    return;
                }
                tvProgress.setText(getString(R.string.progress_pdf, completed, total));
            }

            @Override
            public void onSuccess(CompressionEngine.Result result) {
                if (isFinishing() || isDestroyed()) {
                    return;
                }
                overlay.setVisibility(View.GONE);
                Intent intent = new Intent(PdfToolsActivity.this, ResultActivity.class);
                intent.putExtra(ResultActivity.EXTRA_URI, result.uri.toString());
                intent.putExtra(ResultActivity.EXTRA_NAME, result.name);
                intent.putExtra(ResultActivity.EXTRA_SIZE, result.sizeBytes);
                intent.putExtra(ResultActivity.EXTRA_PAGES, result.pages);
                intent.putExtra(ResultActivity.EXTRA_TARGET, result.targetBytes);
                startActivity(intent);
            }

            @Override
            public void onError(String message) {
                if (isFinishing() || isDestroyed()) {
                    return;
                }
                overlay.setVisibility(View.GONE);
                new MaterialAlertDialogBuilder(PdfToolsActivity.this)
                        .setTitle(R.string.toast_generic_fail)
                        .setMessage(message)
                        .setPositiveButton(R.string.about_ok, null)
                        .show();
            }
        });
    }

    private void toast(String message) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
    }

    @Override
    public void onBackPressed() {
        if (overlay.getVisibility() == View.VISIBLE) {
            return;
        }
        super.onBackPressed();
    }
}
