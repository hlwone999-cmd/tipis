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
import id.tipis.app.model.PhotoItem;
import id.tipis.app.util.Fmt;
import id.tipis.app.util.Thumbs;

/** Daftar foto terpilih: thumbnail, urutan, geser, hapus. */
public final class PhotoAdapter extends RecyclerView.Adapter<PhotoAdapter.Holder> {

    public interface Listener {
        void onMove(int from, int to);

        void onRemove(int position);

        void onRotate(int position);
    }

    private final List<PhotoItem> items;
    private final Listener listener;

    public PhotoAdapter(List<PhotoItem> items, Listener listener) {
        this.items = items;
        this.listener = listener;
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_photo, parent, false);
        return new Holder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        if (position == RecyclerView.NO_POSITION) {
            return;
        }
        PhotoItem item = items.get(position);
        boolean hasName = item.name != null && !item.name.isEmpty();
        holder.name.setText(hasName ? item.name : holder.itemView.getContext().getString(R.string.file_unknown));
        if (item.sizeBytes > 0) {
            holder.size.setVisibility(View.VISIBLE);
            holder.size.setText(Fmt.bytes(item.sizeBytes));
        } else {
            holder.size.setVisibility(View.GONE);
        }
        holder.index.setText(String.valueOf(position + 1));
        holder.thumb.setRotation(item.rotation);
        Thumbs.load(holder.itemView.getContext(), item.uri, holder.thumb, 180);

        holder.up.setEnabled(position > 0);
        holder.up.setAlpha(position > 0 ? 1f : 0.25f);
        holder.down.setEnabled(position < items.size() - 1);
        holder.down.setAlpha(position < items.size() - 1 ? 1f : 0.25f);

        holder.rotate.setOnClickListener(v -> {
            int pos = holder.getBindingAdapterPosition();
            if (pos != RecyclerView.NO_POSITION) {
                listener.onRotate(pos);
            }
        });
        holder.up.setOnClickListener(v -> {
            int pos = holder.getBindingAdapterPosition();
            if (pos > 0) {
                listener.onMove(pos, pos - 1);
            }
        });
        holder.down.setOnClickListener(v -> {
            int pos = holder.getBindingAdapterPosition();
            if (pos != RecyclerView.NO_POSITION && pos < items.size() - 1) {
                listener.onMove(pos, pos + 1);
            }
        });
        holder.remove.setOnClickListener(v -> {
            int pos = holder.getBindingAdapterPosition();
            if (pos != RecyclerView.NO_POSITION) {
                listener.onRemove(pos);
            }
        });
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static final class Holder extends RecyclerView.ViewHolder {
        final ImageView thumb;
        final TextView name;
        final TextView size;
        final TextView index;
        final ImageButton up;
        final ImageButton down;
        final ImageButton rotate;
        final ImageButton remove;

        Holder(@NonNull View itemView) {
            super(itemView);
            thumb = itemView.findViewById(R.id.imgThumb);
            name = itemView.findViewById(R.id.tvName);
            size = itemView.findViewById(R.id.tvSize);
            index = itemView.findViewById(R.id.tvIndex);
            up = itemView.findViewById(R.id.btnUp);
            down = itemView.findViewById(R.id.btnDown);
            rotate = itemView.findViewById(R.id.btnRotate);
            remove = itemView.findViewById(R.id.btnRemove);
        }
    }
}
