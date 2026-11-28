# PRD — TIPIS

**Foto jadi PDF tipis, tanpa internet.**

| Field | Value |
|---|---|
| Nama produk | TIPIS |
| Package | `id.tipis.app` |
| Versi dokumen | 1.2 (MVP + alat PDF + editor) |
| Tanggal | 27 November 2026 |
| Platform | Android 10+ (API 29), target SDK 34 |
| Model distribusi | APK mandiri via GitHub Releases (tanpa server, tanpa VPS) |
| Status | Siap dibangun |

---

## 1. Ringkasan Eksekutif

TIPIS adalah aplikasi Android ringan yang mengubah **foto dokumen menjadi satu file PDF** dengan **ukuran yang bisa ditentukan persis** (100 KB, 200 KB, 500 KB, 1 MB, atau tanpa batas). Seluruh proses — membaca foto, memutar sesuai EXIF, mengompres, menyusun PDF, menyimpan — terjadi **di dalam HP**. Aplikasi **tidak memiliki izin INTERNET sama sekali**, sehingga secara teknis mustahil mengunggah dokumen pengguna ke mana pun.

Nilai jual utama bukan " aplikasi PDF ke-1000", melainkan kombinasi tiga hal yang jarang ada bersamaan:

1. **Target ukuran byte yang benar-benar dipatuhi** (bukan perkiraan "kualitas rendah").
2. **Nol izin, nol iklan, nol akun, nol server** — dapat diverifikasi pengguna lewat halaman izin Android.
3. **Alur 3 langkah** yang selesai di bawah 30 detik untuk 1–5 foto.

---

## 2. Latar Belakang & Riset Pasar

### 2.1 Momen pasar (why now)

- Pendaftaran **CPNS 2026 dibuka 27 November 2026** dengan **154.052 formasi** (BKN). Portal SSCASN memberlakukan batas ukuran unggah berkas (umumnya PDF ≤ 200–500 KB). Lonjakan pencarian "kompres PDF 200 KB" mengikuti pola tahunan ini.
- Pencarian Play Store untuk "compress pdf offline" menampilkan **20+ aplikasi**; permintaan nyata, tetapi hampir semuanya:
  - menampilkan iklan (mis. *PDF Compressor — 100KB & 200KB* oleh Pravolt Labs, berlabel "Berisi iklan", baru **100+ unduhan**),
  - mencantumkan pengumpulan **Aktivitas aplikasi, info performa, dan ID perangkat** pada Data Safety,
  - meminta izin berlebihan dan/atau akun.
- Artinya: **permintaan tinggi, kepercayaan rendah**. Pemain besar (iLovePDF, CamScanner) kuat, tetapi berat, berlangganan, dan berbasis cloud.

### 2.2 Masalah pengguna (jobs to be done)

> "Saya harus mengunggah KTP/ijazah/skripsi sebagai PDF di portal yang menolak file di atas 200 KB. Saya sedang di warnet/kuota pas-pasan/tidak yakin data saya aman. Saya butuh selesai dalam 2 menit, sekarang."

Rasa sakit berlapis:

| Lapisan | Keluhan nyata |
|---|---|
| Teknis | File hasil scan HP 2–5 MB; portal menolak; kompresor online menurunkan kualitas teks sampai tidak terbaca |
| Kepercayaan | Dokumen KTP/ijazah diunggah ke server asing; tidak tahu disimpan berapa lama |
| Ekonomi | Kuota internet, langganan, iklan yang menutupi tombol |
| Waktu | Alur 6–8 langkah, harus daftar akun, watermark |

### 2.3 Persona utama

1. **Pelamar CPNS/kerja** (18–35 th) — butuh PDF < 200 KB hari ini, sering di HP kelas menengah.
2. **Mahasiswa** — mengumpulkan tugas/laporan sebagai PDF, kuota terbatas.
3. **UMKM & freelancer** — mengirim invoice/KTP/ NPWP ke klien lewat WhatsApp.
4. **Orang tua/wali** — mengurus berkas sekolah anak, tidak paham tools online.

