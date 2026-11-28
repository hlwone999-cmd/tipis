# Catatan Rilis — TIPIS v1.5.0

**Tanggal:** 27 November 2026
**APK:** `tipis-1.5.0.apk`
**Minimum:** Android 10 (API 29)
**Ukuran:** 12,07 MB (12.652.085 byte) — naik karena model OCR offline

## Yang baru: ketuk teks, langsung edit

Tanpa blok manual. Buka PDF di editor, lalu **ketuk baris teks yang ingin diubah**.

- **OCR offline** (ML Kit bundled) mendeteksi baris teks tiap halaman di latar belakang.
- Ketukan pada baris membuka dialog **Ubah teks** berisi teks baris tersebut.
- Setelah disimpan, baris lama ditutup putih dan teks baru ditulis pas di kotaknya.
- Teks yang ditambahkan TIPIS juga bisa diedit dengan mengetuknya.
- Tool **Ganti** manual tetap tersedia untuk teks yang tidak terdeteksi (tulisan tangan/scan buram).
- **Tanpa batas halaman** (dari v1.4).

> Penggantian teks bersifat visual (overlay): teks lama ditutup, bukan diubah di content stream PDF. Hasilnya tetap terlihat tergantikan dan tetap 100% offline.

## Kenapa APK naik ke 12 MB

Model OCR dan library native harus ikut di dalam APK agar tetap **offline dan tanpa INTERNET**. Library native dikompres di dalam APK (21,5 MB → 12,07 MB). Sebagai perbandingan, Adobe Acrobat 200+ MB.

## Verifikasi

```
SHA-256 APK   : B37B544A21AD0D5D12113DB673506AFBA7DA16D69C975322246589A732A3A19A
Signer SHA-256: 5d5560c9f2eef23bb71ac6258cf908e3f9ee6195a2a5c050724a77caad9dd08d
CN=TIPIS, OU=Mobile, O=TIPIS, L=Jakarta, ST=Jakarta, C=ID
```

Manifest hanya memuat permission signature internal AndroidX. **Tidak ada INTERNET, ACCESS_NETWORK_STATE, CAMERA, atau storage.**

## Batasan

- OCR Latin; tulisan tangan/scan sangat buram bisa gagal → fallback tambah teks.
- Bukan reflow teks seperti Word; penggantian bersifat overlay.
- Belum diuji pada perangkat fisik; verifikasi mencakup build R8, manifest, signature, zipalign, dan struktur PDF.
