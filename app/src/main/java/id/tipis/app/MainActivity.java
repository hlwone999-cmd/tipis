package id.tipis.app;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.ClipData;
import android.content.Intent;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.provider.OpenableColumns;
import android.text.InputType;
import android.util.Log;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.FileProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

import id.tipis.app.model.PhotoItem;
import id.tipis.app.pdf.CompressionEngine;
import id.tipis.app.pdf.ImageFilters;
import id.tipis.app.pdf.JobOptions;
import id.tipis.app.pdf.PdfBuilder;
import id.tipis.app.ui.PhotoAdapter;
import id.tipis.app.util.Fmt;
import id.tipis.app.util.InputDialog;

public final class MainActivity extends AppCompatActivity implements PhotoAdapter.Listener {

    private static final String TAG = "MainActivity";
    private static final int MAX_PHOTOS = 10;
    private static final int DEFAULT_TARGET = 200 * 1024;

    private static final String PREFS = "tipis";
    private static final String KEY_TARGET = "target_bytes";
    private static final String KEY_PAGE_MODE = "page_mode";
    private static final String KEY_MARGIN = "margin_pt";
    private static final String KEY_FILTER = "filter_mode";
    private static final String KEY_FILENAME = "file_name";

    private static final String STATE_URIS = "state_uris";
    private static final String STATE_NAMES = "state_names";
    private static final String STATE_SIZES = "state_sizes";
    private static final String STATE_ROTATIONS = "state_rotations";
    private static final String STATE_CAM_URI = "state_cam_uri";
    private static final String STATE_CAM_PATH = "state_cam_path";

    private final List<PhotoItem> photos = new ArrayList<>();

    private SharedPreferences prefs;
    private int targetBytes = DEFAULT_TARGET;
    private PdfBuilder.PageMode pageMode = PdfBuilder.PageMode.A4;
    private float marginPt = 24f;
    private ImageFilters.Mode filterMode = ImageFilters.Mode.COLOR;
    @Nullable
    private String customFileName;

    private RecyclerView rvPhotos;
    private View emptyState;
    private TextView tvSummary;
    private TextView tvFileName;
    private TextView tvProgress;
    private View overlay;
    private MaterialButton btnCreate;
    private Chip chipCustom;
    private boolean syncingChips;
    private View settingsContent;
    private ImageView imgSettingsChevron;
    private TextView tvSettingsSummary;

    private PhotoAdapter adapter;

    private File pendingCameraFile;
    private Uri pendingCameraUri;

    private ActivityResultLauncher<Intent> pickLauncher;
    private ActivityResultLauncher<Intent> cameraLauncher;
    private ActivityResultLauncher<Intent> resultLauncher;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        prefs = getSharedPreferences(PREFS, MODE_PRIVATE);
        targetBytes = prefs.getInt(KEY_TARGET, DEFAULT_TARGET);
        pageMode = PdfBuilder.PageMode.fromKey(
                prefs.getString(KEY_PAGE_MODE, PdfBuilder.PageMode.A4.name()),
                PdfBuilder.PageMode.A4);
        marginPt = prefs.getFloat(KEY_MARGIN, 24f);
        filterMode = ImageFilters.fromKey(
                prefs.getString(KEY_FILTER, ImageFilters.Mode.COLOR.name()),
                ImageFilters.Mode.COLOR);
        customFileName = prefs.getString(KEY_FILENAME, null);

        bindViews();
        registerLaunchers();
        restoreState(savedInstanceState);
        setupPickers();
        setupList();