### 2.4 Kompetitor & celah

| Kompetitor | Kekuatan | Celah yang diambil TIPIS |
|---|---|---|
| iLovePDF | Brand, fitur lengkap | Berat, butuh internet, akun, batas gratis |
| CamScanner | OCR, scanning bagus | Watermark/iklan, cloud, izin banyak |
| PDF Compressor (Pravolt dkk.) | Keyword tepat | Iklan, data tracking, unduhan kecil, UI generik |
| "Kompres PDF online" (web) | Tanpa instalasi | Harus upload dokumen sensitif, iklan, kuota |

**Posisi TIPIS:** "PDF tipis, di HP kamu, bukan di server orang."

---

## 3. Tujuan & Metrik

### 3.1 Tujuan produk

- Menyelesaikan pekerjaan "foto → PDF ≤ target" dalam **≤ 3 langkah** dan **≤ 30 detik** untuk 1 halaman.
- Membuktikan janji privasi secara **teknis** (tanpa permission INTERNET), bukan sekadar copywriting.

### 3.2 Metrik keberhasilan (pasca-rilis)

| Metrik | Target 30 hari |
|---|---|
| Activation (pilih foto → PDF jadi) | ≥ 70% |
| Median waktu sampai PDF jadi | ≤ 20 detik (3 halaman) |
| Share rate (bagikan hasil) | ≥ 25% |
| Retensi D7 | ≥ 15% |
| Crash-free sessions | ≥ 99,5% |
| Rasio APK terunduh → aktif | ≥ 60% |

### 3.3 Metrik viral (leading indicators)

- Jumlah share sheet yang dibuka per pengguna.
- Konten UGC (TikTok/Reels) yang memakai hook "PDF 200 KB tanpa internet".
- K-factor organik dari tautan GitHub Release + kata kunci "CPNS".

---

## 4. Lingkup MVP

### 4.1 Must have

| ID | Fitur |
|---|---|
| F-01 | Pilih beberapa foto dari galeri (Photo Picker / dokumen) |
| F-02 | Ambil foto langsung dari kamera (tanpa izin CAMERA) |
| F-03 | Daftar foto: thumbnail, ukuran asli, urutan, hapus, geser naik/turun |
| F-04 | Target ukuran: **100 KB, 200 KB, 500 KB, 1 MB, Tanpa batas** |
| F-05 | Ukuran halaman: **A4** atau **seukuran foto** |
| F-06 | Kompresi adaptif per halaman (binary search kualitas JPEG + downscale) |
| F-07 | Susun PDF multi-halaman dengan JPEG asli (tanpa re-encode) |
| F-08 | Simpan otomatis ke `Download/Tipis/` (MediaStore, tanpa izin) |
| F-09 | Layar hasil: ukuran final, jumlah halaman, buka, bagikan |
| F-10 | Riwayat PDF yang dibuat (buka, bagikan, hapus) |
| F-11 | Layar/dialog "Privasi": jelaskan nol izin & nol internet |
| F-12 | Progress nyata per halaman + penanganan error yang manusiawi |

### 4.2 Should have (v1.1)

- Nama file kustom.
- Mode hitam-putih (hemat ukuran untuk dokumen teks).
- Deteksi tepi dokumen sederhana (crop manual 4 titik).
- Widget "PDF terakhir".

### 4.3 Won't have (MVP)

- OCR / teks yang bisa dicari.
- Gabung/pisah PDF yang sudah ada (butuh parser PDF; menambah risiko & ukuran).
- Cloud sync, akun, login.
- Watermark, langganan, iklan.
- iOS.

---

## 5. Alur Pengguna

