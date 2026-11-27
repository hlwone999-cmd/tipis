# tools

Utilitas pengembangan, bukan bagian dari APK.

| File | Fungsi |
|---|---|
| `PdfProbe.java` | Membuat PDF contoh dengan `PdfBuilder` di JVM (tanpa Android). |
| `validate_pdf.py` | Memvalidasi PDF dengan `pypdf` mode strict: xref, MediaBox, gambar. |

```bash
# 1. Build PDF contoh
javac -d out app/src/main/java/id/tipis/app/pdf/PdfBuilder.java tools/PdfProbe.java
java -cp out PdfProbe build/probe.pdf 2

# 2. Validasi
pip install pypdf
python tools/validate_pdf.py build/probe.pdf
```

Hasil yang diharapkan:

```
  halaman 1: 595 x 842 pt, gambar ['/Im0']
  halaman 2: 595 x 842 pt, gambar ['/Im0']
OK: build/probe.pdf — 2 halaman, xref valid (pypdf strict)
```
