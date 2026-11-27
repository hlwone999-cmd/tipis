package id.tipis.app.editor;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;

import androidx.annotation.Nullable;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

/** Kanvas editor: halaman PDF + anotasi teks, sorot, tutup, gambar. */
public final class PdfEditView extends View {

    public static final int TOOL_TEXT = 0;
    public static final int TOOL_HIGHLIGHT = 1;
    public static final int TOOL_WHITE = 2;
    public static final int TOOL_IMAGE = 3;
    public static final int TOOL_ERASE = 4;
    public static final int TOOL_REPLACE = 5;

    public interface Listener {
        /** @param editingIndex index teks yang diketuk, atau -1 untuk teks baru. */
        void onTextTap(float x, float y, int editingIndex);

        void onReplaceTap(float x1, float y1, float x2, float y2);

        void onImagePlaced();
    }

    private final Paint bitmapPaint = new Paint(Paint.FILTER_BITMAP_FLAG | Paint.ANTI_ALIAS_FLAG);
    private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint previewPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF pageRect = new RectF();

    private Bitmap page;
    private List<EditMark> marks = new ArrayList<>();
    private final Deque<List<EditMark>> undo = new ArrayDeque<>();
    private int tool = TOOL_TEXT;
    @Nullable
    private Bitmap pendingImage;
    @Nullable
    private Listener listener;

    private float downX;
    private float downY;
    private float moveX;
    private float moveY;
    private boolean dragging;

    public PdfEditView(Context context) {
        super(context);
        init();
    }

    public PdfEditView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    private void init() {
        setFocusable(true);
        textPaint.setColor(Color.BLACK);
        textPaint.setTypeface(Typeface.create("sans-serif", Typeface.NORMAL));
        previewPaint.setStyle(Paint.Style.STROKE);
        previewPaint.setStrokeWidth(2f);
        previewPaint.setColor(0xFF0E1116);
        previewPaint.setPathEffect(new android.graphics.DashPathEffect(new float[]{8f, 6f}, 0f));
    }

    public void setListener(@Nullable Listener listener) {
        this.listener = listener;
    }

    public void setPage(@Nullable Bitmap bitmap, List<EditMark> pageMarks) {
        this.page = bitmap;
        this.marks = pageMarks;
        undo.clear();
        pendingImage = null;
        dragging = false;
        invalidate();
    }

    public void setTool(int newTool) {
        tool = newTool;
        if (newTool != TOOL_IMAGE) {
            pendingImage = null;
        }
        invalidate();
    }

    public void setPendingImage(Bitmap bitmap) {
        pendingImage = bitmap;
        tool = TOOL_IMAGE;
    }

    public void addText(float x, float y, String text) {
        if (text == null || text.trim().isEmpty()) {
            return;
        }
        snapshot();
        marks.add(EditMark.text(x, y, text.trim(), 0.028f));
        invalidate();
    }

    /** Menutup area dengan kotak putih lalu menaruh teks pengganti. */
    public void addReplacement(float x1, float y1, float x2, float y2, String text) {
        if (text == null || text.trim().isEmpty()) {
            return;
        }
        snapshot();
        marks.add(EditMark.rect(EditMark.WHITE, x1, y1, x2, y2));
        marks.add(EditMark.replaceText(x1, y1, x2, y2, text.trim()));
        invalidate();
    }

    public String textAt(int index) {
        if (index < 0 || index >= marks.size()) {
            return "";
        }
        EditMark mark = marks.get(index);
        return mark.type == EditMark.TEXT && mark.text != null ? mark.text : "";
    }

    public void replaceTextAt(int index, String text) {
        if (index < 0 || index >= marks.size() || text == null || text.trim().isEmpty()) {
            return;
        }
        EditMark old = marks.get(index);
        if (old.type != EditMark.TEXT) {
            return;
        }
        snapshot();
        marks.set(index, old.fitBox
                ? EditMark.replaceText(old.x1, old.y1, old.x2, old.y2, text.trim())
                : EditMark.text(old.x1, old.y1, text.trim(), old.textSize));
        invalidate();
    }

    private int findTextIndex(float x, float y) {
        for (int i = marks.size() - 1; i >= 0; i--) {
            EditMark mark = marks.get(i);
            if (mark.type == EditMark.TEXT && mark.contains(x, y)) {
                return i;
            }
        }
        return -1;
    }

    public void undo() {
        if (undo.isEmpty()) {
            return;
        }
        marks.clear();
        marks.addAll(undo.pop());
        invalidate();
    }

    public boolean hasMarks() {
        return !marks.isEmpty();
    }

    private void snapshot() {
        undo.push(new ArrayList<>(marks));
        while (undo.size() > 30) {
            undo.removeLast();
        }
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (page == null || page.isRecycled()) {
            return;
        }
        computePageRect();

        fillPaint.setColor(Color.WHITE);
        canvas.drawRect(pageRect, fillPaint);
        canvas.drawBitmap(page, null, pageRect, bitmapPaint);

        canvas.save();
        canvas.clipRect(pageRect);
        for (EditMark mark : marks) {
            drawMark(canvas, mark);
        }
        if (dragging && (tool == TOOL_HIGHLIGHT || tool == TOOL_WHITE
                || tool == TOOL_REPLACE)) {
            canvas.drawRect(
                    pageRect.left + Math.min(downX, moveX) * pageRect.width(),
                    pageRect.top + Math.min(downY, moveY) * pageRect.height(),
                    pageRect.left + Math.max(downX, moveX) * pageRect.width(),
                    pageRect.top + Math.max(downY, moveY) * pageRect.height(),
                    previewPaint);
        }
        canvas.restore();
    }

