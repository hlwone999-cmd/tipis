<p align="center">
  <img src="docs/banner.png" alt="TIPIS — foto jadi PDF tipis, tanpa internet" width="100%">
</p>

<p align="center">
  <a href="https://github.com/hlwone999-cmd/tipis/actions/workflows/android.yml"><img alt="Android CI" src="https://github.com/hlwone999-cmd/tipis/actions/workflows/android.yml/badge.svg"></a>
  <a href="https://github.com/hlwone999-cmd/tipis/releases"><img alt="Release" src="https://img.shields.io/github/v/release/hlwone999-cmd/tipis?color=C9F24B&amp;label=release"></a>
  <img alt="Android 10+" src="https://img.shields.io/badge/Android-10%2B-0E1116?logo=android&amp;logoColor=C9F24B">
  <img alt="APK" src="https://img.shields.io/badge/APK-12.07%20MB-C9F24B?labelColor=0E1116">
</p>

# TIPIS

**Foto jadi PDF tipis. Tanpa internet, tanpa iklan, tanpa akun.**

TIPIS mengubah foto dokumen (KTP, ijazah, struk, tugas) menjadi **satu PDF** dengan ukuran yang bisa ditentukan, **mengompres / menggabung / memisah PDF**, dan **mengedit PDF langsung** (teks, tanda tangan, sorot, tutup teks). Semua diproses di dalam HP: **100 KB, 200 KB, 500 KB, 1 MB, atau custom**.

> Dibuat untuk momen yang bikin panik: portal CPNS/lamaran meminta PDF di bawah 200 KB, file scan-mu 4 MB, dan kamu sedang tidak punya kuota.

---

## Kenapa TIPIS berbeda

| | Aplikasi PDF biasa | TIPIS |
|---|---|---|
| Proses | Upload ke server | **Di HP** |
| Izin | Kamera, storage, internet | **0 izin** |
| Iklan | Ya | **Tidak ada** |
| Akun | Sering wajib | **Tidak perlu** |
| Target ukuran | Perkiraan | **Byte-level, 100/200/500 KB + custom** |
| Ukuran APK | 30–250 MB | **12,07 MB** (termasuk OCR offline) |

**Bukti, bukan klaim:** `AndroidManifest.xml` proyek ini tidak memiliki `android.permission.INTERNET`. Kamu bisa cek sendiri di *Pengaturan → Aplikasi → TIPIS → Izin* — tidak ada izin sistem apa pun.

> Catatan teknis: manifest memuat satu *permission signature* internal bawaan AndroidX (`DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION`) untuk dynamic receiver. Itu bukan izin sistem, tidak meminta akses data, dan tidak tampil di layar izin Android. Tidak ada `INTERNET`, `CAMERA`, maupun izin storage.

---

## Fitur (v1.3)

### Foto → PDF
- Pilih hingga **10 foto** dari galeri atau kamera, atur urutan, hapus, dan **putar 90°** per foto.
- **Target ukuran PDF** presisi: 100 KB / 200 KB / 500 KB / 1 MB / custom (20 KB–100 MB).
- **Ukuran halaman**: Auto, A4, **F4**, Letter, Legal. Margin: tanpa / kecil / normal.
- **Filter dokumen**: warna, abu-abu, hitam-putih, atau cerah.
- **Nama file kustom** dengan sanitasi otomatis.

### Alat PDF (baru di v1.1)
- **Kompres PDF** yang sudah ada ke target byte — tanpa upload.
- **Gabung PDF** (2+ file) dan **pisah PDF** dengan rentang halaman (`1-3, 5`).
- Halaman dirender ulang secara lokal; maksimal 60 halaman per proses.
- **Pratinjau halaman 1** di layar hasil, dirender langsung dari PDF yang tersimpan.

### Edit PDF (v1.2 → v1.5)
- Buka PDF dari **Alat PDF** atau tombol **Edit PDF** di layar hasil — **tanpa batas jumlah halaman**.
- **Ketuk baris teks mana pun** → OCR offline mendeteksi baris itu dan langsung membuka dialog edit. **Tidak perlu blok manual.**
- Teks yang sudah ditambahkan juga bisa diubah dengan mengetuknya.
- **Tambah teks**, **gambar/tanda tangan**, **sorot**, **tutup teks**, **hapus anotasi**, dan **undo**.
- Teks selalu punya **latar putih**, jadi tidak menimpa teks asli secara berantakan.
- Navigasi halaman; simpan sebagai PDF baru di `Download/Tipis/`.

### Tampilan (baru di v1.3)
- **Bottom navigation** Foto / Alat / Riwayat — pindah mode satu ketukan.
- Foto tampil sebagai **filmstrip**; ketuk foto untuk putar, geser, atau hapus.
- **Pengaturan dilipat** dengan ringkasan (`A4 · Normal · Warna`), tidak memenuhi layar.
- Alat PDF berupa **grid 2×2**; riwayat menampilkan **pratinjau halaman 1**.

### Umum
- Hasil disimpan ke **`Download/Tipis/`** lewat MediaStore (tanpa izin storage).
- **Bagikan**, **buka**, **ganti nama**, dan **hapus** dari riwayat.
- 100% offline. Tidak ada analytics, iklan, akun, atau pelacak.

---

## Unduh

APK release tersedia di halaman [Releases](../../releases).

