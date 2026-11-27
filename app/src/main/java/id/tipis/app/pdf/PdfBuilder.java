package id.tipis.app.pdf;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.TimeZone;

/**
 * Penulis PDF minimal (PDF 1.4) tanpa dependensi.
 *
 * <p>Setiap halaman menyimpan JPEG yang sudah dikompres sebagai stream
 * {@code /DCTDecode}. Artinya byte gambar dimasukkan apa adanya, sehingga
 * ukuran file final dapat diprediksi dan kualitas tidak turun dua kali.
 * Kelas ini murni Java agar bisa diuji di JVM biasa.</p>
 */
public final class PdfBuilder {

    /** Ukuran halaman dalam point (1 pt = 1/72 inci). */
    public enum PageMode {
        /** Mengikuti rasio gambar, sisi terpanjang 842 pt. */
        AUTO(0f, 0f),
        A4(595.28f, 841.89f),
        /** Folio/F4: 215 x 330 mm. */
        F4(609.45f, 935.43f),
        LETTER(612f, 792f),
        LEGAL(612f, 1008f);

        public final float width;
        public final float height;

        PageMode(float width, float height) {
            this.width = width;
            this.height = height;
        }

        public static PageMode fromKey(String key, PageMode fallback) {
            if (key == null) {
                return fallback;
            }
            try {
                return valueOf(key);
            } catch (IllegalArgumentException e) {
                return fallback;
            }
        }
    }

    public static final class Page {
        final byte[] jpeg;
        final int width;
        final int height;

        public Page(byte[] jpeg, int width, int height) {
            if (jpeg == null || jpeg.length == 0) {
                throw new IllegalArgumentException("JPEG kosong");
            }
            if (width <= 0 || height <= 0) {
                throw new IllegalArgumentException("Dimensi halaman tidak valid");
            }
            this.jpeg = jpeg;
            this.width = width;
            this.height = height;
        }
    }

    private static final float PHOTO_MAX_SIDE = 842f;

    private final PageMode mode;
    private final float margin;
    private final String title;
    private final List<Page> pages = new ArrayList<>();

    public PdfBuilder(PageMode mode, float marginPt, String title) {
        this.mode = mode == null ? PageMode.A4 : mode;
        this.margin = Math.max(0f, marginPt);
        this.title = title == null ? "TIPIS" : title;
    }

    /** Kompatibilitas: true = A4 bermargin 24 pt, false = mengikuti foto. */
    public PdfBuilder(boolean a4, String title) {
        this(a4 ? PageMode.A4 : PageMode.AUTO, a4 ? 24f : 0f, title);
    }

    public PdfBuilder addPage(byte[] jpeg, int width, int height) {
        pages.add(new Page(jpeg, width, height));
        return this;
    }

    public int pageCount() {
        return pages.size();
    }