```
Buka app
  └─ (kosong) "Tambah foto" ──► Galeri / Kamera
        └─ daftar foto (urut, hapus, geser)
              └─ pilih target 200 KB (default)
                    └─ "Buat PDF"
                          ├─ progress halaman 1..N
                          └─ Hasil: "PDF 187 KB · 3 halaman"
                                ├─ Bagikan (WhatsApp, email, dll.)
                                ├─ Buka
                                └─ Riwayat
```

**Prinsip UX:** satu layar utama, tanpa onboarding, tanpa login, tanpa pop-up izin. Tombol utama selalu terlihat (sticky bottom bar).

---

## 6. Persyaratan Fungsional

### FR-01 — Menambah foto
- **Given** pengguna menekan "Tambah foto", **when** memilih 1–10 gambar, **then** gambar muncul di daftar dengan nomor halaman berurutan.
- Batas: maksimal 10 foto per PDF (cegah OOM di HP 2 GB); pesan jelas bila melebihi.
- Format: JPEG/PNG/WebP/HEIC (sesuai dukungan decoder sistem). Gambar > 25 MP diperkecil saat decode (`inSampleSize`) — tidak pernah memuat bitmap penuh ke RAM.

### FR-02 — Kamera
- Memakai `ACTION_IMAGE_CAPTURE` + FileProvider ke cache.
- **Tidak** mendeklarasikan izin CAMERA; aplikasi kamera sistem menangani izinnya.
- Hasil langsung masuk daftar.

### FR-03 — Urutan & hapus
- Tombol ↑/↓ menukar posisi; nomor halaman diperbarui.
- Hapus langsung dengan tombol (tanpa dialog) karena foto mudah ditambahkan lagi.
- Empty state muncul kembali bila daftar kosong.

### FR-04 — Target ukuran
- Pilihan tunggal, default **200 KB**.
- Target adalah **ukuran file PDF final**, bukan per gambar.
- Label bantuan: "Target = ukuran total PDF. Tipis akan menurunkan kualitas otomatis agar muat."

### FR-05 — Kompresi adaptif
- Anggaran per halaman = `(target - overheadStruktur) / jumlahHalaman`, overhead ≈ 3 KB/halaman.
- Untuk setiap halaman: decode → koreksi rotasi EXIF → batasi sisi terpanjang 2000 px → binary search kualitas JPEG 30–90 → jika kualitas 30 masih melebihi anggaran, perkecil dimensi 18% dan ulangi (maks. 4 kali, minimum sisi 700 px).
- Mode "Tanpa batas": kualitas 85, sisi terpanjang 2600 px.
- **Jaminan:** setelah PDF selesai, bila ukuran > target, ulangi sekali dengan anggaran 88%; bila masih > target, tampilkan ukuran sebenarnya (transparan) dan beri saran target lebih besar.
- Kualitas minimum yang dapat diterima: teks A4 masih terbaca pada 150 dpi.

### FR-06 — Penyusunan PDF
- Penulis PDF minimal (pure Java) dengan stream **DCTDecode** — byte JPEG yang sudah dikompres dimasukkan apa adanya, sehingga ukuran final dapat diprediksi dan kualitas tidak turun dua kali.
- Halaman A4: 595 × 842 pt, margin 24 pt, gambar di tengah, rasio dipertahankan, latar putih.
- Mode "Seukuran foto": MediaBox mengikuti rasio gambar (sisi terpanjang 842 pt).
- Metadata: `/Title`, `/Producer (TIPIS)`, `/CreationDate`.
- Output valid: header, xref table, trailer benar (diuji dengan parser PDF).

### FR-07 — Penyimpanan
- Simpan ke `Downloads/Tipis/tipis-YYYYMMDD-HHmm.pdf` via MediaStore (API 29+), **tanpa izin penyimpanan**.
- Nama bentrok ditangani MediaStore (suffix `(1)`).
- Tidak ada file sementara yang tertinggal (cache kamera dibersihkan).

