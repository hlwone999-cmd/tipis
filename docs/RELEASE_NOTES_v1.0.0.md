# Catatan Rilis — TIPIS v1.0.0

**Tanggal:** 27 November 2026
**APK:** `tipis-1.0.0.apk`
**Minimum:** Android 10 (API 29)
**Ukuran:** 2,25 MB (2.360.442 byte)

## Yang baru

Rilis pertama. Fokus pada satu pekerjaan: **foto → PDF dengan ukuran yang bisa ditentukan, sepenuhnya offline.**

- Pilih sampai 10 foto dari galeri atau kamera.
- Atur urutan halaman dan hapus foto.
- Target PDF: **100 KB / 200 KB / 500 KB / 1 MB / bebas**.
- Ukuran halaman: **A4** atau **seukuran foto**.
- Kompresi adaptif yang mengutamakan kualitas tertinggi yang masih muat target.
- Simpan otomatis ke `Download/Tipis/`.
- Bagikan, buka, dan kelola riwayat PDF.
- **Tanpa izin internet** dan **tanpa izin sistem** — bisa diverifikasi di pengaturan Android.

## Cara install

1. Unduh `tipis-1.0.0.apk` dari halaman ini.
2. Buka file → *Install* (izinkan "Install unknown apps" untuk browser/file manager jika diminta).
3. Buka TIPIS → tambah foto → pilih 200 KB → **Buat PDF**.

## Verifikasi

```bash
sha256sum tipis-1.0.0.apk                       # Linux
certutil -hashfile tipis-1.0.0.apk SHA256       # Windows
apksigner verify --print-certs tipis-1.0.0.apk  # Android build-tools
```

```
SHA-256 APK : 061FC331D97BD5174CA57FF64B85BBC35A8F173530A790FF6113FCA438CC44E7
Signer SHA-256: 5d5560c9f2eef23bb71ac6258cf908e3f9ee6195a2a5c050724a77caad9dd08d
CN=TIPIS, OU=Mobile, O=TIPIS, L=Jakarta, ST=Jakarta, C=ID
```

Catatan izin: manifest hanya memuat permission signature internal AndroidX
(`DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION`) yang tidak memberikan akses data dan
tidak tampil di layar izin. Tidak ada `INTERNET`, `CAMERA`, atau izin storage.

## Batasan yang diketahui

- Maksimal 10 foto per PDF (menjaga RAM di perangkat 2 GB).
- Belum ada OCR; teks di dalam PDF berupa gambar.
- Belum bisa menggabung/memisah PDF yang sudah ada.
- Belum diuji pada perangkat fisik; verifikasi saat ini mencakup struktur PDF,
  manifest, signature, zipalign, dan build R8.