    private void drawMark(Canvas canvas, EditMark mark) {
        RectF rect = new RectF(
                pageRect.left + mark.x1 * pageRect.width(),
                pageRect.top + mark.y1 * pageRect.height(),
                pageRect.left + mark.x2 * pageRect.width(),
                pageRect.top + mark.y2 * pageRect.height());

        switch (mark.type) {
            case EditMark.TEXT:
                drawText(canvas, mark, rect);
                break;
            case EditMark.HIGHLIGHT:
                fillPaint.setColor(0x66FFEB3B);
                canvas.drawRect(rect, fillPaint);
                break;
            case EditMark.WHITE:
                fillPaint.setColor(Color.WHITE);
                canvas.drawRect(rect, fillPaint);
                break;
            case EditMark.IMAGE:
                if (mark.bitmap != null && !mark.bitmap.isRecycled()) {
                    canvas.drawBitmap(mark.bitmap, null, rect, bitmapPaint);
                }
                break;
            default:
                break;
        }
    }

    private void computePageRect() {
        float width = getWidth();
        float height = getHeight();
        float scale = Math.min(width / (float) page.getWidth(), height / (float) page.getHeight());
        float drawWidth = page.getWidth() * scale;
        float drawHeight = page.getHeight() * scale;
        pageRect.set((width - drawWidth) / 2f, (height - drawHeight) / 2f,
                (width + drawWidth) / 2f, (height + drawHeight) / 2f);
    }

    /** Teks selalu punya latar putih agar tidak menimpa teks asli. */
    private void drawText(Canvas canvas, EditMark mark, RectF rect) {
        String[] lines = mark.text == null ? new String[]{""} : mark.text.split("\n", -1);
        int longest = 1;
        for (String line : lines) {
            longest = Math.max(longest, line.length());
        }

        float textSize;
        if (mark.fitBox) {
            textSize = Math.min(
                    rect.width() / Math.max(1f, longest * 0.58f),
                    rect.height() / Math.max(1f, lines.length * 1.28f));
        } else {
            textSize = mark.textSize * pageRect.width();
        }
        textSize = Math.max(6f, textSize);

        fillPaint.setColor(Color.WHITE);
        canvas.drawRect(rect, fillPaint);

        textPaint.setTextSize(textSize);
        textPaint.setColor(Color.BLACK);
        int save = canvas.save();
        canvas.clipRect(rect);
        float lineHeight = textSize * 1.28f;
        float baseline = rect.top + textSize;
        for (String line : lines) {
            canvas.drawText(line, rect.left + textSize * 0.15f, baseline, textPaint);
            baseline += lineHeight;
        }
        canvas.restoreToCount(save);
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (page == null || pageRect.width() <= 0 || pageRect.height() <= 0) {
            return false;
        }
        float x = toNormalizedX(event.getX());
        float y = toNormalizedY(event.getY());

        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                downX = x;
                downY = y;
                moveX = x;
                moveY = y;
                dragging = false;
                return true;
            case MotionEvent.ACTION_MOVE:
                moveX = x;
                moveY = y;
                if (Math.abs(moveX - downX) > 0.008f || Math.abs(moveY - downY) > 0.008f) {
                    dragging = true;
                }
                invalidate();
                return true;
            case MotionEvent.ACTION_UP:
                handleUp(x, y);
                dragging = false;
                invalidate();
                return true;
            case MotionEvent.ACTION_CANCEL:
                dragging = false;
                invalidate();
                return true;
            default:
                return super.onTouchEvent(event);
        }
    }

    private void handleUp(float x, float y) {
        if (tool == TOOL_TEXT) {
            if (!dragging && listener != null) {
                listener.onTextTap(x, y, findTextIndex(x, y));
            }
            return;
        }
        if (tool == TOOL_REPLACE) {
            if (dragging && listener != null) {
                listener.onReplaceTap(downX, downY, x, y);
            }
            return;
        }
        if (tool == TOOL_HIGHLIGHT || tool == TOOL_WHITE) {
            if (dragging) {
                snapshot();
                marks.add(EditMark.rect(tool == TOOL_HIGHLIGHT ? EditMark.HIGHLIGHT : EditMark.WHITE,
                        downX, downY, x, y));
            }
            return;
        }
        if (tool == TOOL_ERASE) {
            if (!dragging) {
                eraseAt(x, y);
            }
            return;
        }
        if (tool == TOOL_IMAGE && !dragging && pendingImage != null) {
            placeImage(x, y);
        }
    }

    private void placeImage(float centerX, float centerY) {
        float width = 0.40f;
        float height = width * (pendingImage.getHeight() / (float) pendingImage.getWidth())
                * (pageRect.width() / pageRect.height());
        snapshot();
        marks.add(EditMark.image(centerX, centerY, width, height, pendingImage));
        pendingImage = null;
        if (listener != null) {
            listener.onImagePlaced();
        }
    }

    private void eraseAt(float x, float y) {
        for (int i = marks.size() - 1; i >= 0; i--) {
            if (marks.get(i).contains(x, y)) {
                snapshot();
                marks.remove(i);
                return;
            }
        }
    }

    private float toNormalizedX(float x) {
        return Math.max(0f, Math.min(1f, (x - pageRect.left) / pageRect.width()));
    }

    private float toNormalizedY(float y) {
        return Math.max(0f, Math.min(1f, (y - pageRect.top) / pageRect.height()));
    }
}
