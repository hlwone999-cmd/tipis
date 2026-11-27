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

## Sumber

- https://play.google.com/store/search?q=compress%20pdf%20offline&c=apps
- https://play.google.com/store/apps/details?id=com.pravoltlabs.pdf100kb
- https://sscasn.bkn.go.id
- https://www.detik.com/jabar/jabar-gaskeun/d-8770884/pendaftaran-cpns-2026-dibuka-27-november-catat-jadwal-lengkap-seleksinya
- https://www.cnnindonesia.com/edukasi/20261109104913-561-1424845/rekrutmen-cpns-2026-segera-dibuka-catat-jadwal-dan-cara-daftarnya
