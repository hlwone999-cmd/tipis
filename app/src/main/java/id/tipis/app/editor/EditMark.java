package id.tipis.app.editor;

import android.graphics.Bitmap;

/** Satu anotasi di atas halaman PDF. Koordinat dinormalisasi 0..1. */
public final class EditMark {

    public static final int TEXT = 0;
    public static final int HIGHLIGHT = 1;
    public static final int WHITE = 2;
    public static final int IMAGE = 3;

    public final int type;
    public final float x1;
    public final float y1;
    public final float x2;
    public final float y2;
    public final String text;
    public final float textSize;
    public final Bitmap bitmap;
    /** Teks pengganti: ukuran huruf dihitung agar pas di dalam kotak. */
    public final boolean fitBox;

    private EditMark(int type, float x1, float y1, float x2, float y2,
                     String text, float textSize, Bitmap bitmap, boolean fitBox) {
        this.type = type;
        this.x1 = Math.min(x1, x2);
        this.y1 = Math.min(y1, y2);
        this.x2 = Math.max(x1, x2);
        this.y2 = Math.max(y1, y2);
        this.text = text;
        this.textSize = textSize;
        this.bitmap = bitmap;
        this.fitBox = fitBox;
    }

    public static EditMark text(float x, float y, String text, float size) {
        String[] lines = text == null ? new String[]{""} : text.split("\n", -1);
        int longest = 1;
        for (String line : lines) {
            longest = Math.max(longest, line.length());
        }
        float width = Math.min(0.96f, Math.max(0.04f,
                longest * size * 0.58f + size * 0.6f));
        float height = size * 1.45f * Math.max(1, lines.length);
        return new EditMark(TEXT, x, y, x + width, y + height, text, size, null, false);
    }

    /** Teks pengganti yang mengisi kotak hasil seret pengguna. */
    public static EditMark replaceText(float x1, float y1, float x2, float y2, String text) {
        return new EditMark(TEXT, x1, y1, x2, y2, text, 0f, null, true);
    }

    public static EditMark rect(int type, float x1, float y1, float x2, float y2) {
        return new EditMark(type, x1, y1, x2, y2, null, 0f, null, false);
    }

    public static EditMark image(float centerX, float centerY, float widthFraction,
                                 float heightFraction, Bitmap bitmap) {
        return new EditMark(IMAGE,
                centerX - widthFraction / 2f, centerY - heightFraction / 2f,
                centerX + widthFraction / 2f, centerY + heightFraction / 2f,
                null, 0f, bitmap, false);
    }

    public boolean contains(float x, float y) {
        return x >= x1 && x <= x2 && y >= y1 && y <= y2;
    }
}
