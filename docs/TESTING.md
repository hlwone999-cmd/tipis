# Pengujian

## 1. Lingkungan

| Komponen | Versi |
|---|---|
| OS build | Windows 10/11 x64 |
| JDK | Temurin 17.0.21.1+2 |
| Android SDK | platform 34, build-tools 34.0.0 |
| Gradle | 8.7 (distribusi lokal + wrapper) |
| AGP | 8.5.2 |
| Python (alat uji) | 3.13 |
| pypdf | 7.2.0 |

Catatan jaringan: unduhan SDK/Gradle sempat terputus beberapa kali dan dilanjutkan dengan `curl -C -` (resume). Build final berhasil sepenuhnya offline-cache.

## 2. Uji PDF writer (JVM, tanpa Android)

`PdfBuilder` sengaja tidak memakai kelas Android agar bisa diuji langsung di JVM.

```bash
javac -d out app/src/main/java/id/tipis/app/pdf/PdfBuilder.java tools/PdfProbe.java
java -Djava.awt.headless=true -cp out PdfProbe build/probe.pdf 2
python tools/validate_pdf.py build/probe.pdf
```

Hasil:

```
OK pages=2 bytes=288143
  halaman 1: 595 x 842 pt, gambar ['/Im0']
  halaman 2: 595 x 842 pt, gambar ['/Im0']
OK: build/probe.pdf — 2 halaman, xref valid (pypdf strict)
```

Yang diverifikasi:

- Header `%PDF-1.4` dan trailer `%%EOF`.
- Tabel `xref` dengan offset byte yang benar (pypdf mode `strict=True` menolak offset salah).
- Setiap halaman punya `/MediaBox` A4 dan satu XObject `/Im0` dengan filter `DCTDecode`.
- Gambar dapat diekstrak kembali pada resolusi asli (1600 × 1100).
- Metadata `/Title`, `/Producer`, `/CreationDate` terbaca.

## 3. Uji APK (build aktual)

```bash
gradle-8.7/bin/gradle assembleRelease
```

Hasil build:

```
BUILD SUCCESSFUL in 8m 10s
app/build/outputs/apk/release/app-release.apk
2.360.442 byte (2,25 MB)
```

Verifikasi dengan Android build-tools 34.0.0:

| Pemeriksaan | Hasil |
|---|---|
| `aapt dump badging` | `package: id.tipis.app`, `versionName 1.0.0`, `sdkVersion 29`, `targetSdkVersion 34` |
| Launchable activity | `id.tipis.app.MainActivity` |
| `aapt dump permissions` | Hanya `id.tipis.app.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION` (signature internal AndroidX) |
| `android.permission.INTERNET` | **Tidak ada** |
| Izin CAMERA / storage | **Tidak ada** |
| `apksigner verify` | Lulus |
| Sertifikat SHA-256 | `5d5560c9f2eef23bb71ac6258cf908e3f9ee6195a2a5c050724a77caad9dd08d` |
| `zipalign -c -v 4` | `Verification succesful` |
| SHA-256 APK | `061FC331D97BD5174CA57FF64B85BBC35A8F173530A790FF6113FCA438CC44E7` |

R8 (`minifyEnabled` + `shrinkResources`) menurunkan APK dari 9,57 MB ke 2,25 MB. Build tanpa R8 disimpan sebagai pembanding, bukan artefak rilis.

## 4. Checklist manual di perangkat

Belum dijalankan pada perangkat fisik saat rilis ini dibuat (`adb devices` kosong, tidak ada emulator). Checklist untuk pengujian berikutnya:

- [ ] Pilih 3 foto dari galeri → daftar muncul dengan nomor 1–3.
- [ ] Geser urutan naik/turun → nomor berubah, urutan PDF mengikuti.
- [ ] Ambil foto dari kamera (tanpa dialog izin apa pun).
- [ ] Buat PDF target 200 KB → ukuran file ≤ 204.800 byte.
- [ ] Buka PDF di viewer → 3 halaman, teks terbaca.
- [ ] Bagikan ke WhatsApp → file terkirim.
- [ ] Riwayat menampilkan PDF → buka, bagikan, hapus.
- [ ] Matikan data & Wi-Fi, ulangi semua langkah → tetap berfungsi.
- [ ] Cek Pengaturan → Aplikasi → TIPIS → Izin → tidak ada izin.
- [ ] Rotasi layar saat memilih foto → daftar tetap.
- [ ] Coba 11 foto → muncul pesan maksimal 10.

## 5. Batasan pengujian

- Tidak ada uji instrumentasi/Espresso pada rilis ini.
- Uji perangkat nyata harus dilakukan sebelum publikasi ke Play Store.
- Hasil kompresi bergantung pada konten foto; target byte dijamin oleh algoritme, tetapi keterbacaan teks pada target sangat kecil (mis. 100 KB untuk 10 halaman) perlu evaluasi manual.
- R8 meng-obfuscate kelas internal; `MainActivity` tetap bernama sesuai manifest (diverifikasi lewat `apkanalyzer`).
