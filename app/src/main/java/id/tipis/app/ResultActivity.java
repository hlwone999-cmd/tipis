package id.tipis.app;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;

import id.tipis.app.util.Fmt;
import id.tipis.app.util.PdfIntents;
import id.tipis.app.util.PdfPreview;

/** Layar hasil: ukuran final, aksi bagikan/buka. */
public final class ResultActivity extends AppCompatActivity {

    public static final String EXTRA_URI = "extra_uri";
    public static final String EXTRA_NAME = "extra_name";
    public static final String EXTRA_SIZE = "extra_size";
    public static final String EXTRA_PAGES = "extra_pages";
    public static final String EXTRA_TARGET = "extra_target";

    private Uri uri;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_result);

        uri = getIntent().getStringExtra(EXTRA_URI) != null
                ? Uri.parse(getIntent().getStringExtra(EXTRA_URI)) : null;
        String name = getIntent().getStringExtra(EXTRA_NAME);
        long size = getIntent().getLongExtra(EXTRA_SIZE, 0L);
        int pages = getIntent().getIntExtra(EXTRA_PAGES, 0);
        int target = getIntent().getIntExtra(EXTRA_TARGET, 0);

        TextView tvFileSize = findViewById(R.id.tvFileSize);
        TextView tvMeta = findViewById(R.id.tvMeta);
        TextView tvSizeRow = findViewById(R.id.tvSizeRow);
        TextView tvTargetStatus = findViewById(R.id.tvTargetStatus);

        tvFileSize.setText(Fmt.bytes(size));
        tvSizeRow.setText(Fmt.bytes(size));
        tvMeta.setText(getString(R.string.result_meta, pages, name == null ? "" : name));

        if (target > 0) {
            tvTargetStatus.setVisibility(View.VISIBLE);
            if (size <= target) {
                tvTargetStatus.setText(getString(R.string.result_target_met, Fmt.targetLabel(target)));
                tvTargetStatus.setBackgroundResource(R.drawable.bg_pill_lime);
                tvTargetStatus.setTextColor(getColor(R.color.ink));
            } else {
                tvTargetStatus.setText(getString(R.string.result_target_miss,
                        Fmt.bytes(size), Fmt.targetLabel(target)));
                tvTargetStatus.setBackgroundResource(R.drawable.bg_pill_warn);
                tvTargetStatus.setTextColor(getColor(R.color.warn_text));
            }
        } else {
            tvTargetStatus.setVisibility(View.GONE);
        }

        View cardPreview = findViewById(R.id.cardPreview);
        ImageView imgPreview = findViewById(R.id.imgPreview);
        if (uri != null) {
            PdfPreview.loadFirstPage(this, uri, 700, bitmap -> {
                if (isFinishing() || isDestroyed()) {
                    if (bitmap != null) {
                        bitmap.recycle();
                    }
                    return;
                }
                if (bitmap != null) {
                    imgPreview.setImageBitmap(bitmap);
                    cardPreview.setVisibility(View.VISIBLE);
                }
            });
        }

        MaterialButton share = findViewById(R.id.btnShare);
        share.setOnClickListener(v -> {
            if (uri == null || !PdfIntents.share(this, uri)) {
                Toast.makeText(this, R.string.toast_share_failed, Toast.LENGTH_SHORT).show();
            }
        });

        findViewById(R.id.btnOpen).setOnClickListener(v -> {
            if (uri == null || !PdfIntents.open(this, uri)) {
                Toast.makeText(this, R.string.toast_no_viewer, Toast.LENGTH_SHORT).show();
            }
        });

        findViewById(R.id.btnHistory).setOnClickListener(v ->
                startActivity(new Intent(this, HistoryActivity.class)));

        findViewById(R.id.btnEdit).setOnClickListener(v -> {
            if (uri == null) {
                return;
            }
            Intent edit = new Intent(this, PdfEditorActivity.class);
            edit.putExtra(PdfEditorActivity.EXTRA_URI, uri.toString());
            startActivity(edit);
        });

        findViewById(R.id.btnDone).setOnClickListener(v -> finish());
        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
    }

    @Override
    public void finish() {
        setResult(RESULT_OK);
        super.finish();
    }
}
