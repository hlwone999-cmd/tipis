# Catatan Rilis — TIPIS v1.1.0

**Tanggal:** 27 November 2026
**APK:** `tipis-1.1.0.apk`
**Minimum:** Android 10 (API 29)
**Ukuran:** 2,31 MB (2.417.564 byte)

## Yang baru

### Alat PDF (fitur terbesar)

- **Kompres PDF yang sudah ada** ke target 100 KB / 200 KB / 500 KB / 1 MB / custom — tanpa upload.
- **Gabung PDF**: satukan beberapa PDF menjadi satu file.
- **Pisah PDF**: ambil halaman tertentu (`1-3, 5`) menjadi PDF baru.
- **Filter**: warna, abu-abu, hitam-putih, atau cerah.
- Batas 60 halaman per proses; PDF terkunci kata sandi ditolak dengan pesan jelas.

> Catatan penting: halaman PDF dirender ulang menjadi gambar agar ukuran byte bisa dikendalikan sepenuhnya secara offline. Setelah diproses, teks tidak lagi bisa dicari atau di-copy.

### Opsi foto → PDF

- Ukuran halaman **Auto, A4, F4, Letter, Legal**.
- Margin **tanpa / kecil / normal**.
- **Target custom** 20 KB–100 MB.
- **Nama file kustom** (ekstensi `.pdf` otomatis, karakter ilegal dibersihkan).
- **Putar 90°** per foto.

### Lain-lain

- **Pratinjau halaman 1** di layar hasil, dirender dari PDF yang tersimpan.
- **Ganti nama** PDF di riwayat.
- Peningkatan ukuran APK: 2,25 MB → **2,31 MB** (tetap di bawah 3 MB).

## Cara update

Install APK di atas versi lama; data di `Download/Tipis/` tidak terhapus. Tidak ada migrasi data yang diperlukan.

## Verifikasi

```bash
sha256sum tipis-1.1.0.apk
apksigner verify --print-certs tipis-1.1.0.apk
```

```
SHA-256 APK   : C45AB2FEEF97ABF32857BAEBEC3F67E0F8A148082DA68EC7A9F098423232DE78
Signer SHA-256: 5d5560c9f2eef23bb71ac6258cf908e3f9ee6195a2a5c050724a77caad9dd08d
CN=TIPIS, OU=Mobile, O=TIPIS, L=Jakarta, ST=Jakarta, C=ID
```

Tidak ada `INTERNET`, `CAMERA`, atau izin storage. Satu-satunya entri tambahan adalah permission signature internal AndroidX (`DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION`) yang tidak memberi akses data.

## Batasan yang diketahui

- Alat PDF bersifat raster (teks tidak bisa dicari).
- Belum ada OCR, password protect, watermark, nomor halaman, anotasi, atau konversi Office.
- Maksimal 60 halaman (alat PDF) dan 10 foto per PDF.
- Belum diuji pada perangkat fisik; verifikasi saat ini mencakup build R8, manifest, signature, zipalign, dan struktur PDF (pypdf strict, 5 mode halaman).
