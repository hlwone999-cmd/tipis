# Riset Singkat — Kenapa TIPIS?

Dokumen ini merangkum temuan yang mendasari PRD. Fokus: bukti permintaan, kelemahan kompetitor, dan alasan model tanpa server.

## 1. Momentum: CPNS 2026

- Pendaftaran CPNS 2026 dibuka **27 November 2026**, dengan **154.052 formasi** (sumber: BKN/SSSCASN, dirangkum detikcom, CNN Indonesia, Antara, 9–27 Nov 2026).
- Portal SSCASN dan portal lamaran lain konsisten meminta unggahan PDF dengan batas ukuran (umumnya 200–500 KB). Ini menciptakan lonjakan kebutuhan musiman yang berulang setiap tahun.

Implikasi: peluncuran tepat pada hari pembukaan memberi hook konten yang sangat kuat dan relevan.

## 2. Permintaan di Play Store

Pencarian `compress pdf offline` (Play Store, 27 Nov 2026) menampilkan 20+ aplikasi khusus, antara lain:

- PDF Compressor — 100KB & 200KB (Pravolt Labs)
- PDF Compressor | Offline (DLM Infosoft)
- Compress It! PDF Compressor
- PDF Small — Compress PDF
- PDF Compressor — Reduce to 1MB
- Offline PDF Compressor (berbayar Rp 18.000)
- iLovePDF

Banyaknya aplikasi khusus (termasuk yang berbayar) menunjukkan permintaan yang terbukti, bukan spekulasi.

## 3. Celah kompetitor

Contoh halaman Play Store *PDF Compressor — 100KB & 200KB* (Pravolt Labs):

| Aspek | Temuan |
|---|---|
| Unduhan | **100+** (kategori sangat kecil) |
| Iklan | "Berisi iklan" |
| Data Safety | Mengumpulkan **aktivitas aplikasi, info performa, ID perangkat**; dibagikan ke pihak ketiga |
| Positioning | Menekankan "100% offline", tetapi tetap memuat iklan & tracking |

Kesimpulan: klaim "offline" sudah dipakai, tetapi **belum dibuktikan**. Pemain yang menang akan memenangkan **kepercayaan**, bukan fitur.

## 4. Mengapa tanpa server/VPS

| Alasan | Dampak |
|---|---|
| Dokumen berisi KTP, ijazah, NPWP | Upload ke server = risiko privasi & kepatuhan |
| Biaya operasional | Rp 0; tidak ada tagihan VPS/bandwidth |
| Kecepatan | Tidak ada antrean upload; proses lokal ≤ beberapa detik |
| Keandalan | Berfungsi di mode pesawat, di daerah sinyal lemah |
| Diferensiasi | Manifest tanpa izin INTERNET = bukti yang bisa diverifikasi |

## 5. Hipotesis viral

1. **Hook masalah konkret** ("portal minta PDF < 200 KB") lebih mudah viral daripada hook fitur ("kompresor PDF").
2. **Bukti privasi yang aneh dan spesifik** ("app ini tidak punya izin internet") memicu komentar & share.
3. **Format demo 20 detik** (foto → PDF → kirim WhatsApp) cocok untuk TikTok/Reels.
4. **Distribusi APK langsung** menghilangkan friksi Play Store dan cocok untuk komunitas Telegram/grup kampus.

## 6. Batasan riset

- Web search API tidak tersedia saat pengerjaan; riset memakai Play Store dan mesin pencari publik via HTTP.
- Angka unduhan bersifat snapshot publik, bukan data internal.
- Belum ada uji pengguna formal; metrik di PRD adalah target, bukan hasil.

## 7. Matriks celah kompetitor (update v1.1)

Dibandingkan tiga pembanding utama di Play Store (27 Nov 2026):

| Fitur | iLovePDF | PDF Small | PDF Compressor 100KB | **TIPIS v1.1** |
|---|---|---|---|---|
| Download | 10 jt+ | 500 rb+ | 100+ | — |
| Harga | Langganan (review: tagihan tak sengaja Rp654 rb) | Gratis + iklan | Gratis + iklan | **Gratis, tanpa iklan** |
| Kompres PDF yang sudah ada | ✅ | ✅ | ✅ | ✅ |
| Target byte presisi (100/200 KB) | Preset | Slider persen | ✅ | ✅ + custom KB |
| Foto → PDF | ✅ | ✅ | ✅ | ✅ |
| Gabung PDF | ✅ | ❌ | ✅ | ✅ (raster, offline) |
| Pisah PDF | ✅ | ❌ | ✅ | ✅ (rentang halaman) |
| Filter hitam-putih / abu-abu | via scan | ❌ | ❌ | ✅ |
| Ukuran halaman A4/F4/Letter/Legal | sebagian | ❌ | ❌ | ✅ |
| Margin & rotasi foto | ✅ | ❌ | sebagian | ✅ |
| Pratinjau hasil | ✅ | ✅ | ✅ | ✅ |
| Ganti nama file | ✅ | ✅ | ✅ | ✅ |
| OCR | ✅ | ❌ | ❌ | ❌ (roadmap) |
| Password / watermark / nomor halaman | ✅ | ❌ | ✅ | ❌ (roadmap) |
| Anotasi / tanda tangan | ✅ | ❌ | ✅ | ❌ (roadmap) |
| Office ↔ PDF / PDF → JPG | ✅ | PDF→JPG? | ✅ | ❌ (roadmap) |
| Klaim 100% offline | ❌ (cloud) | ✅ | ✅ | ✅ **dibuktikan tanpa izin INTERNET** |
| Data dikumpulkan | Info pribadi, aktivitas | Tidak ada | Aktivitas, ID perangkat | **Tidak ada** |
| Ukuran APK | puluhan MB | ~20–30 MB | ~15–20 MB | **2,31 MB** |

