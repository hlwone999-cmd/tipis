package id.tipis.app.ui;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

import id.tipis.app.R;
import id.tipis.app.data.PdfStore;
import id.tipis.app.util.Fmt;

/** Daftar PDF yang sudah dibuat. */
public final class HistoryAdapter extends RecyclerView.Adapter<HistoryAdapter.Holder> {

    public interface Listener {
        void onOpen(PdfStore.PdfFile file);

        void onShare(PdfStore.PdfFile file);

        void onRename(PdfStore.PdfFile file);

        void onDelete(PdfStore.PdfFile file);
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

        holder.itemView.setOnClickListener(v -> {
            int pos = holder.getBindingAdapterPosition();
            if (pos != RecyclerView.NO_POSITION) {
                listener.onOpen(items.get(pos));
            }
        });
        holder.share.setOnClickListener(v -> {
            int pos = holder.getBindingAdapterPosition();
            if (pos != RecyclerView.NO_POSITION) {
                listener.onShare(items.get(pos));
            }
        });
        holder.rename.setOnClickListener(v -> {
            int pos = holder.getBindingAdapterPosition();
            if (pos != RecyclerView.NO_POSITION) {
                listener.onRename(items.get(pos));
            }
        });
        holder.delete.setOnClickListener(v -> {
            int pos = holder.getBindingAdapterPosition();
            if (pos != RecyclerView.NO_POSITION) {
                listener.onDelete(items.get(pos));
            }
        });
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static final class Holder extends RecyclerView.ViewHolder {
        final TextView name;
        final TextView meta;
        final ImageButton share;
        final ImageButton rename;
        final ImageButton delete;

        Holder(@NonNull View itemView) {
            super(itemView);
            name = itemView.findViewById(R.id.tvName);
            meta = itemView.findViewById(R.id.tvMeta);
            share = itemView.findViewById(R.id.btnShare);
            rename = itemView.findViewById(R.id.btnRename);
            delete = itemView.findViewById(R.id.btnDelete);
        }
    }
}
