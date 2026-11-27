package id.tipis.app.ui;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

import id.tipis.app.R;
import id.tipis.app.data.PdfStore;
import id.tipis.app.util.Fmt;
import id.tipis.app.util.PdfPreview;

/** Daftar PDF dengan pratinjau halaman 1 dan menu aksi. */
public final class HistoryAdapter extends RecyclerView.Adapter<HistoryAdapter.Holder> {

    public interface Listener {
        void onOpen(PdfStore.PdfFile file);

        void onMenu(PdfStore.PdfFile file, View anchor);
    }

    private final List<PdfStore.PdfFile> items;
    private final Listener listener;

    public HistoryAdapter(List<PdfStore.PdfFile> items, Listener listener) {
        this.items = items;
        this.listener = listener;
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_history, parent, false);
        return new Holder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        PdfStore.PdfFile file = items.get(position);
        holder.name.setText(file.name);
        holder.meta.setText(Fmt.bytes(file.sizeBytes) + " · " + Fmt.date(file.dateAdded));

        String tag = file.uri.toString();
        holder.thumb.setTag(tag);
        holder.thumb.setImageDrawable(null);
        holder.fallback.setVisibility(View.VISIBLE);
        PdfPreview.loadFirstPage(holder.itemView.getContext(), file.uri, 140, bitmap -> {
            if (bitmap == null) {
                return;
            }
            if (!tag.equals(holder.thumb.getTag())) {
                bitmap.recycle();
                return;
            }
            holder.thumb.setImageBitmap(bitmap);
            holder.fallback.setVisibility(View.GONE);
        });

        holder.itemView.setOnClickListener(v -> {
            int pos = holder.getBindingAdapterPosition();
            if (pos != RecyclerView.NO_POSITION) {
                listener.onOpen(items.get(pos));
            }
        });
        holder.more.setOnClickListener(v -> {
            int pos = holder.getBindingAdapterPosition();
            if (pos != RecyclerView.NO_POSITION) {
                listener.onMenu(items.get(pos), holder.more);
            }
        });
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static final class Holder extends RecyclerView.ViewHolder {
        final ImageView thumb;
        final ImageView fallback;
        final TextView name;
        final TextView meta;
        final ImageButton more;

        Holder(@NonNull View itemView) {
            super(itemView);
            thumb = itemView.findViewById(R.id.imgThumb);
            fallback = itemView.findViewById(R.id.imgFallback);
            name = itemView.findViewById(R.id.tvName);
            meta = itemView.findViewById(R.id.tvMeta);
            more = itemView.findViewById(R.id.btnMore);
        }
    }
}