### 7.1 Celah yang diambil TIPIS

1. **Kompres PDF lama** — kebutuhan #1 pengguna, sebelumnya tidak ada di TIPIS.
2. **Target byte, bukan persen** — review PDF Small mengeluh hasil blur meski hanya menurunkan 3%; TIPIS memilih kualitas tertinggi yang masih muat target.
3. **Gabung/pisah tanpa upload** — kompetitor melakukannya di cloud atau dengan iklan.
4. **Filter dokumen & ukuran kertas lokal (F4)** — kebutuhan administrasi Indonesia yang jarang disentuh aplikasi luar.
5. **Kepercayaan** — tidak ada langganan, iklan, akun, atau INTERNET; ini jawaban langsung atas review "sudah bayar premium tapi tidak terbuka".

### 7.2 Celah yang belum diambil (dan alasannya)

| Celah | Alasan belum |
|---|---|
| OCR | Butuh model ML (belasan MB) dan waktu proses besar; bertentangan dengan APK 2 MB dan HP 2 GB |
| Password protect | Implementasi kriptografi PDF rawan bug; lebih baik tidak ada daripada salah |
| Watermark / nomor halaman | Nilai tambah kecil untuk pekerjaan "upload berkas"; bisa menyusul |
| Anotasi / tanda tangan | Butuh editor kanvas + model dokumen; di luar cakupan MVP |
| Office ↔ PDF | Butuh engine konversi proprietary/berat |
| Batch kompres banyak file | Bisa ditambahkan setelah mesin antrean stabil |
| PDF → JPG | Mudah secara teknis (PdfRenderer), tetapi belum menjadi prioritas pengguna |

### 7.3 Kelemahan kompetitor yang bisa dieksploitasi di konten

- "Gratis" tetapi iklan menutupi tombol → TIPIS tanpa iklan.
- "Premium" dengan tagihan tak sengaja → TIPIS tidak punya pembelian.
- "Offline" tetapi mengumpulkan ID perangkat → TIPIS tidak punya izin internet.
- APK 20–100 MB → TIPIS 2,31 MB, bisa dikirim lewat WhatsApp.

## 8. Celah "edit PDF" (v1.2)

### 8.1 Workflow yang menyakitkan

Keluhan yang berulang: untuk mengubah satu kata di PDF, orang harus **PDF → Word → edit → PDF**. Masalahnya:

- Tata letak berubah, font hilang, tabel berantakan.
- Butuh aplikasi Office, akun, atau internet.
- File sensitif (KTP, kontrak) diunggah ke layanan konversi.
- Hasil konversi balik ke PDF sering menambah halaman atau mengubah margin.

### 8.2 Siapa yang sudah mengisi celah ini

| Kebutuhan | iLovePDF | Adobe Acrobat | Aplikasi kecil | **TIPIS v1.2** |
|---|---|---|---|---|
| Tambah teks di PDF | ✅ | ✅ | sebagian | ✅ |
| Tanda tangan gambar | ✅ | ✅ | sebagian | ✅ |
| Sorot | ✅ | ✅ | ✅ | ✅ |
| Tutup teks (whiteout) | sebagian | ✅ | ❌ | ✅ |
| Hapus anotasi + undo | ✅ | ✅ | sebagian | ✅ |
| Edit teks asli / reflow | sebagian | ✅ | ❌ | ❌ (overlay) |
| Tabel / gaya Word | ❌ | ❌ | ❌ | ❌ |
| Ekspor DOCX | ✅ | ✅ | ❌ | ❌ |
| 100% offline | ❌ | ❌ | sebagian | ✅ |
| Tanpa langganan | ❌ | ❌ | iklan | ✅ |

### 8.3 Kenapa TIPIS tidak menyalin Word

- Word adalah editor **reflow**: teks mengalir ulang, tabel dan style dihitung. PDF adalah format **fixed-layout**. Menyatukan keduanya butuh mesin layout + DOCX, bukan fitur tambahan.
- Menyalin semua fitur Word akan membuat APK puluhan MB, melanggar posisi TIPIS (2,33 MB, offline, tanpa izin).
- Nilai yang dicari pengguna bukan "Word di dalam PDF", melainkan **tidak perlu convert**.

### 8.4 Celah yang masih terbuka

- Edit teks asli tanpa menutupnya (butuh parser content stream + font).
- Hapus/putar/tambah halaman di editor.
- Komentar, stempel, nomor halaman, watermark.
- Ekspor DOCX/Office.

Semua cocok menjadi roadmap v1.3+ jika ada bukti permintaan dari pengguna.

## Sumber

- https://play.google.com/store/search?q=compress%20pdf%20offline&c=apps
- https://play.google.com/store/apps/details?id=com.pravoltlabs.pdf100kb
- https://play.google.com/store/apps/details?id=com.ilovepdf.www
- https://play.google.com/store/apps/details?id=com.awesomedev.compress_pdf
- https://sscasn.bkn.go.id
- https://www.detik.com/jabar/jabar-gaskeun/d-8770884/pendaftaran-cpns-2026-dibuka-27-november-catat-jadwal-lengkap-seleksinya
- https://www.cnnindonesia.com/edukasi/20261109104913-561-1424845/rekrutmen-cpns-2026-segera-dibuka-catat-jadwal-dan-cara-daftarnya
