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
import android.util.Log;
import android.view.View;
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
import java.util.List;

import id.tipis.app.model.PhotoItem;
import id.tipis.app.pdf.CompressionEngine;
import id.tipis.app.ui.PhotoAdapter;
import id.tipis.app.util.Fmt;

public final class MainActivity extends AppCompatActivity implements PhotoAdapter.Listener {

    private static final String TAG = "MainActivity";
    private static final int MAX_PHOTOS = 10;
    private static final int DEFAULT_TARGET = 200 * 1024;

    private static final String PREFS = "tipis";
    private static final String KEY_TARGET = "target_bytes";
    private static final String KEY_A4 = "page_a4";

    private static final String STATE_URIS = "state_uris";
    private static final String STATE_NAMES = "state_names";
    private static final String STATE_SIZES = "state_sizes";
    private static final String STATE_CAM_URI = "state_cam_uri";
    private static final String STATE_CAM_PATH = "state_cam_path";

    private final List<PhotoItem> photos = new ArrayList<>();

    private SharedPreferences prefs;
    private int targetBytes = DEFAULT_TARGET;
    private boolean pageA4 = true;

    private RecyclerView rvPhotos;
    private View emptyState;
    private TextView tvSummary;
    private TextView tvProgress;
    private View overlay;
    private MaterialButton btnCreate;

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
        pageA4 = prefs.getBoolean(KEY_A4, true);

        bindViews();
        registerLaunchers();
        restoreState(savedInstanceState);
        setupPickers();
        setupList();

        if (savedInstanceState != null) {
            restoreCameraState(savedInstanceState);
        }
        updateUi();
    }

    private void bindViews() {
        rvPhotos = findViewById(R.id.rvPhotos);
        emptyState = findViewById(R.id.emptyState);
        tvSummary = findViewById(R.id.tvSummary);
        tvProgress = findViewById(R.id.tvProgress);
        overlay = findViewById(R.id.overlay);
        btnCreate = findViewById(R.id.btnCreate);

        findViewById(R.id.btnAdd).setOnClickListener(v -> openGallery());
        findViewById(R.id.btnCamera).setOnClickListener(v -> takePhoto());
        findViewById(R.id.btnHistory).setOnClickListener(v -> openHistory());
        findViewById(R.id.btnInfo).setOnClickListener(v -> showPrivacyDialog());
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
                        adapter.notifyDataSetChanged();
                        updateUi();
                        rvPhotos.post(() -> {
                            if (rvPhotos.getParent() != null) {
                                rvPhotos.setVisibility(photos.isEmpty() ? View.GONE : View.VISIBLE);
                            }
                        });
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
        if (uris == null) {
            return;
        }
        for (int i = 0; i < uris.length; i++) {
            String name = names != null && i < names.length ? names[i] : null;
            long size = sizes != null && i < sizes.length ? sizes[i] : 0L;
            photos.add(new PhotoItem(Uri.parse(uris[i]), name, size));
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
        int checked = R.id.chip200;
        if (targetBytes == 100 * 1024) {
            checked = R.id.chip100;
        } else if (targetBytes == 500 * 1024) {
            checked = R.id.chip500;
        } else if (targetBytes == 1024 * 1024) {
            checked = R.id.chip1mb;
        } else if (targetBytes <= 0) {
            checked = R.id.chipFree;
        }
        ((Chip) findViewById(checked)).setChecked(true);

        ChipGroup chipTarget = findViewById(R.id.chipTarget);
        chipTarget.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (checkedIds.isEmpty()) {
                return;
            }
            int id = checkedIds.get(0);
            if (id == R.id.chip100) {
                targetBytes = 100 * 1024;
            } else if (id == R.id.chip500) {
                targetBytes = 500 * 1024;
            } else if (id == R.id.chip1mb) {
                targetBytes = 1024 * 1024;
            } else if (id == R.id.chipFree) {
                targetBytes = 0;
            } else {
                targetBytes = DEFAULT_TARGET;
            }
            prefs.edit().putInt(KEY_TARGET, targetBytes).apply();
            updateUi();
        });

        ((Chip) findViewById(pageA4 ? R.id.chipA4 : R.id.chipPhoto)).setChecked(true);
        ChipGroup chipPage = findViewById(R.id.chipPage);
        chipPage.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (checkedIds.isEmpty()) {
                return;
            }
            pageA4 = checkedIds.get(0) == R.id.chipA4;
            prefs.edit().putBoolean(KEY_A4, pageA4).apply();
        });
    }

    private void setupList() {
        adapter = new PhotoAdapter(photos, this);
        rvPhotos.setLayoutManager(new LinearLayoutManager(this));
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
                        getString(R.string.photo_camera_label) + " " + cameraIndex, item.sizeBytes));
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
        if (adapter != null) {
            adapter.notifyDataSetChanged();
        }
    }

    private void createPdf() {
        if (photos.isEmpty()) {
            toast(getString(R.string.error_empty));
            return;
        }
        final List<Uri> uris = new ArrayList<>(photos.size());
        for (PhotoItem item : photos) {
            uris.add(item.uri);
        }

        overlay.setVisibility(View.VISIBLE);
        tvProgress.setText(getString(R.string.progress_sub, 0, uris.size()));
        btnCreate.setEnabled(false);

        CompressionEngine.run(this, uris, targetBytes, pageA4, new CompressionEngine.Callback() {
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

                Intent intent = new Intent(MainActivity.this, ResultActivity.class);
                intent.putExtra(ResultActivity.EXTRA_URI, result.uri.toString());
                intent.putExtra(ResultActivity.EXTRA_NAME, result.name);
                intent.putExtra(ResultActivity.EXTRA_SIZE, result.sizeBytes);
                intent.putExtra(ResultActivity.EXTRA_PAGES, result.pages);
                intent.putExtra(ResultActivity.EXTRA_TARGET, result.targetBytes);
                resultLauncher.launch(intent);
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

    private void toast(String message) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
    }

    @Override
    public void onMove(int from, int to) {
        if (from < 0 || to < 0 || from >= photos.size() || to >= photos.size()) {
            return;
        }
        PhotoItem item = photos.remove(from);
        photos.add(to, item);
        updateUi();
    }

    @Override
    public void onRemove(int position) {
        if (position < 0 || position >= photos.size()) {
            return;
        }
        photos.remove(position);
        updateUi();
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        String[] uris = new String[photos.size()];
        String[] names = new String[photos.size()];
        long[] sizes = new long[photos.size()];
        for (int i = 0; i < photos.size(); i++) {
            PhotoItem item = photos.get(i);
            uris[i] = item.uri.toString();
            names[i] = item.name;
            sizes[i] = item.sizeBytes;
        }
        outState.putStringArray(STATE_URIS, uris);
        outState.putStringArray(STATE_NAMES, names);
        outState.putLongArray(STATE_SIZES, sizes);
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
