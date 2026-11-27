# Catatan Rilis — TIPIS v1.3.0

**Tanggal:** 27 November 2026
**APK:** `tipis-1.3.0.apk`
**Minimum:** Android 10 (API 29)
**Ukuran:** 2,39 MB (2.507.760 byte)

## Yang baru: UI/UX & navigasi

Fitur tidak berubah banyak, tetapi cara memakainya dirombak.

### Bottom navigation
- Tiga tab: **Foto**, **Alat**, **Riwayat**.
- Pindah mode satu ketukan, tanpa menumpuk activity; tombol back tetap wajar.

### Layar Foto
- Foto tampil sebagai **filmstrip** dengan kartu **Tambah** + thumbnail bernomor.
- Ketuk foto → **Putar 90° / Geser kiri / Geser kanan / Hapus** (menggantikan empat ikon per baris).
- **Pengaturan dilipat** (ukuran halaman, margin, filter, nama file) dengan ringkasan selalu terlihat, mis. `A4 · Normal · Warna`.
- CTA lebih ringkas: ringkasan + tombol **Buat PDF** dalam satu baris.

### Layar Alat
- Empat alat dalam **grid 2×2**: Kompres, Gabung, Pisah, Edit.
- Target dan filter tetap terlihat di bawah grid.

### Riwayat
- **Pratinjau halaman 1** pada setiap PDF.
- Menu **⋮** berisi Bagikan, Ganti nama, Hapus — kartu jadi lebih bersih.

## Verifikasi

```
SHA-256 APK   : 547F9D3208428F5FD2E874A44C0B953B437164D931B451F5705167A6C192977A
Signer SHA-256: 5d5560c9f2eef23bb71ac6258cf908e3f9ee6195a2a5c050724a77caad9dd08d
CN=TIPIS, OU=Mobile, O=TIPIS, L=Jakarta, ST=Jakarta, C=ID
```

Tanpa `INTERNET`, `CAMERA`, atau izin storage.

## Batasan

- Belum diuji pada perangkat fisik; verifikasi mencakup build R8, manifest, signature, zipalign, dan struktur PDF.
- Fitur editor masih berbasis overlay; lihat catatan v1.2.
- Maksimal 30 halaman di editor, 60 di alat PDF, 10 foto per PDF.
