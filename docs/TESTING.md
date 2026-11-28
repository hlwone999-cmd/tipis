# Pengujian

## 1. Lingkungan

| Komponen | Versi |
|---|---|
| OS build | Windows 10/11 x64 |
| JDK | Temurin 17.0.21.1+2 |
| Android SDK | platform 34, build-tools 34.0.0 |
| Gradle | 8.7 |
| AGP | 8.5.2 |
| pypdf | 7.2.0 |

## 2. Uji PDF writer (JVM)

```bash
javac -d out app/src/main/java/id/tipis/app/pdf/PdfBuilder.java tools/PdfProbe.java
java -Djava.awt.headless=true -cp out PdfProbe build/probe-A4.pdf 2 A4
python tools/validate_pdf.py build/probe-A4.pdf
```

Hasil (gambar 1600 × 1100, 2 halaman):

| Mode | MediaBox | pypdf strict |
|---|---|---|
| A4 | 595 × 842 pt | OK |
| F4 | 609 × 935 pt | OK |
| Letter | 612 × 792 pt | OK |
| Legal | 612 × 1008 pt | OK |
| Auto | 842 × 579 pt | OK |

Semua halaman memiliki satu XObject `/Im0` dengan filter `DCTDecode`, xref valid, dan metadata terbaca.

## 3. Uji APK v1.5.0

```
BUILD SUCCESSFUL in 11m 04s (full) / 1m 54s (incremental packaging)
12.652.085 byte (12,07 MB)
```

| Pemeriksaan | Hasil |
|---|---|
| Versi | `1.5.0` (versionCode 6), minSdk 29, target 34 |
| Activity | Main, Result, History, PdfTools, PdfEditor |
| Izin | Hanya signature internal AndroidX; **tanpa INTERNET / ACCESS_NETWORK_STATE / CAMERA / storage** |
| OCR | `com.google.mlkit.vision.text` terpaket; native `libmlkit_google_ocr_pipeline.so` arm64 + armv7 |
| `apksigner verify` | Lulus |
| `zipalign -c -v 4` | `Verification succesful` |
| SHA-256 APK | `B37B544A21AD0D5D12113DB673506AFBA7DA16D69C975322246589A732A3A19A` |
| Sertifikat SHA-256 | `5d5560c9f2eef23bb71ac6258cf908e3f9ee6195a2a5c050724a77caad9dd08d` |

R8 + `shrinkResources`; enum `id.tipis.app.pdf.**` dikecualikan dari obfuscation karena namanya dipakai di preferensi.

## 4. Uji editor PDF

**Belum dijalankan pada perangkat.** Yang sudah dipastikan:

- `PdfRenderer` + `ParcelFileDescriptor` dipakai di thread tunggal; halaman dirender satu per satu.
- Ekspor memakai `PdfBuilder` yang sama dengan pipeline yang sudah lolos pypdf strict.
- Koordinat anotasi dinormalisasi (0..1), sehingga tetap proporsional saat layar dan ekspor berbeda ukuran.
- Batas 30 halaman sudah dihapus; editor merender satu halaman per waktu, tetapi PDF sangat besar tetap lebih lama diekspor.
- Undo 30 langkah per halaman, PDF terkunci ditolak dengan pesan.
- `configChanges` mencegah activity dibuat ulang saat rotasi ketika editor terbuka.

Risiko sampai diuji di HP:

- Akurasi sentuh teks/penempatan gambar pada layar kecil.
- Keterbacaan teks hasil ekspor (JPEG q84, sisi 1800 px).
- Penanganan PDF dengan halaman berukuran tidak standar.

## 5. Checklist manual

### Foto → PDF
- [ ] 3 foto, putar salah satu, pilih F4 + hitam-putih.
- [ ] Target 200 KB → ≤ 204.800 byte; custom 150 KB → ≤ 153.600 byte.
- [ ] Nama file kustom tersimpan benar.
- [ ] Kamera tanpa dialog izin.

### Alat PDF
- [ ] Kompres PDF 2 MB → 200 KB.
- [ ] Gabung 2 PDF, urutan benar.
- [ ] Pisah `1-2` dari PDF 5 halaman.
- [ ] PDF berpassword → pesan jelas, tidak crash.

### Editor PDF
- [ ] Buka PDF → tunggu OCR (indikator tidak memblokir) → ketuk satu baris teks.
- [ ] Dialog edit muncul berisi teks baris; ubah → baris lama tertutup, teks baru pas.
- [ ] Ketuk teks tambahan → dialog Ubah teks; ukuran/posisi tetap.
- [ ] Teks baru punya latar putih, tidak menimpa teks asli.
- [ ] OCR pada scan buram → fallback tambah teks, tidak crash.
- [ ] Seret sorot, TTD/gambar, hapus, undo.
- [ ] Buka PDF >30 halaman → semua halaman bisa diedit tanpa pesan batas.
- [ ] Simpan → PDF baru bisa dibuka, anotasi terlihat, jumlah halaman sama.

### Umum
- [ ] Bottom nav Foto ↔ Alat ↔ Riwayat, tidak menumpuk activity (back kembali wajar).
- [ ] Foto: kartu Tambah + thumbnail bernomor, ketuk → aksi putar/geser/hapus.
- [ ] Pengaturan dilipat, ringkasan berubah (`A4 · Normal · Warna`).
- [ ] Alat: grid 2×2, kartu membuka picker yang benar.
- [ ] Riwayat: thumbnail halaman 1 muncul, menu overflow berfungsi.
- [ ] Mode pesawat: semua fitur tetap jalan.
- [ ] Pengaturan → Aplikasi → TIPIS → Izin kosong.
- [ ] Riwayat: buka, bagikan, ganti nama, hapus.

## 6. Batasan pengujian

- Tidak ada uji instrumentasi/Espresso.
- Uji perangkat nyata wajib sebelum Play Store.
- Editor berbasis overlay; teks asli tidak diedit ulang.
- Alat PDF dan editor merasterisasi halaman saat ekspor.