- Android **10+** (API 29) · **12,07 MB** (12.652.085 byte)
- APK ditandatangani; verifikasi dengan `apksigner verify --print-certs tipis-1.5.0.apk`
- SHA-256: `B37B544A21AD0D5D12113DB673506AFBA7DA16D69C975322246589A732A3A19A`

---

## Build sendiri

Prasyarat: **JDK 17**, **Android SDK 34**, Gradle wrapper (sudah disertakan).

```bash
git clone https://github.com/hlwone999-cmd/tipis.git
cd tipis
echo "sdk.dir=/path/ke/Android/Sdk" > local.properties
./gradlew assembleDebug
# APK: app/build/outputs/apk/debug/app-debug.apk
```

Untuk release bertanda tangan, buat `keystore.properties` di root:

```properties
storeFile=/path/ke/release.jks
storePassword=...
keyAlias=...
keyPassword=...
```

lalu `./gradlew assembleRelease`.

---

## Cara kerja (singkat)

```
Foto (Uri)
  └─ BitmapLoader      decode bertahap + koreksi EXIF + batas 2000 px + latar putih
      └─ ImageFilters  warna / abu-abu / hitam-putih / cerah
          └─ JpegCompressor binary search kualitas 28–90, downscale 18% bila perlu
              └─ PdfBuilder  PDF 1.4 minimal, JPEG dimasukkan sebagai /DCTDecode
                  └─ MediaStore  Download/Tipis/tipis-YYYYMMDD-HHmmss.pdf

PDF lama (Uri)
  └─ PdfRenderer       render 1700 px per halaman (bawaan Android)
      └─ ImageFilters + JpegCompressor (target byte yang sama)
          └─ PdfBuilder  halaman baru dengan rasio asli
```

Kenapa tidak memakai `PdfDocument` bawaan Android? Karena ia meng-encode ulang bitmap, sehingga ukuran akhir tidak bisa diprediksi. TIPIS menulis PDF sendiri: byte JPEG yang sudah dikompres dimasukkan apa adanya, overhead hanya struktur PDF (± 0,6 KB/halaman). Hasilnya, target 200 KB benar-benar ≤ 200 KB.

Detail keputusan produk & teknis ada di [docs/PRD.md](docs/PRD.md). Latar belakang pasar ada di [docs/RESEARCH.md](docs/RESEARCH.md).

---

## Struktur repo

```
app/src/main/java/id/tipis/app/
├── MainActivity.java           # foto, target, filter, ukuran halaman
├── PdfToolsActivity.java       # kompres / gabung / pisah PDF
├── ResultActivity.java         # hasil + pratinjau halaman 1
├── HistoryActivity.java        # riwayat, buka, bagikan, ganti nama, hapus
├── PdfEditorActivity.java      # editor anotasi (teks, TTD, sorot, tutup)
├── editor/
│   ├── EditMark.java           # model anotasi (koordinat ternormalisasi)
│   └── PdfEditView.java        # kanvas sentuh + undo
├── pdf/
│   ├── PdfBuilder.java         # penulis PDF minimal (pure Java)
│   ├── JpegCompressor.java     # kompresi ke anggaran byte
│   ├── ImageFilters.java       # abu-abu / hitam-putih / cerah
│   ├── CompressionEngine.java  # orkestrasi foto → PDF
│   └── PdfImportEngine.java    # PDF lama → render → kompres
├── data/PdfStore.java          # MediaStore (tanpa izin)
├── ui/                         # adapter RecyclerView
└── util/                       # EXIF, thumbnail, format, dialog, pratinjau
docs/                           # PRD, riset pasar, pengujian
tools/PdfProbe.java             # uji PdfBuilder di JVM
```

---

## Uji PDF writer

```bash
javac -d out app/src/main/java/id/tipis/app/pdf/PdfBuilder.java tools/PdfProbe.java
java -cp out PdfProbe build/probe.pdf 2 F4
python tools/validate_pdf.py build/probe.pdf
```

Hasilnya PDF dua halaman yang bisa dibuka di viewer standar. Struktur xref diverifikasi dengan parser PDF independen (`pypdf` strict) untuk mode A4, F4, Letter, Legal, dan Auto.

---

## Batasan

- **Editor PDF berbasis anotasi (overlay)**, bukan reflow teks seperti Word. Teks yang diganti ditutup kotak putih lalu ditulis ulang; content stream asli tidak diubah.
- **OCR offline** (ML Kit bundled) dipakai untuk mendeteksi baris teks. Akurasi bisa menurun pada scan buram, tulisan tangan, atau teks sangat kecil.
- **PDF lama di-rasterisasi** saat dikompres/digabung/diedit: teks tidak lagi bisa dicari atau di-copy.
- APK **12,07 MB** karena model OCR ikut dibundel; masih 10–20× lebih kecil dari Adobe Acrobat.
- Alat PDF maksimal **60 halaman** per proses, **10 foto** per PDF. Editor tidak membatasi jumlah halaman.
- Belum ada OCR bahasa non-Latin, password protect, watermark, nomor halaman, tabel, atau ekspor DOCX.
- Belum diuji pada perangkat fisik saat rilis ini dibuat; lihat [docs/TESTING.md](docs/TESTING.md).
- Fokus Android; belum ada versi iOS.

Rencana berikutnya ada di [roadmap PRD](docs/PRD.md#12-roadmap).

---

## Lisensi

MIT — lihat [LICENSE](LICENSE).