        if (savedInstanceState != null) {
            restoreCameraState(savedInstanceState);
        }
        updateUi();
        Nav.setup(this, R.id.navPhoto);
    }

    private void bindViews() {
        rvPhotos = findViewById(R.id.rvPhotos);
        emptyState = findViewById(R.id.emptyState);
        tvSummary = findViewById(R.id.tvSummary);
        tvFileName = findViewById(R.id.tvFileName);
        tvProgress = findViewById(R.id.tvProgress);
        overlay = findViewById(R.id.overlay);
        btnCreate = findViewById(R.id.btnCreate);
        chipCustom = findViewById(R.id.chipCustom);

        findViewById(R.id.btnAdd).setOnClickListener(v -> openGallery());
        findViewById(R.id.btnCamera).setOnClickListener(v -> takePhoto());
        findViewById(R.id.btnInfo).setOnClickListener(v -> showPrivacyDialog());
        findViewById(R.id.btnFileName).setOnClickListener(v -> showFileNameDialog());
        emptyState.setOnClickListener(v -> openGallery());

        settingsContent = findViewById(R.id.settingsContent);
        imgSettingsChevron = findViewById(R.id.imgSettingsChevron);
        tvSettingsSummary = findViewById(R.id.tvSettingsSummary);
        findViewById(R.id.settingsHeader).setOnClickListener(v -> toggleSettings());

        btnCreate.setOnClickListener(v -> createPdf());
    }

    private void registerLaunchers() {
        pickLauncher = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(), result -> {
                    if (result.getResultCode() != Activity.RESULT_OK) {
                        return;
                    }
                    Intent data = result.getData();
                    if (data == null) {
                        return;
                    }
                    List<Uri> uris = new ArrayList<>();
                    ClipData clip = data.getClipData();
                    if (clip != null) {
                        for (int i = 0; i < clip.getItemCount(); i++) {
                            uris.add(clip.getItemAt(i).getUri());
                        }
                    } else if (data.getData() != null) {
                        uris.add(data.getData());
                    }
                    addUris(uris);
                });

        cameraLauncher = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(), result -> {
                    File file = pendingCameraFile;
                    Uri uri = pendingCameraUri;
                    pendingCameraFile = null;
                    pendingCameraUri = null;

                    if (file == null || !file.exists() || file.length() == 0) {
                        if (file != null) {
                            //noinspection ResultOfMethodCallIgnored
                            file.delete();
                        }
                        return;
                    }
                    if (result.getResultCode() == Activity.RESULT_OK && uri != null) {
                        List<Uri> one = new ArrayList<>();
                        one.add(uri);
                        addUris(one);
                    } else {
                        //noinspection ResultOfMethodCallIgnored
                        file.delete();
                    }
                });

        resultLauncher = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(), result -> {
                    if (result.getResultCode() == Activity.RESULT_OK) {
                        photos.clear();
                        updateUi();
                    }
                });
    }

    private void restoreState(@Nullable Bundle state) {
        if (state == null) {
            return;
        }
        String[] uris = state.getStringArray(STATE_URIS);
        String[] names = state.getStringArray(STATE_NAMES);
        long[] sizes = state.getLongArray(STATE_SIZES);
        int[] rotations = state.getIntArray(STATE_ROTATIONS);
        if (uris == null) {
            return;
        }
        for (int i = 0; i < uris.length; i++) {
            String name = names != null && i < names.length ? names[i] : null;
            long size = sizes != null && i < sizes.length ? sizes[i] : 0L;
            int rotation = rotations != null && i < rotations.length ? rotations[i] : 0;
            photos.add(new PhotoItem(Uri.parse(uris[i]), name, size, rotation));
        }
    }

    private void restoreCameraState(@NonNull Bundle state) {
        String path = state.getString(STATE_CAM_PATH);
        String uri = state.getString(STATE_CAM_URI);
        if (path != null) {
            pendingCameraFile = new File(path);
        }
        if (uri != null) {
            pendingCameraUri = Uri.parse(uri);
        }
    }

    private void setupPickers() {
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

        checkPageChip();
        ChipGroup chipPage = findViewById(R.id.chipPage);
        chipPage.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (checkedIds.isEmpty()) {
                return;
            }
            int id = checkedIds.get(0);
            if (id == R.id.chipAuto) {
                pageMode = PdfBuilder.PageMode.AUTO;
            } else if (id == R.id.chipF4) {
                pageMode = PdfBuilder.PageMode.F4;
            } else if (id == R.id.chipLetter) {
                pageMode = PdfBuilder.PageMode.LETTER;
            } else if (id == R.id.chipLegal) {
                pageMode = PdfBuilder.PageMode.LEGAL;
            } else {
                pageMode = PdfBuilder.PageMode.A4;
            }
            prefs.edit().putString(KEY_PAGE_MODE, pageMode.name()).apply();
            updateSettingsSummary();
        });

        checkMarginChip();
        ChipGroup chipMargin = findViewById(R.id.chipMargin);
        chipMargin.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (checkedIds.isEmpty()) {
                return;
            }
            int id = checkedIds.get(0);
            marginPt = id == R.id.chipMarginNone ? 0f : id == R.id.chipMarginSmall ? 12f : 24f;
            prefs.edit().putFloat(KEY_MARGIN, marginPt).apply();
            updateSettingsSummary();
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
            updateSettingsSummary();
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

    private void checkPageChip() {
        int id;
        switch (pageMode) {
            case AUTO:
                id = R.id.chipAuto;
                break;
            case F4:
                id = R.id.chipF4;
                break;
            case LETTER:
                id = R.id.chipLetter;
                break;
            case LEGAL:
                id = R.id.chipLegal;
                break;
            default:
                id = R.id.chipA4;
                break;
        }
        ((Chip) findViewById(id)).setChecked(true);
    }

    private void checkMarginChip() {
        int id = marginPt <= 0f ? R.id.chipMarginNone
                : marginPt < 20f ? R.id.chipMarginSmall : R.id.chipMarginNormal;
        ((Chip) findViewById(id)).setChecked(true);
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
        updateUi();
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
                    updateUi();
                });
    }

    private void showFileNameDialog() {
        InputDialog.show(this,
                getString(R.string.filename_title),
                getString(R.string.filename_hint),
                customFileName == null ? "" : customFileName,
                getString(R.string.filename_helper),
                InputType.TYPE_CLASS_TEXT,
                value -> {
                    if (value.isEmpty()) {
                        return getString(R.string.filename_error_empty);
                    }
                    if (value.length() > 60) {
                        return getString(R.string.filename_error_long);
                    }
                    return null;
                },
                value -> {
                    String clean = value.trim();
                    if (clean.toLowerCase(Locale.US).endsWith(".pdf")) {
                        clean = clean.substring(0, clean.length() - 4).trim();
                    }
                    customFileName = clean.isEmpty() ? null : clean;
                    prefs.edit().putString(KEY_FILENAME, customFileName).apply();
                    updateUi();
                });
    }

    private void setupList() {
        adapter = new PhotoAdapter(photos, this);
        rvPhotos.setLayoutManager(new LinearLayoutManager(this, RecyclerView.HORIZONTAL, false));
        rvPhotos.setAdapter(adapter);
        rvPhotos.setHasFixedSize(false);
    }

    private void openGallery() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("image/*");
        intent.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true);
        try {
            pickLauncher.launch(intent);
        } catch (ActivityNotFoundException e) {
            toast(getString(R.string.toast_pick_failed));
        }
    }

    private void takePhoto() {
        try {
            File dir = new File(getCacheDir(), "camera");
            if (!dir.exists() && !dir.mkdirs()) {
                throw new IOException("folder kamera gagal dibuat");
            }
            cleanCameraCache(dir);
            File file = new File(dir, "cap-" + System.currentTimeMillis() + ".jpg");
            Uri uri = FileProvider.getUriForFile(this, getPackageName() + ".fileprovider", file);

            Intent intent = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
            intent.putExtra(MediaStore.EXTRA_OUTPUT, uri);
            intent.addFlags(Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                    | Intent.FLAG_GRANT_READ_URI_PERMISSION);

            pendingCameraFile = file;
            pendingCameraUri = uri;
            cameraLauncher.launch(intent);
        } catch (Exception e) {
            Log.w(TAG, "Kamera tidak tersedia", e);
            pendingCameraFile = null;
            pendingCameraUri = null;
            toast(getString(R.string.toast_no_camera));
        }
    }

    private void cleanCameraCache(File dir) {
        File[] files = dir.listFiles();
        if (files == null) {
            return;
        }
        long cutoff = System.currentTimeMillis() - 6 * 60 * 60 * 1000L;
        for (File file : files) {
            if (file.lastModified() < cutoff) {
                //noinspection ResultOfMethodCallIgnored
                file.delete();
            }
        }
    }

    private void addUris(List<Uri> uris) {
        int added = 0;
        for (Uri uri : uris) {
            if (uri == null) {
                continue;
            }
            if (photos.size() >= MAX_PHOTOS) {
                toast(getString(R.string.toast_max));
                break;
            }
            if (contains(uri)) {
                continue;
            }
            try {
                getContentResolver().takePersistableUriPermission(uri,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION);
            } catch (Exception ignored) {
                // FileProvider / URI non-persistable: tetap bisa dipakai sesi ini.
            }
            photos.add(new PhotoItem(uri, queryName(uri), querySize(uri)));
            added++;
        }
        if (added > 0) {
            normalizeCameraNames();
            adapter.notifyDataSetChanged();
            updateUi();
        }
    }

    /** Foto dari kamera memakai nama cache acak; beri label yang ramah. */
    private void normalizeCameraNames() {
        int cameraIndex = 1;
        for (int i = 0; i < photos.size(); i++) {
            PhotoItem item = photos.get(i);
            if (item.name == null || item.name.startsWith("cap-")) {
                photos.set(i, new PhotoItem(item.uri,
                        getString(R.string.photo_camera_label) + " " + cameraIndex,
                        item.sizeBytes, item.rotation));
                cameraIndex++;
            }
        }
    }

    private boolean contains(Uri uri) {
        String value = uri.toString();
        for (PhotoItem item : photos) {
            if (item.uri.toString().equals(value)) {
                return true;
            }
        }
        return false;
    }

    @Nullable
    private String queryName(Uri uri) {
        try (Cursor c = getContentResolver().query(uri,
                new String[]{OpenableColumns.DISPLAY_NAME}, null, null, null)) {
            if (c != null && c.moveToFirst()) {
                return c.getString(0);
            }
        } catch (Exception ignored) {
            // nama opsional
        }
        return null;
    }

    private long querySize(Uri uri) {
        try (Cursor c = getContentResolver().query(uri,
                new String[]{OpenableColumns.SIZE}, null, null, null)) {
            if (c != null && c.moveToFirst() && !c.isNull(0)) {
                return c.getLong(0);
            }
        } catch (Exception ignored) {
            // ukuran opsional
        }
        return 0L;
    }

    private void updateUi() {
        boolean empty = photos.isEmpty();
        emptyState.setVisibility(empty ? View.VISIBLE : View.GONE);
        rvPhotos.setVisibility(empty ? View.GONE : View.VISIBLE);
        btnCreate.setEnabled(!empty);

        if (empty) {
            tvSummary.setText(R.string.summary_zero);
        } else {
            tvSummary.setText(getString(R.string.summary_pages, photos.size(),
                    Fmt.targetLabel(targetBytes)));
        }
        tvFileName.setText(customFileName == null
                ? getString(R.string.filename_auto) : customFileName + ".pdf");
        updateSettingsSummary();
        if (adapter != null) {
            adapter.notifyDataSetChanged();
        }
    }

    private void createPdf() {
        if (photos.isEmpty()) {
            toast(getString(R.string.error_empty));
            return;
        }

        JobOptions options = new JobOptions(targetBytes, pageMode, marginPt,
                filterMode, customFileName);
        overlay.setVisibility(View.VISIBLE);
        tvProgress.setText(getString(R.string.progress_sub, 0, photos.size()));
        btnCreate.setEnabled(false);

        CompressionEngine.run(this, photos, options, new CompressionEngine.Callback() {
            @Override
            public void onProgress(int completed, int total) {
                if (isFinishing() || isDestroyed()) {
                    return;
                }
                tvProgress.setText(getString(R.string.progress_sub, completed, total));
            }

            @Override
            public void onSuccess(CompressionEngine.Result result) {
                if (isFinishing() || isDestroyed()) {
                    return;
                }
                overlay.setVisibility(View.GONE);
                btnCreate.setEnabled(true);
                openResult(result);
            }

            @Override
            public void onError(String message) {
                if (isFinishing() || isDestroyed()) {
                    return;
                }
                overlay.setVisibility(View.GONE);
                btnCreate.setEnabled(true);
                new MaterialAlertDialogBuilder(MainActivity.this)
                        .setTitle(R.string.toast_generic_fail)
                        .setMessage(message)
                        .setPositiveButton(R.string.btn_retry, (dialog, which) -> createPdf())
                        .setNegativeButton(R.string.cancel, null)
                        .show();
            }
        });
    }

    private void openResult(CompressionEngine.Result result) {
        Intent intent = new Intent(this, ResultActivity.class);
        intent.putExtra(ResultActivity.EXTRA_URI, result.uri.toString());
        intent.putExtra(ResultActivity.EXTRA_NAME, result.name);
        intent.putExtra(ResultActivity.EXTRA_SIZE, result.sizeBytes);
        intent.putExtra(ResultActivity.EXTRA_PAGES, result.pages);
        intent.putExtra(ResultActivity.EXTRA_TARGET, result.targetBytes);
        resultLauncher.launch(intent);
    }

    private void showPrivacyDialog() {
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.about_title)
                .setMessage(R.string.about_message)
                .setPositiveButton(R.string.about_ok, null)
                .setNeutralButton(R.string.btn_history, (dialog, which) -> openHistory())
                .show();
    }

    private void openHistory() {
        startActivity(new Intent(this, HistoryActivity.class));
    }

    private void updateSettingsSummary() {
        String page;
        switch (pageMode) {
            case AUTO:
                page = getString(R.string.page_auto);
                break;
            case F4:
                page = getString(R.string.page_f4);
                break;
            case LETTER:
                page = getString(R.string.page_letter);
                break;
            case LEGAL:
                page = getString(R.string.page_legal);
                break;
            default:
                page = getString(R.string.page_a4);
                break;
        }
        String margin = marginPt <= 0f ? getString(R.string.margin_none)
                : marginPt < 20f ? getString(R.string.margin_small)
                : getString(R.string.margin_normal);
        String filter;
        switch (filterMode) {
            case GRAY:
                filter = getString(R.string.filter_gray);
                break;
            case BW:
                filter = getString(R.string.filter_bw);
                break;
            case ENHANCE:
                filter = getString(R.string.filter_enhance);
                break;
            default:
                filter = getString(R.string.filter_color);
                break;
        }
        if (tvSettingsSummary != null) {
            tvSettingsSummary.setText(getString(R.string.settings_summary, page, margin, filter));
        }
    }

    private void toggleSettings() {
        boolean expand = settingsContent.getVisibility() != View.VISIBLE;
        settingsContent.setVisibility(expand ? View.VISIBLE : View.GONE);
        imgSettingsChevron.animate().rotation(expand ? 180f : 0f).setDuration(160).start();
    }

    private void toast(String message) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
    }

    @Override
    public void onAdd() {
        openGallery();
    }

    @Override
    public void onPhotoTap(int index) {
        if (index < 0 || index >= photos.size()) {
            return;
        }
        PhotoItem item = photos.get(index);
        String[] actions = {
                getString(R.string.photo_action_rotate),
                getString(R.string.photo_action_left),
                getString(R.string.photo_action_right),
                getString(R.string.photo_action_delete)
        };
        new MaterialAlertDialogBuilder(this)
                .setTitle(item.name != null && !item.name.isEmpty()
                        ? item.name : getString(R.string.file_unknown))
                .setItems(actions, (dialog, which) -> {
                    if (which == 0) {
                        item.rotation = (item.rotation + 90) % 360;
                        adapter.notifyDataSetChanged();
                    } else if (which == 1 && index > 0) {
                        Collections.swap(photos, index, index - 1);
                        updateUi();
                    } else if (which == 2 && index < photos.size() - 1) {
                        Collections.swap(photos, index, index + 1);
                        updateUi();
                    } else if (which == 3) {
                        photos.remove(index);
                        updateUi();
                    }
                })
                .show();
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        String[] uris = new String[photos.size()];
        String[] names = new String[photos.size()];
        long[] sizes = new long[photos.size()];
        int[] rotations = new int[photos.size()];
        for (int i = 0; i < photos.size(); i++) {
            PhotoItem item = photos.get(i);
            uris[i] = item.uri.toString();
            names[i] = item.name;
            sizes[i] = item.sizeBytes;
            rotations[i] = item.rotation;
        }
        outState.putStringArray(STATE_URIS, uris);
        outState.putStringArray(STATE_NAMES, names);
        outState.putLongArray(STATE_SIZES, sizes);
        outState.putIntArray(STATE_ROTATIONS, rotations);
        if (pendingCameraUri != null) {
            outState.putString(STATE_CAM_URI, pendingCameraUri.toString());
        }
        if (pendingCameraFile != null) {
            outState.putString(STATE_CAM_PATH, pendingCameraFile.getAbsolutePath());
        }
    }

    @Override
    public void onBackPressed() {
        if (overlay.getVisibility() == View.VISIBLE) {
            return;
        }
        super.onBackPressed();
    }
}
