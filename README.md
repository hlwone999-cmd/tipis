<p align="center">
  <img src="docs/banner.png" alt="TIPIS — foto jadi PDF tipis, tanpa internet" width="100%">
</p>

<p align="center">
  <a href="https://github.com/hlwone999-cmd/tipis/actions/workflows/android.yml"><img alt="Android CI" src="https://github.com/hlwone999-cmd/tipis/actions/workflows/android.yml/badge.svg"></a>
  <a href="https://github.com/hlwone999-cmd/tipis/releases"><img alt="Release" src="https://img.shields.io/github/v/release/hlwone999-cmd/tipis?color=C9F24B&amp;label=release"></a>
  <img alt="Android 10+" src="https://img.shields.io/badge/Android-10%2B-0E1116?logo=android&amp;logoColor=C9F24B">
  <img alt="APK" src="https://img.shields.io/badge/APK-2.25%20MB-C9F24B?labelColor=0E1116">
</p>

# TIPIS

**Foto jadi PDF tipis. Tanpa internet, tanpa iklan, tanpa akun.**

TIPIS adalah aplikasi Android yang mengubah foto dokumen (KTP, ijazah, struk, tugas) menjadi **satu PDF** dengan ukuran yang bisa ditentukan: **100 KB, 200 KB, 500 KB, 1 MB, atau bebas**. Semua diproses di dalam HP.

> Dibuat untuk momen yang bikin panik: portal CPNS/lamaran meminta PDF di bawah 200 KB, file scan-mu 4 MB, dan kamu sedang tidak punya kuota.

---

## Kenapa TIPIS berbeda

| | Aplikasi PDF biasa | TIPIS |
|---|---|---|
| Proses | Upload ke server | **Di HP** |
| Izin | Kamera, storage, internet | **0 izin** |
| Iklan | Ya | **Tidak ada** |
| Akun | Sering wajib | **Tidak perlu** |
| Target ukuran | Perkiraan | **Byte-level, 100/200/500 KB** |
| Ukuran APK | 30–100 MB | **2,25 MB** |

**Bukti, bukan klaim:** `AndroidManifest.xml` proyek ini tidak memiliki `android.permission.INTERNET`. Kamu bisa cek sendiri di *Pengaturan → Aplikasi → TIPIS → Izin* — tidak ada izin sistem apa pun.

> Catatan teknis: manifest memuat satu *permission signature* internal bawaan AndroidX (`DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION`) untuk dynamic receiver. Itu bukan izin sistem, tidak meminta akses data, dan tidak tampil di layar izin Android. Tidak ada `INTERNET`, `CAMERA`, maupun izin storage.

---

## Fitur (v1.0)

- Pilih hingga **10 foto** dari galeri (Photo Picker) atau kamera.
- **Atur urutan** halaman dan hapus foto sebelum diproses.
- **Target ukuran PDF** presisi: 100 KB / 200 KB / 500 KB / 1 MB / bebas.
- **Ukuran halaman** A4 atau seukuran foto.
- Kompresi adaptif: kualitas JPEG dicari otomatis, dimensi diperkecil bila perlu.
- Hasil disimpan ke **`Download/Tipis/`** lewat MediaStore (tanpa izin storage).
- **Bagikan** ke WhatsApp/email, **buka** di viewer PDF, dan **riwayat** PDF.
- 100% offline. Tidak ada analytics, iklan, atau pelacak.

---

## Unduh

APK release tersedia di halaman [Releases](../../releases).

- Android **10+** (API 29) · **2,25 MB** (2.360.442 byte)
- APK ditandatangani; verifikasi dengan `apksigner verify --print-certs tipis-1.0.0.apk`
- SHA-256: `061FC331D97BD5174CA57FF64B85BBC35A8F173530A790FF6113FCA438CC44E7`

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
      └─ JpegCompressor binary search kualitas 28–90, downscale 18% bila perlu
          └─ PdfBuilder  PDF 1.4 minimal, JPEG dimasukkan sebagai /DCTDecode
              └─ MediaStore  Download/Tipis/tipis-YYYYMMDD-HHmm.pdf
```

Kenapa tidak memakai `PdfDocument` bawaan Android? Karena ia meng-encode ulang bitmap, sehingga ukuran akhir tidak bisa diprediksi. TIPIS menulis PDF sendiri: byte JPEG yang sudah dikompres dimasukkan apa adanya, overhead hanya struktur PDF (± 0,6 KB/halaman). Hasilnya, target 200 KB benar-benar ≤ 200 KB.

Detail keputusan produk & teknis ada di [docs/PRD.md](docs/PRD.md). Latar belakang pasar ada di [docs/RESEARCH.md](docs/RESEARCH.md).

---

## Struktur repo

```
app/src/main/java/id/tipis/app/
├── MainActivity.java          # pilih foto, target, progres
├── ResultActivity.java        # hasil: ukuran, bagikan, buka
├── HistoryActivity.java       # riwayat PDF
├── pdf/
│   ├── PdfBuilder.java        # penulis PDF minimal (pure Java)
│   ├── JpegCompressor.java    # kompresi ke anggaran byte
│   └── CompressionEngine.java # orkestrasi + simpan
├── data/PdfStore.java         # MediaStore (tanpa izin)
├── ui/                        # adapter RecyclerView
└── util/                      # EXIF, thumbnail, format, intent
docs/                          # PRD + riset
tools/PdfProbe.java            # uji PdfBuilder di JVM
```

---

## Uji PDF writer

```bash
javac -d out app/src/main/java/id/tipis/app/pdf/PdfBuilder.java tools/PdfProbe.java
java -cp out PdfProbe build/probe.pdf 2
```

Hasilnya PDF dua halaman yang bisa dibuka di viewer standar. Struktur xref diverifikasi terpisah dengan parser PDF independen saat rilis.

---

## Batasan MVP

- Belum ada OCR (teks belum bisa dicari).
- Belum bisa menggabung/memisah PDF yang sudah ada.
- Maksimal 10 foto per PDF untuk menjaga memori di HP 2 GB.
- Fokus Android; belum ada versi iOS.

Rencana berikutnya ada di [roadmap PRD](docs/PRD.md#12-roadmap).

---

## Lisensi

MIT — lihat [LICENSE](LICENSE).
