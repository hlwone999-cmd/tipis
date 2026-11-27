package id.tipis.app.model;

import android.net.Uri;

/** Satu foto yang dipilih pengguna, sebelum diproses menjadi halaman PDF. */
public final class PhotoItem {

    public final Uri uri;
    public final String name;
    public final long sizeBytes;

    public PhotoItem(Uri uri, String name, long sizeBytes) {
        this.uri = uri;
        this.name = name;
        this.sizeBytes = sizeBytes;
    }
}
