package id.tipis.app.editor;

import android.graphics.Bitmap;
import android.graphics.Rect;

import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.text.Text;
import com.google.mlkit.vision.text.TextRecognition;
import com.google.mlkit.vision.text.TextRecognizer;
import com.google.mlkit.vision.text.latin.TextRecognizerOptions;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Deteksi baris teks pada halaman (offline, model bundled ML Kit). */
public final class OcrText {

    public static final class Line {
        public final String text;
        public final float x1;
        public final float y1;
        public final float x2;
        public final float y2;

        Line(String text, float x1, float y1, float x2, float y2) {
            this.text = text;
            this.x1 = x1;
            this.y1 = y1;
            this.x2 = x2;
            this.y2 = y2;
        }
    }

    public interface Callback {
        void onResult(List<Line> lines);
    }

    private static final ExecutorService EXECUTOR = Executors.newSingleThreadExecutor();
    private static TextRecognizer recognizer;

    private OcrText() {
    }

    private static synchronized TextRecognizer recognizer() {
        if (recognizer == null) {
            recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS);
        }
        return recognizer;
    }

    /**
     * Bitmap akan di-recycle setelah diproses; pemanggil tidak boleh memakainya lagi.
     */
    public static void recognize(Bitmap bitmap, Callback callback) {
        final TextRecognizer client = recognizer();
        EXECUTOR.execute(() -> {
            try {
                InputImage image = InputImage.fromBitmap(bitmap, 0);
                client.process(image)
                        .addOnSuccessListener(text -> {
                            List<Line> lines = toLines(text, bitmap.getWidth(), bitmap.getHeight());
                            if (!bitmap.isRecycled()) {
                                bitmap.recycle();
                            }
                            callback.onResult(lines);
                        })
                        .addOnFailureListener(e -> {
                            if (!bitmap.isRecycled()) {
                                bitmap.recycle();
                            }
                            callback.onResult(Collections.emptyList());
                        });
            } catch (Throwable t) {
                if (!bitmap.isRecycled()) {
                    bitmap.recycle();
                }
                callback.onResult(Collections.emptyList());
            }
        });
    }

    private static List<Line> toLines(Text text, float width, float height) {
        List<Line> lines = new ArrayList<>();
        if (width <= 0 || height <= 0) {
            return lines;
        }
        for (Text.TextBlock block : text.getTextBlocks()) {
            for (Text.Line line : block.getLines()) {
                Rect box = line.getBoundingBox();
                String value = line.getText();
                if (box == null || value == null || value.trim().isEmpty()) {
                    continue;
                }
                lines.add(new Line(value.trim(),
                        box.left / width, box.top / height,
                        box.right / width, box.bottom / height));
            }
        }
        return lines;
    }
}
