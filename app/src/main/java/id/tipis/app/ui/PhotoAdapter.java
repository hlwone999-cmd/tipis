package id.tipis.app.ui;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

import id.tipis.app.R;
import id.tipis.app.model.PhotoItem;
import id.tipis.app.util.Thumbs;

/** Filmstrip foto: satu kartu "Tambah" + thumbnail yang bisa diketuk. */
public final class PhotoAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {

    private static final int TYPE_ADD = 0;
    private static final int TYPE_PHOTO = 1;

    public interface Listener {
        void onAdd();

        void onPhotoTap(int index);
    }

    private final List<PhotoItem> items;
    private final Listener listener;

    public PhotoAdapter(List<PhotoItem> items, Listener listener) {
        this.items = items;
        this.listener = listener;
    }

    @Override
    public int getItemViewType(int position) {
        return position == 0 ? TYPE_ADD : TYPE_PHOTO;
    }

    @Override
    public int getItemCount() {
        return items.size() + 1;
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        LayoutInflater inflater = LayoutInflater.from(parent.getContext());
        if (viewType == TYPE_ADD) {
            return new AddHolder(inflater.inflate(R.layout.item_add_photo, parent, false));
        }
        return new PhotoHolder(inflater.inflate(R.layout.item_photo, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        if (holder instanceof AddHolder) {
            holder.itemView.setOnClickListener(v -> listener.onAdd());
            return;
        }

        int index = position - 1;
        if (index < 0 || index >= items.size()) {
            return;
        }
        PhotoItem item = items.get(index);
        PhotoHolder photoHolder = (PhotoHolder) holder;
        photoHolder.index.setText(String.valueOf(index + 1));
        photoHolder.name.setText(item.name != null && !item.name.isEmpty()
                ? item.name : holder.itemView.getContext().getString(R.string.file_unknown));
        photoHolder.thumb.setRotation(item.rotation);
        Thumbs.load(holder.itemView.getContext(), item.uri, photoHolder.thumb, 180);
        holder.itemView.setOnClickListener(v -> listener.onPhotoTap(index));
    }

    static final class AddHolder extends RecyclerView.ViewHolder {
        AddHolder(@NonNull View itemView) {
            super(itemView);
        }
    }

    static final class PhotoHolder extends RecyclerView.ViewHolder {
        final ImageView thumb;
        final TextView name;
        final TextView index;

        PhotoHolder(@NonNull View itemView) {
            super(itemView);
            thumb = itemView.findViewById(R.id.imgThumb);
            name = itemView.findViewById(R.id.tvName);
            index = itemView.findViewById(R.id.tvIndex);
        }
    }
}
