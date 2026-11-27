import id.tipis.app.pdf.PdfBuilder;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;

/**
 * Utilitas pengujian PdfBuilder di JVM (tanpa Android).
 *
 * <pre>
 *   javac -d out app/src/main/java/id/tipis/app/pdf/PdfBuilder.java tools/PdfProbe.java
 *   java -cp out PdfProbe build/probe.pdf 2 A4
 * </pre>
 */
public final class PdfProbe {

    public static void main(String[] args) throws Exception {
        File output = new File(args.length > 0 ? args[0] : "probe.pdf");
        File parent = output.getParentFile();
        if (parent != null && !parent.exists() && !parent.mkdirs()) {
            throw new IllegalStateException("Tidak bisa membuat folder " + parent);
        }

        int pages = args.length > 1 ? Integer.parseInt(args[1]) : 2;
        PdfBuilder.PageMode mode = args.length > 2
                ? PdfBuilder.PageMode.valueOf(args[2].toUpperCase()) : PdfBuilder.PageMode.A4;
        PdfBuilder builder = new PdfBuilder(mode, 24f, "tipis-probe.pdf");

        for (int p = 0; p < pages; p++) {
            BufferedImage image = new BufferedImage(1600, 1100, BufferedImage.TYPE_INT_RGB);
            Graphics2D g = image.createGraphics();
            g.setColor(Color.WHITE);
            g.fillRect(0, 0, 1600, 1100);
            g.setColor(new Color(0x0E1116));
            g.setFont(new Font("SansSerif", Font.BOLD, 66));
            g.drawString("TIPIS - halaman " + (p + 1), 80, 170);
            g.setColor(new Color(0x444B55));
            g.setFont(new Font("SansSerif", Font.PLAIN, 34));
            for (int i = 0; i < 9; i++) {
                g.drawString("Baris teks contoh nomor " + (i + 1)
                        + " untuk menguji keterbacaan hasil kompresi.", 80, 270 + i * 68);
            }
            g.setColor(new Color(0xC9F24B));
            g.fillRoundRect(80, 900, 420, 90, 24, 24);
            g.setColor(new Color(0x0E1116));
            g.setFont(new Font("SansSerif", Font.BOLD, 34));
            g.drawString("100% offline", 120, 962);
            g.dispose();

            ByteArrayOutputStream jpeg = new ByteArrayOutputStream();
            ImageIO.write(image, "jpg", jpeg);
            builder.addPage(jpeg.toByteArray(), image.getWidth(), image.getHeight());
        }

        byte[] pdf = builder.build();
        try (FileOutputStream out = new FileOutputStream(output)) {
            out.write(pdf);
        }
        System.out.println("OK mode=" + mode + " pages=" + pages
                + " bytes=" + pdf.length + " file=" + output.getAbsolutePath());
    }
}
