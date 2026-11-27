package id.tipis.app.model;

import android.net.Uri;

/** Satu foto yang dipilih pengguna, sebelum diproses menjadi halaman PDF. */
public final class PhotoItem {

    public final Uri uri;
    public final String name;
    public final long sizeBytes;
    /** Rotasi tambahan dari pengguna: 0, 90, 180, 270. */
    public int rotation;

    public PhotoItem(Uri uri, String name, long sizeBytes) {
        this(uri, name, sizeBytes, 0);
    }

    public PhotoItem(Uri uri, String name, long sizeBytes, int rotation) {
        this.uri = uri;
        this.name = name;
        this.sizeBytes = sizeBytes;
        this.rotation = rotation;
    }
}
