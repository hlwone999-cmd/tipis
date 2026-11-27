# Catatan Rilis — TIPIS v1.4.0

**Tanggal:** 27 November 2026
**APK:** `tipis-1.4.0.apk`
**Minimum:** Android 10 (API 29)
**Ukuran:** 2,40 MB (2.511.380 byte)

## Perbaikan editor PDF

1. **Tanpa batas halaman.** Batas 30 halaman dihapus. Editor merender satu halaman pada satu waktu, jadi PDF besar tidak lagi ditolak — hanya lebih lama saat menyimpan.
2. **Teks bisa diubah.** Ketuk teks yang sudah ditempel dengan tool **Teks** → dialog edit muncul berisi teks lama. Ukuran dan posisi dipertahankan.
3. **Tool "Ganti" untuk teks asli.** Seret kotak di atas teks yang ingin diganti → area ditutup putih → tulis teks pengganti. Ukuran huruf menyesuaikan kotak.
4. **Bug teks menimpa diperbaiki.** Setiap teks kini digambar di atas **latar putih** dan di-clip ke kotaknya, sehingga teks baru tidak lagi bertumpuk dengan teks asli.

> Catatan: penggantian teks bersifat visual (overlay). Teks lama di balik kotak putih tidak diubah di content stream PDF; hasil akhirnya tetap terlihat tergantikan. Ini tetap 100% offline tanpa convert ke Word.

## Verifikasi

```
SHA-256 APK   : A395D3D29ECC21AAAAA815A6D5116CC935967CE17B71DFFB928C4C86AAF86AD7
Signer SHA-256: 5d5560c9f2eef23bb71ac6258cf908e3f9ee6195a2a5c050724a77caad9dd08d
CN=TIPIS, OU=Mobile, O=TIPIS, L=Jakarta, ST=Jakarta, C=ID
```

Tanpa `INTERNET`, `CAMERA`, atau izin storage.

## Batasan

- Editor berbasis anotasi/overlay; bukan penulisan ulang teks asli (reflow).
- Alat PDF (kompres/gabung/pisah) tetap maksimal 60 halaman per proses.
- Belum diuji pada perangkat fisik; verifikasi mencakup build R8, manifest, signature, zipalign, dan struktur PDF.