    public byte[] build() {
        if (pages.isEmpty()) {
            throw new IllegalStateException("PDF tanpa halaman");
        }

        int n = pages.size();
        int objectCount = 3 + n * 3;
        int[] offsets = new int[objectCount + 1];
        ByteArrayOutputStream out = new ByteArrayOutputStream(96 * 1024 + totalJpegBytes());

        write(out, "%PDF-1.4\n");
        // Komentar biner: menandai file sebagai binary untuk alat transfer.
        out.write(new byte[]{'%', (byte) 0xE2, (byte) 0xE3, (byte) 0xCF, (byte) 0xD3, '\n'}, 0, 6);

        obj(out, offsets, 1, "<< /Type /Catalog /Pages 2 0 R >>");

        StringBuilder kids = new StringBuilder();
        for (int i = 0; i < n; i++) {
            if (i > 0) {
                kids.append(' ');
            }
            kids.append(4 + i * 3).append(" 0 R");
        }
        obj(out, offsets, 2, "<< /Type /Pages /Count " + n + " /Kids [" + kids + "] >>");

        obj(out, offsets, 3, "<< /Title (" + escape(title) + ")"
                + " /Producer (TIPIS 1.1)"
                + " /Creator (TIPIS)"
                + " /CreationDate (" + pdfDate() + ") >>");

        for (int i = 0; i < n; i++) {
            Page page = pages.get(i);
            int pageObj = 4 + i * 3;
            int contentObj = 5 + i * 3;
            int imageObj = 6 + i * 3;

            float[] box = pageBox(page);
            float pageWidth = box[0];
            float pageHeight = box[1];
            float drawWidth = box[2];
            float drawHeight = box[3];
            float x = box[4];
            float y = box[5];

            String content = "q\n"
                    + "1 1 1 rg\n0 0 " + f(pageWidth) + " " + f(pageHeight) + " re f\n"
                    + "Q\nq\n"
                    + f(drawWidth) + " 0 0 " + f(drawHeight) + " " + f(x) + " " + f(y) + " cm\n"
                    + "/Im0 Do\nQ\n";
            byte[] contentBytes = content.getBytes(StandardCharsets.ISO_8859_1);

            obj(out, offsets, pageObj, "<< /Type /Page /Parent 2 0 R"
                    + " /MediaBox [0 0 " + f(pageWidth) + " " + f(pageHeight) + "]"
                    + " /Resources << /XObject << /Im0 " + imageObj + " 0 R >> >>"
                    + " /Contents " + contentObj + " 0 R >>");

            streamObject(out, offsets, contentObj,
                    "<< /Length " + contentBytes.length + " >>", contentBytes);

            String imageDict = "<< /Type /XObject /Subtype /Image"
                    + " /Width " + page.width
                    + " /Height " + page.height
                    + " /ColorSpace /DeviceRGB"
                    + " /BitsPerComponent 8"
                    + " /Filter /DCTDecode"
                    + " /Interpolate true"
                    + " /Length " + page.jpeg.length + " >>";
            streamObject(out, offsets, imageObj, imageDict, page.jpeg);
        }

        int xrefOffset = out.size();
        write(out, "xref\n0 " + (objectCount + 1) + "\n");
        write(out, "0000000000 65535 f \n");
        for (int i = 1; i <= objectCount; i++) {
            if (offsets[i] <= 0) {
                throw new IllegalStateException("Offset objek " + i + " tidak tercatat");
            }
            write(out, String.format(Locale.US, "%010d 00000 n \n", offsets[i]));
        }
        write(out, "trailer\n<< /Size " + (objectCount + 1)
                + " /Root 1 0 R /Info 3 0 R >>\n");
        write(out, "startxref\n" + xrefOffset + "\n%%EOF\n");

        return out.toByteArray();
    }

    /** {pageWidth, pageHeight, drawWidth, drawHeight, x, y} */
    private float[] pageBox(Page page) {
        if (mode == PageMode.AUTO) {
            float scale = PHOTO_MAX_SIDE / Math.max(page.width, page.height);
            float dw = page.width * scale;
            float dh = page.height * scale;
            return new float[]{dw, dh, dw, dh, 0f, 0f};
        }

        float pw = mode.width;
        float ph = mode.height;
        // Margin tidak boleh memakan lebih dari seperempat halaman terpendek.
        float m = Math.min(margin, Math.min(pw, ph) / 4f);
        float scale = Math.min((pw - 2 * m) / page.width, (ph - 2 * m) / page.height);
        float dw = page.width * scale;
        float dh = page.height * scale;
        return new float[]{pw, ph, dw, dh, (pw - dw) / 2f, (ph - dh) / 2f};
    }

    private int totalJpegBytes() {
        int total = 0;
        for (Page page : pages) {
            total += page.jpeg.length;
        }
        return total;
    }

    private static void obj(ByteArrayOutputStream out, int[] offsets, int num, String body) {
        offsets[num] = out.size();
        write(out, num + " 0 obj\n" + body + "\nendobj\n");
    }

    private static void streamObject(ByteArrayOutputStream out, int[] offsets, int num,
                                     String dict, byte[] data) {
        offsets[num] = out.size();
        write(out, num + " 0 obj\n" + dict + "\nstream\n");
        out.write(data, 0, data.length);
        write(out, "\nendstream\nendobj\n");
    }

    private static void write(ByteArrayOutputStream out, String ascii) {
        byte[] bytes = ascii.getBytes(StandardCharsets.ISO_8859_1);
        out.write(bytes, 0, bytes.length);
    }

    private static String f(float value) {
        return String.format(Locale.US, "%.2f", value);
    }

    private static String escape(String value) {
        return value.replace("\\", "\\\\")
                .replace("(", "\\(")
                .replace(")", "\\)");
    }

    private static String pdfDate() {
        Date now = new Date();
        SimpleDateFormat format = new SimpleDateFormat("yyyyMMddHHmmss", Locale.US);
        int offset = TimeZone.getDefault().getOffset(now.getTime());
        int hours = Math.abs(offset) / 3_600_000;
        int minutes = (Math.abs(offset) / 60_000) % 60;
        String sign = offset >= 0 ? "+" : "-";
        return "D:" + format.format(now)
                + sign + String.format(Locale.US, "%02d'%02d'", hours, minutes);
    }
}
