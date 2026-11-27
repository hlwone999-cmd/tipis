package id.tipis.app;

import android.os.Bundle;
import android.view.Menu;
import android.view.View;
import android.widget.PopupMenu;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.ArrayList;
import java.util.List;

import id.tipis.app.data.PdfStore;
import id.tipis.app.ui.HistoryAdapter;
import id.tipis.app.util.InputDialog;
import id.tipis.app.util.PdfIntents;

/** Riwayat PDF di Download/Tipis. */
public final class HistoryActivity extends AppCompatActivity implements HistoryAdapter.Listener {

    private final List<PdfStore.PdfFile> files = new ArrayList<>();
    private HistoryAdapter adapter;
    private TextView tvCount;
    private View emptyState;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_history);

        tvCount = findViewById(R.id.tvCount);
        emptyState = findViewById(R.id.emptyState);

        RecyclerView recyclerView = findViewById(R.id.rvHistory);
        adapter = new HistoryAdapter(files, this);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        recyclerView.setAdapter(adapter);

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
        Nav.setup(this, R.id.navHistory);
    }

    @Override
    protected void onResume() {
        super.onResume();
        reload();
    }

    private void reload() {
        files.clear();
        files.addAll(PdfStore.list(this));
        adapter.notifyDataSetChanged();

        boolean empty = files.isEmpty();
        emptyState.setVisibility(empty ? View.VISIBLE : View.GONE);
        if (empty) {
            tvCount.setText(R.string.history_hint);
        } else {
            tvCount.setText(getString(R.string.history_count, files.size())
                    + " · " + getString(R.string.history_hint));
        }
    }

    @Override
    public void onOpen(PdfStore.PdfFile file) {
        if (!PdfIntents.open(this, file.uri)) {
            Toast.makeText(this, R.string.toast_no_viewer, Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    public void onMenu(PdfStore.PdfFile file, View anchor) {
        PopupMenu popup = new PopupMenu(this, anchor);
        Menu menu = popup.getMenu();
        menu.add(0, 1, 0, R.string.btn_share);
        menu.add(0, 2, 1, R.string.rename_title);
        menu.add(0, 3, 2, R.string.delete_yes);
        popup.setOnMenuItemClickListener(item -> {
            if (item.getItemId() == 1) {
                share(file);
            } else if (item.getItemId() == 2) {
                rename(file);
            } else if (item.getItemId() == 3) {
                confirmDelete(file);
            }
            return true;
        });
        popup.show();
    }

    private void share(PdfStore.PdfFile file) {
        if (!PdfIntents.share(this, file.uri)) {
            Toast.makeText(this, R.string.toast_share_failed, Toast.LENGTH_SHORT).show();
        }
    }

    private void rename(PdfStore.PdfFile file) {
        String base = file.name.toLowerCase(java.util.Locale.US).endsWith(".pdf")
                ? file.name.substring(0, file.name.length() - 4) : file.name;
        InputDialog.show(this,
                getString(R.string.rename_title),
                getString(R.string.rename_hint),
                base,
                getString(R.string.filename_helper),
                android.text.InputType.TYPE_CLASS_TEXT,
                value -> {
                    if (value.trim().isEmpty()) {
                        return getString(R.string.filename_error_empty);
                    }
                    if (value.trim().length() > 60) {
                        return getString(R.string.filename_error_long);
                    }
                    return null;
                },
                value -> {
                    if (PdfStore.rename(this, file.uri, value)) {
                        Toast.makeText(this, R.string.rename_done, Toast.LENGTH_SHORT).show();
                        reload();
                    } else {
                        Toast.makeText(this, R.string.rename_failed, Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private void confirmDelete(PdfStore.PdfFile file) {
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.delete_title)
                .setMessage(getString(R.string.delete_message, file.name))
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.delete_yes, (dialog, which) -> {
                    if (PdfStore.delete(this, file.uri)) {
                        Toast.makeText(this, R.string.toast_deleted, Toast.LENGTH_SHORT).show();
                        reload();
                    } else {
                        Toast.makeText(this, R.string.toast_generic_fail, Toast.LENGTH_SHORT).show();
                    }
                })
                .show();
    }
}
