package id.tipis.app.util;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/** Format angka, ukuran file, dan tanggal dalam gaya Indonesia. */
public final class Fmt {

    private Fmt() {
    }

    public static String bytes(long bytes) {
        if (bytes < 1024L) {
            return bytes + " B";
        }
        if (bytes < 1024L * 1024L) {
            return Math.round(bytes / 1024.0) + " KB";
        }
        String mb = String.format(Locale.US, "%.1f", bytes / (1024.0 * 1024.0));
        return mb.replace('.', ',') + " MB";
    }

    public static String targetLabel(int targetBytes) {
        if (targetBytes <= 0) {
            return "Bebas";
        }
        if (targetBytes < 1024 * 1024) {
            return (targetBytes / 1024) + " KB";
        }
        return "1 MB";
    }

    /** tipis-20261127-1422.pdf */
    public static String newFileName() {
        String stamp = new SimpleDateFormat("yyyyMMdd-HHmm", Locale.US).format(new Date());
        return "tipis-" + stamp + ".pdf";
    }

    public static String date(long epochSeconds) {
        return new SimpleDateFormat("d MMM yyyy, HH:mm", new Locale("id", "ID"))
                .format(new Date(epochSeconds * 1000L));
    }
}