### FR-08 — Layar hasil
- Menampilkan: nama file, ukuran final (format id-ID), jumlah halaman, target tercapai/tidak.
- Aksi: **Bagikan** (`ACTION_SEND`, `application/pdf`), **Buka** (`ACTION_VIEW`), **Selesai**.
- Jika tidak ada aplikasi pembuka PDF, tampilkan toast, bukan crash.

### FR-09 — Riwayat
- Query MediaStore untuk `RELATIVE_PATH LIKE 'Download/Tipis/%'`.
- Item: nama, ukuran, tanggal, aksi buka/bagikan/hapus.
- Hapus memakai `ContentResolver.delete` untuk file milik app.

### FR-10 — Privasi
- Manifest **tidak** memuat `android.permission.INTERNET`.
- Tidak ada SDK analytics/ads.
- Dialog privasi memuat kalimat: "Aplikasi ini tidak punya izin internet. Dokumenmu tidak bisa keluar dari HP ini."

### FR-11 — Error handling
- File hilang/tidak bisa dibaca → tandai halaman gagal, lanjutkan halaman lain, tampilkan ringkasan.
- Ruang penyimpanan habis → pesan actionable.
- Proses dibatalkan (app ke background lama) → state dipertahankan selama proses berjalan di executor; UI kembali ke keadaan semula bila gagal.

---

## 7. Persyaratan Non-Fungsional

| Aspek | Target |
|---|---|
| Ukuran APK | ≤ 5 MB (tercapai: 2,25 MB) |
| Waktu buka app | ≤ 1,5 detik (cold start, HP 2 GB RAM) |
| Memori puncak | ≤ 180 MB saat memproses 10 halaman 12 MP |
| Offline | 100% fitur inti tanpa jaringan; tidak ada permission INTERNET |
| Izin | 0 runtime permission |
| Aksesibilitas | contentDescription pada semua ikon, target sentuh ≥ 48dp, kontras AA |
| Bahasa | Indonesia (utama), istilah teknis diminimalkan |
| Kompatibilitas | Android 10–15, layar 360dp–600dp |
| Keamanan | Tidak menulis log berisi nama file/isi dokumen |

---

## 8. Arsitektur Teknis (tanpa server)

```
UI (Activity + XML, Material Components)
   │
   ├── MainActivity ──► PhotoAdapter (RecyclerView)
   ├── ResultActivity
   └── HistoryActivity
   │
Domain
   ├── CompressionEngine (ExecutorService, progress callback)
   ├── ImageProcessor (decode, EXIF rotate, downscale)
   └── PdfBuilder (pure Java, JPEG/DCTDecode, xref)
   │
Platform
   ├── ContentResolver (baca foto)
   ├── MediaStore.Downloads (simpan & riwayat)
   └── FileProvider (kamera & share)
```

**Keputusan penting**

1. **Tanpa library PDF pihak ketiga.** `android.graphics.pdf.PdfDocument` akan meng-encode ulang bitmap (ukuran tidak terkendali). Penulis PDF sendiri + DCTDecode memberi kontrol byte-level.
2. **Tanpa Room/DataStore.** Riwayat = MediaStore; preferensi target disimpan di `SharedPreferences`.
3. **Tanpa DI/framework.** Satu modul, Java, dependensi minimal (AppCompat, Material, RecyclerView, ExifInterface).
4. **Tanpa server/VPS.** Distribusi APK via GitHub Releases. Tidak ada backend, tidak ada akun.

---

## 9. Desain & Brand

- **Nama:** TIPIS — "tipis" = kecil/ringan, mudah diingat, bahasa sehari-hari.
- **Logo:** lembar kertas terlipat dengan panah ke bawah, di atas kotak lime.
- **Warna:** Ink `#0E1116`, Paper `#F7F5EF`, Lime `#C9F24B`, Muted `#6B7280`, Danger `#E5484D`.
- **Tipografi:** sans-serif tebal untuk judul, ukuran besar; teks bantuan 13–14 sp.
- **Nada bicara:** jujur, ringkas, sedikit percaya diri. Contoh: "Tanpa upload. Tanpa iklan. Tanpa akun." Bukan "revolusioner".
- **Prinsip visual:** kartu besar, sudut 24dp, ruang lega, satu aksen warna, tanpa gradien ramai.

