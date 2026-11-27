# Catatan Rilis — TIPIS v1.2.0

**Tanggal:** 27 November 2026
**APK:** `tipis-1.2.0.apk`
**Minimum:** Android 10 (API 29)
**Ukuran:** 2,33 MB (2.441.088 byte)

## Yang baru: Edit PDF langsung

Tidak perlu convert PDF ke Word dulu. Buka PDF di TIPIS, tempel anotasi, simpan.

- **Tambah teks** di titik mana pun pada halaman.
- **Tanda tangan / gambar**: pilih foto TTD, ketuk halaman untuk menempatkan.
- **Sorot** bagian penting dengan kotak kuning transparan.
- **Tutup teks** dengan kotak putih, lalu tulis teks baru di atasnya (koreksi tanpa mengubah tata letak).
- **Hapus anotasi** dengan sekali ketuk dan **undo** hingga 30 langkah.
- **Navigasi halaman** dan simpan sebagai PDF baru.
- Editor bisa dibuka dari **Alat PDF** atau tombol **Edit PDF** di layar hasil.

> Catatan: editor bekerja dengan anotasi di atas halaman (overlay). Teks asli tidak diedit ulang seperti di Word; gunakan "Tutup" + teks baru untuk koreksi. Semua tetap offline, tanpa akun.

## Perbaikan lain

- Umpan balik visual saat memutar foto 90°.
- Enum preferensi dilindungi dari obfuscation R8 agar pengaturan tetap konsisten antar versi.
- Ukuran APK: 2,31 MB → **2,33 MB**.

## Cara update

Install di atas versi lama. PDF di `Download/Tipis/` tidak terhapus.

## Verifikasi

```bash
sha256sum tipis-1.2.0.apk
apksigner verify --print-certs tipis-1.2.0.apk
```

```
SHA-256 APK   : 73BF11F3AB185524C1B1A0F84E0F41E645D540AF475F5673E60BCE8CB781AA12
Signer SHA-256: 5d5560c9f2eef23bb71ac6258cf908e3f9ee6195a2a5c050724a77caad9dd08d
CN=TIPIS, OU=Mobile, O=TIPIS, L=Jakarta, ST=Jakarta, C=ID
```

Tanpa `INTERNET`, `CAMERA`, atau izin storage. Hanya ada permission signature internal AndroidX (`DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION`) yang tidak memberi akses data.

## Batasan yang diketahui

- Editor berbasis anotasi (bukan reflow teks seperti Word).
- Maksimal 30 halaman di editor, 60 halaman di alat PDF, 10 foto per PDF.
- Belum ada hapus/putar/tambah halaman di editor, OCR, password protect, watermark, tabel, atau ekspor DOCX.
- Belum diuji pada perangkat fisik; verifikasi mencakup build R8, manifest, signature, zipalign, dan struktur PDF (pypdf strict, 5 mode halaman).
