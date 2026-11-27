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

Catatan jaringan: unduhan SDK/Gradle sempat terputus beberapa kali dan dilanjutkan dengan `curl -C -` (resume).

## 2. Uji PDF writer (JVM, tanpa Android)

`PdfBuilder` sengaja tidak memakai kelas Android agar bisa diuji langsung di JVM.

```bash
javac -d out app/src/main/java/id/tipis/app/pdf/PdfBuilder.java tools/PdfProbe.java
java -Djava.awt.headless=true -cp out PdfProbe build/probe-A4.pdf 2 A4
python tools/validate_pdf.py build/probe-A4.pdf
```

Hasil aktual (gambar uji 1600 × 1100, 2 halaman):

| Mode | MediaBox | Status pypdf strict |
|---|---|---|
| A4 | 595 × 842 pt | OK, 2 gambar `/Im0` |
| F4 | 609 × 935 pt | OK |
| Letter | 612 × 792 pt | OK |
| Legal | 612 × 1008 pt | OK |
| Auto | 842 × 579 pt (rasio asli) | OK |

Yang diverifikasi:

- Header `%PDF-1.4` dan trailer `%%EOF`.
- Tabel `xref` dengan offset byte yang benar (pypdf mode `strict=True`).
- Setiap halaman punya `/MediaBox`, satu XObject `/Im0` dengan filter `DCTDecode`.
- Gambar dapat diekstrak kembali pada resolusi asli (1600 × 1100).
- Metadata `/Title`, `/Producer`, `/CreationDate` terbaca.

## 3. Uji APK v1.1.0 (build aktual)

```bash
gradle-8.7/bin/gradle assembleRelease
```

Hasil:

```
BUILD SUCCESSFUL in 5m 59s
app/build/outputs/apk/release/app-release.apk
2.417.564 byte (2,31 MB)
```

| Pemeriksaan | Hasil |
|---|---|
| `aapt dump badging` | `package: id.tipis.app`, `versionName 1.1.0`, `sdkVersion 29`, `targetSdkVersion 34` |
| Launchable activity | `id.tipis.app.MainActivity` |
| Activity baru | `id.tipis.app.PdfToolsActivity` terdaftar, `exported=false` |
| `aapt dump permissions` | Hanya `id.tipis.app.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION` (signature internal AndroidX) |
| `android.permission.INTERNET` | **Tidak ada** |
| Izin CAMERA / storage | **Tidak ada** |
| `apksigner verify` | Lulus |
| Sertifikat SHA-256 | `5d5560c9f2eef23bb71ac6258cf908e3f9ee6195a2a5c050724a77caad9dd08d` |
| `zipalign -c -v 4` | `Verification succesful` |
| SHA-256 APK | `C45AB2FEEF97ABF32857BAEBEC3F67E0F8A148082DA68EC7A9F098423232DE78` |

R8 (`minifyEnabled` + `shrinkResources`) menghasilkan APK 2,31 MB. Enum di `id.tipis.app.pdf.**` dikecualikan dari obfuscation karena namanya dipakai sebagai nilai preferensi.

## 4. Uji alat PDF

**Belum dijalankan pada perangkat** (tidak ada perangkat/emulator). Yang sudah diverifikasi secara tidak langsung:

- `PdfRenderer` dan `ParcelFileDescriptor` tersedia di API 29 (compile & lint lolos).
- PDF output tetap dibuat oleh `PdfBuilder` yang sudah lolos pypdf strict.
- Alur memori satu halaman sekaligus (render → filter → kompres → recycle).
- Batas 60 halaman dan pesan error untuk PDF terkunci sudah diimplementasikan.

Risiko yang masih terbuka sampai diuji di HP:

- Render PDF dari provider tertentu (mis. file di cloud) bisa gagal jika URI tidak seekable — meski file selalu disalin ke cache dulu.
- Kualitas hasil pada target sangat kecil (100 KB untuk banyak halaman).
- `PdfRenderer` bisa melempar `SecurityException` untuk PDF berpassword; sudah ditangkap, tetapi pesannya belum diuji.

## 5. Checklist manual di perangkat

- [ ] Pilih 3 foto → daftar muncul, putar salah satu 90°.
- [ ] Pilih F4 + filter Hitam-putih → PDF jadi, halaman F4.
- [ ] Target 200 KB → ukuran file ≤ 204.800 byte.
- [ ] Custom target 150 KB → PDF ≤ 153.600 byte.
- [ ] Nama file kustom → tersimpan dengan nama itu.
- [ ] Ambil foto kamera (tanpa dialog izin).
- [ ] Alat PDF → Kompres PDF 2 MB ke 200 KB.
- [ ] Alat PDF → Gabung 2 PDF, urutan benar.
- [ ] Alat PDF → Pisah `1-2` dari PDF 5 halaman.
- [ ] PDF berpassword → pesan "terkunci", tidak crash.
- [ ] Pratinjau halaman 1 muncul di layar hasil.
- [ ] Riwayat → ganti nama, bagikan, hapus.
- [ ] Matikan data & Wi-Fi, ulangi semua → tetap berfungsi.
- [ ] Cek Pengaturan → Aplikasi → TIPIS → Izin → kosong.
- [ ] Rotasi layar saat memilih foto → daftar & rotasi tetap.

## 6. Batasan pengujian

- Tidak ada uji instrumentasi/Espresso.
- Uji perangkat nyata wajib sebelum publikasi ke Play Store.
- Hasil kompresi bergantung konten; target byte dijamin oleh algoritme, keterbacaan teks pada target ekstrem perlu evaluasi manual.
- Alat PDF bersifat raster: teks tidak bisa dicari setelah diproses.