---

## 10. Rencana Rilis

1. Build APK release (signed, minify off untuk stabilitas MVP).
2. Publikasi source + PRD + APK di GitHub Releases (`v1.0.0`).
3. Konten peluncuran (organic):
   - Hook 1: "CPNS dibuka hari ini. Portal minta PDF di bawah 200 KB? Ini app-nya, tanpa internet."
   - Hook 2: "Cek izin app ini: nggak ada izin internet. Dokumenmu nggak bisa keluar HP."
   - Demo 20 detik: 5 foto → pilih 200 KB → PDF 187 KB → share WhatsApp.
4. Kanal: TikTok/Reels, grup Telegram CPNS, komunitas kampus, Threads/X.
5. Tidak ada iklan berbayar di MVP; fokus pada bukti sosial & kata kunci.

---

## 11. Risiko & Mitigasi

| Risiko | Dampak | Mitigasi |
|---|---|---|
| Target ukuran tidak tercapai pada foto sangat detail | Pengguna kecewa | Downscale bertahap + tampilkan ukuran sebenarnya & saran target |
| OOM di HP 2 GB | Crash | Decode bertahap, satu halaman sekaligus, batas 10 foto |
| PDF tidak terbuka di beberapa viewer | Kepercayaan hilang | Uji xref/stream dengan parser independen; struktur PDF 1.4 konservatif |
| Foto HEIC tidak terbaca di perangkat lama | Gagal | Tangkap error per halaman, beri pesan; fallback minta JPEG |
| Nama "Tipis" sudah dipakai | Branding | Cek sebelum publikasi Play; package unik `id.tipis.app` |
| Klaim "offline" diragukan | Konversi turun | Bukti teknis: manifest tanpa INTERNET, bisa dicek di pengaturan Android |

---

## 12. Roadmap

- **v1.0** — MVP di dokumen ini.
- **v1.1** — Mode hitam-putih, crop manual, nama file kustom, widget.
- **v1.2** — Gabung/pisah PDF (parser sendiri, tetap offline), kompres PDF yang sudah ada.
- **v2.0** — OCR offline (ML Kit bundled) → PDF teks yang bisa dicari.

---

## 13. Definisi Selesai (DoD)

- [x] APK release ter-build (v1.1.0, 2,31 MB), lolos `apksigner` dan `zipalign`.
- [x] Manifest tanpa `INTERNET` dan tanpa runtime permission.
- [x] Penulis PDF menghasilkan file valid di 5 mode halaman (pypdf strict).
- [ ] Target 200 KB diuji pada perangkat fisik (belum ada perangkat saat build).
- [x] Riwayat, buka, bagikan, hapus, ganti nama terimplementasi.
- [x] Kompres/gabung/pisah PDF terimplementasi (uji perangkat tertunda).
- [x] Source, PRD, dan APK dipublikasikan di GitHub (release v1.1.0).

---

## 14. Pembaruan v1.1 — Alat PDF & Opsi Dokumen

Rilis ini menutup celah terbesar v1.0: TIPIS sebelumnya hanya bisa membuat PDF dari foto, bukan mengolah PDF yang sudah ada.

### 14.1 Fitur baru

