package id.tipis.app.pdf;

/** Opsi satu pekerjaan pembuatan/kompresi PDF. */
public final class JobOptions {

    /** 0 = tanpa batas ukuran. */
    public int targetBytes = 200 * 1024;
    public PdfBuilder.PageMode pageMode = PdfBuilder.PageMode.A4;
    public float marginPt = 24f;
    public ImageFilters.Mode filter = ImageFilters.Mode.COLOR;
    /** Nama file tanpa/ dengan .pdf; null = otomatis. */
    public String fileName;

    public JobOptions() {
    }

    public JobOptions(int targetBytes, PdfBuilder.PageMode pageMode, float marginPt,
                      ImageFilters.Mode filter, String fileName) {
        this.targetBytes = targetBytes;
        this.pageMode = pageMode;
        this.marginPt = marginPt;
        this.filter = filter;
        this.fileName = fileName;
    }
}
