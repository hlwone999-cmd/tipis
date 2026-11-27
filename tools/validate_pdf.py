#!/usr/bin/env python3
"""Validasi PDF hasil PdfBuilder (struktur xref, halaman, gambar).

Contoh:
    python tools/validate_pdf.py build/probe.pdf
"""
import sys

from pypdf import PdfReader


def main(path: str) -> int:
    reader = PdfReader(path, strict=True)
    pages = len(reader.pages)
    if pages == 0:
        print("GAGAL: PDF tanpa halaman")
        return 1

    for index, page in enumerate(reader.pages):
        box = page.mediabox
        width = float(box.width)
        height = float(box.height)
        images = list(page.images.keys())
        if not images:
            print(f"GAGAL: halaman {index + 1} tanpa gambar")
            return 1
        if width <= 0 or height <= 0:
            print(f"GAGAL: MediaBox halaman {index + 1} tidak valid")
            return 1
        print(f"  halaman {index + 1}: {width:.0f} x {height:.0f} pt, gambar {images}")

    print(f"OK: {path} — {pages} halaman, xref valid (pypdf strict)")
    return 0


if __name__ == "__main__":
    if len(sys.argv) != 2:
        print("pemakaian: python tools/validate_pdf.py <file.pdf>")
        sys.exit(2)
    sys.exit(main(sys.argv[1]))