| ID | Fitur | Perilaku |
|---|---|---|
| FR-12 | **Kompres PDF** | Pilih PDF → target 100/200/500 KB/1 MB/custom → PDF baru ≤ target. Halaman dirender ulang (raster) memakai `PdfRenderer` + `PdfBuilder`, sehingga teks tidak lagi bisa dicari. |
| FR-13 | **Gabung PDF** | Pilih 2+ PDF → satu PDF berurutan. Maksimal 60 halaman per proses. |
| FR-14 | **Pisah PDF** | Pilih PDF → masukkan rentang (`1-3, 5`) → PDF baru hanya berisi halaman itu. |
| FR-15 | **Ukuran halaman** | Auto, A4, F4 (215×330 mm), Letter, Legal. F4 untuk kebutuhan dokumen Indonesia. |
| FR-16 | **Margin** | Tanpa (0 pt), Kecil (12 pt), Normal (24 pt). |
| FR-17 | **Filter** | Warna, Abu-abu, Hitam-putih (threshold), Cerah (kontras). |
| FR-18 | **Target custom** | Input KB (20–102.400) dengan validasi. |
| FR-19 | **Nama file** | Nama kustom, ekstensi `.pdf` otomatis, sanitasi karakter ilegal. |
| FR-20 | **Rotasi per foto** | Tombol putar 90° pada tiap item; ikut tersimpan saat layar diputar. |
| FR-21 | **Pratinjau hasil** | Halaman 1 dirender dari PDF yang baru disimpan (`PdfRenderer`) — sekaligus bukti file bisa dibuka. |
| FR-22 | **Ganti nama di riwayat** | Update `DISPLAY_NAME` MediaStore tanpa izin storage. |

### 14.2 Batasan teknis yang disengaja

- **PDF lama di-rasterisasi.** Ukuran byte hanya bisa dijamin jika halaman menjadi gambar. Teks tidak bisa dicari/di-copy. Ini ditulis jelas di layar Alat PDF, bukan disembunyikan.
- **Maksimal 60 halaman** per proses untuk menjaga RAM di perangkat 2 GB.
- **PDF terkunci kata sandi** belum didukung; pesan error menjelaskan.
- Ukuran halaman asli dipertahankan pada alat PDF (mode Auto), karena mengubahnya bisa merusak tata letak dokumen.

### 14.3 Alur alat PDF

```
Alat PDF
 ├─ Kompres PDF → pilih 1 PDF → target/filter → PDF baru
 ├─ Gabung PDF  → pilih 2+ PDF → urutan sesuai pilihan → satu PDF
 └─ Pisah PDF   → pilih 1 PDF → "1-3, 5" → PDF baru
        └─ progress per halaman → hasil + pratinjau → bagikan
```

### 14.4 Non-goals v1.1

OCR, password protect, watermark, nomor halaman, anotasi, tanda tangan, konversi Office, PDF → JPG, dan batch kompres. Alasan ada di [RESEARCH.md §7.2](RESEARCH.md#72-celah-yang-belum-diambil-dan-alasannya).

---

## 15. Pembaruan v1.2 — Edit PDF langsung

Masalah yang disasar: orang punya PDF, ingin mengubah sedikit (isi form, tanda tangan, koreksi), tetapi harus convert ke Word dulu — dan hasilnya sering berantakan.

### 15.1 Fitur

| ID | Fitur | Perilaku |
|---|---|---|
| FR-23 | **Buka di editor** | Dari Alat PDF atau tombol Edit di layar hasil. Tanpa batas jumlah halaman. |
| FR-24 | **Tambah teks** | Ketuk halaman → tulis teks → ditempel di titik itu. Ukuran mengikuti lebar halaman. |
| FR-25 | **Gambar / tanda tangan** | Pilih gambar (foto TTD) → ketuk halaman → ditempel dengan lebar 40% halaman. |
| FR-26 | **Sorot** | Seret kotak → highlight kuning transparan. |
| FR-27 | **Tutup teks (whiteout)** | Seret kotak putih untuk menutup teks lama, lalu tambahkan teks baru di atasnya. |
| FR-28 | **Hapus anotasi + undo** | Ketuk anotasi untuk menghapus; undo hingga 30 langkah per halaman. |
| FR-29 | **Simpan** | Semua halaman + anotasi disusun menjadi PDF baru (raster, kualitas 84) dan disimpan ke `Download/Tipis/`. |

### 15.2 Keputusan produk: bukan clone Microsoft Word

Menyalin seluruh Word berarti membangun editor rich-text dengan reflow, tabel, style, header/footer, track changes, dan mesin DOCX — proyek berbulan-bulan, APK puluhan MB, dan tetap tidak menyelesaikan masalah utama: **PDF-nya sudah jadi dan tata letaknya harus dipertahankan**.

Yang dibutuhkan 80% pengguna:
1. Mengisi form/kertas kosong.
2. Menandatangani.
3. Mengoreksi kecil (tutup teks salah, tulis ulang).
4. Menyorot bagian penting.

Editor overlay memenuhi keempatnya, 100% offline, tanpa mengubah tata letak asli.

### 15.3 Batasan yang disengaja

- Teks asli tidak diedit ulang (tidak ada reflow); gunakan whiteout + teks baru.
- Ekspor merasterisasi halaman (konsekuensi dari pipeline PDF yang sama).
- Belum ada hapus/putar/tambah halaman di editor — gunakan Pisah/Gabung.
- Belum ada tabel, komentar, tanda tangan digital tersertifikasi, atau ekspor DOCX.

### 15.4 DoD v1.2

- [x] APK v1.2.0 ter-build (2,33 MB), lolos `apksigner` + `zipalign`.
- [x] `PdfEditorActivity` terdaftar, tanpa izin INTERNET.
- [x] Teks/gambar/sorot/tutup/undo tersimpan ke PDF baru.
- [ ] Uji sentuh & ekspor editor di perangkat fisik (belum ada perangkat).
- [x] Source, PRD, dan APK dipublikasikan (release v1.2.0).

---

## 16. Pembaruan v1.3 — UI/UX & navigasi

Masalah: semua fitur bertumpuk di satu halaman panjang, pindah ke Alat PDF lewat ikon kecil, dan setiap foto menampilkan empat tombol aksi.

### 16.1 Information architecture

```
Bottom navigation
├── Foto     : alur utama foto → PDF
├── Alat     : kompres / gabung / pisah / edit
└── Riwayat  : PDF tersimpan
```

### 16.2 Perubahan

- **Bottom nav** di ketiga layar utama; perpindahan tanpa menumpuk activity (`CLEAR_TOP`).
- **Foto**:
  - Filmstrip horizontal: kartu "Tambah" + thumbnail bernomor.
  - Ketuk foto → dialog aksi (Putar 90°, Geser kiri/kanan, Hapus) — menghilangkan 4 ikon per baris.
  - **Pengaturan dilipat** (ukuran halaman, margin, filter, nama file) dengan ringkasan selalu terlihat.
  - CTA ringkas: ringkasan + tombol Buat PDF dalam satu baris.
- **Alat PDF**: grid 2×2 dengan ikon, target & filter di bawah; tanpa tombol back (tab).
- **Riwayat**: thumbnail halaman 1, menu overflow (bagikan / ganti nama / hapus) menggantikan tiga ikon.
- **Konsistensi**: header, kartu radius 20 dp, jarak 20 dp, pill status, overlay progres yang sama.

### 16.3 Prinsip

1. Satu layar = satu pekerjaan utama.
2. Aksi sekunder disembunyikan sampai dibutuhkan.
3. Status penting (target, jumlah halaman, ringkasan opsi) selalu terlihat.
4. Tidak ada izin atau jaringan baru; perubahan murni UI.

### 16.4 DoD v1.3

- [x] APK v1.3.0 ter-build (2,39 MB), `apksigner` + `zipalign` lulus.
- [x] Bottom nav berfungsi di Foto/Alat/Riwayat.
- [x] Filmstrip, aksi foto, pengaturan dilipat, grid alat, thumbnail riwayat terimplementasi.
- [ ] Uji sentuh & perpindahan tab di perangkat fisik (belum ada perangkat).
- [x] Source & APK dipublikasikan (release v1.3.0).

---

## 17. Pembaruan v1.4 — Edit teks & tanpa batas halaman

### 17.1 Masalah yang diperbaiki

1. **Batas 30 halaman** di editor dihapus. Editor merender satu halaman pada satu waktu, sehingga tidak perlu cap; PDF besar hanya lebih lama diekspor.
2. **Teks tambahan bisa diubah**: ketuk teks yang sudah ditempel dengan tool **Teks** → dialog edit muncul dengan isi lama.
3. **Ganti teks asli**: tool **Ganti** → seret kotak di atas teks lama → area ditutup putih → tulis teks pengganti. Teks pengganti menyesuaikan ukuran kotak.
4. **Bug teks menimpa**: setiap teks (baru maupun pengganti) kini digambar di atas **latar putih** dan di-clip ke kotaknya, sehingga tidak lagi bertumpuk dengan teks asli.

### 17.2 Batasan yang tetap ada

- Ini tetap **overlay**, bukan penulisan ulang content stream PDF. Teks asli di bawah kotak putih tidak berubah; hasil akhir secara visual sudah tergantikan.
- Mengedit teks asli tanpa menutupnya (reflow) memerlukan parser PDF + font embedding; di luar cakupan versi ini.
- Ekspor tetap merasterisasi halaman.

### 17.3 DoD v1.4

- [x] APK v1.4.0 ter-build (2,40 MB), `apksigner` + `zipalign` lulus.
- [x] Tidak ada lagi konstanta batas halaman di editor.
- [x] Teks tambahan bisa diedit; tool Ganti + latar putih terimplementasi.
- [ ] Uji sentuh edit teks & PDF >30 halaman di perangkat fisik (belum ada perangkat).
- [x] Source & APK dipublikasikan (release v1.4.0).

---

## 18. Pembaruan v1.5 — Ketuk teks langsung (OCR)

Permintaan: jangan menyuruh pengguna memblok teks dulu; tiru alur edit Acrobat — ketuk teks, ubah, selesai.

### 18.1 Perubahan

- **OCR offline** memakai ML Kit `text-recognition` (model bundled, 100% offline, tanpa INTERNET).
- Saat halaman dibuka, editor menjalankan OCR di latar belakang dan menyimpan kotak tiap **baris teks**.
- **Ketuk baris teks** → dialog edit terbuka dengan teks baris tersebut → simpan → baris ditutup putih dan teks baru ditulis pas di kotaknya.
- Teks yang sudah ditambahkan TIPIS tetap bisa diedit dengan mengetuknya (prioritas di atas OCR).
- Tool **Ganti** manual tetap ada sebagai fallback untuk teks yang tidak terdeteksi (tulisan tangan, scan buram).
- APK naik dari 2,4 MB menjadi **12,07 MB** karena library + model OCR native; `INTERNET` dan `ACCESS_NETWORK_STATE` tetap dihapus dari manifest.

### 18.2 Batasan

- OCR bukan pembacaan content stream: penggantian tetap overlay (tutup + tulis), bukan mengubah teks asli di dalam PDF.
- Akurasi OCR bergantung kualitas halaman; teks sangat kecil/tulisan tangan bisa gagal dan jatuh ke mode tambah teks.
- Model OCR Latin; bahasa non-Latin belum didukung.
- OCR menambah waktu proses saat halaman dibuka (biasanya < 2 detik).

### 18.3 DoD v1.5

- [x] APK v1.5.0 ter-build (12,07 MB), `apksigner` + `zipalign` lulus.
- [x] Manifest tanpa INTERNET / ACCESS_NETWORK_STATE; hanya permission signature AndroidX.
- [x] OCR bundled + tap-to-edit terimplementasi, fallback tambah teks.
- [ ] Uji OCR pada scan asli & dokumen digital di perangkat fisik (belum ada perangkat).
- [x] Source & APK dipublikasikan (release v1.5.0).
