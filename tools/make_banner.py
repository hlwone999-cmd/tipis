#!/usr/bin/env python3
"""Membuat banner rilis TIPIS (deterministik, tanpa aset eksternal).

    python tools/make_banner.py docs/banner.png
"""
import os
import sys

from PIL import Image, ImageDraw, ImageFont

INK = (14, 17, 22)
INK_SOFT = (26, 31, 39)
PAPER = (247, 245, 239)
LIME = (201, 242, 75)
MUTED = (155, 162, 170)
LINE = (44, 51, 61)


def font(paths, size):
    for path in paths:
        if os.path.exists(path):
            return ImageFont.truetype(path, size)
    return ImageFont.load_default()


BOLD = [
    r"C:\Windows\Fonts\segoeuib.ttf",
    r"C:\Windows\Fonts\arialbd.ttf",
    "/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf",
]
REGULAR = [
    r"C:\Windows\Fonts\segoeui.ttf",
    r"C:\Windows\Fonts\arial.ttf",
    "/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf",
]


def main(out_path: str) -> None:
    img = Image.new("RGB", (1600, 800), INK)
    d = ImageDraw.Draw(img)

    # Aksen lingkaran halus
    d.ellipse((1180, -260, 1900, 460), fill=(18, 22, 28))
    d.ellipse((-220, 520, 260, 1000), fill=(18, 22, 28))

    f_logo = font(BOLD, 132)
    f_title = font(BOLD, 54)
    f_body = font(REGULAR, 30)
    f_pill = font(BOLD, 24)
    f_small = font(REGULAR, 22)
    f_card = font(BOLD, 26)
    f_card_small = font(REGULAR, 18)

    d.text((100, 150), "TIPIS", font=f_logo, fill=LIME)
    d.text((100, 320), "Foto \u2192 PDF tipis.", font=f_title, fill=PAPER)
    d.text((100, 398), "Tanpa internet. Tanpa iklan. Tanpa akun.",
           font=f_body, fill=MUTED)

    def pill(x, y, text, filled):
        pad_x, h = 26, 54
        w = d.textlength(text, font=f_pill) + pad_x * 2
        if filled:
            d.rounded_rectangle((x, y, x + w, y + h), radius=h // 2, fill=LIME)
            color = INK
        else:
            d.rounded_rectangle((x, y, x + w, y + h), radius=h // 2,
                                outline=LINE, width=2)
            color = PAPER
        d.text((x + pad_x, y + 13), text, font=f_pill, fill=color)
        return w

    x = 100
    x += pill(x, 490, "100% offline", True) + 12
    x += pill(x, 490, "0 izin", False) + 12
    pill(x, 490, "tanpa upload", False)

    d.text((102, 690), "github.com/hlwone999-cmd/tipis",
           font=f_small, fill=(110, 118, 128))

    # Mockup ponsel
    px, py, pw, ph = 1080, 100, 400, 620
    d.rounded_rectangle((px, py, px + pw, py + ph), radius=52,
                        fill=INK_SOFT, outline=LINE, width=3)
    d.rounded_rectangle((px + 26, py + 26, px + pw - 26, py + ph - 26),
                        radius=32, fill=(9, 11, 15))
    d.rounded_rectangle((px + 150, py + 14, px + 250, py + 26), radius=6,
                        fill=(5, 6, 8))

    # Kartu hasil di dalam ponsel
    cx, cy, cw, ch = px + 52, py + 128, pw - 104, 290
    d.rounded_rectangle((cx, cy, cx + cw, cy + ch), radius=24, fill=PAPER)

    d.rounded_rectangle((cx + 22, cy + 26, cx + 78, cy + 82), radius=14,
                        fill=(239, 235, 224))
    d.text((cx + 30, cy + 36), "PDF", font=font(BOLD, 18), fill=(107, 114, 128))

    d.text((cx + 22, cy + 108), "tipis-20261127.pdf",
           font=f_card_small, fill=(60, 66, 76))
    d.text((cx + 22, cy + 142), "187 KB", font=font(BOLD, 52), fill=INK)
    d.text((cx + 22, cy + 208), "3 halaman \u00b7 target 200 KB",
           font=f_card_small, fill=(107, 114, 128))

    d.rounded_rectangle((cx + 22, cy + 240, cx + 172, cy + 274),
                        radius=17, fill=LIME)
    d.text((cx + 38, cy + 247), "target tercapai", font=font(BOLD, 15),
           fill=INK)

    # Tombol utama di mockup
    d.rounded_rectangle((cx, cy + 320, cx + cw, cy + 380), radius=18, fill=LIME)
    label = "Bagikan PDF"
    tw = d.textlength(label, font=font(BOLD, 22))
    d.text((cx + (cw - tw) / 2, cy + 338), label, font=font(BOLD, 22), fill=INK)

    d.text((cx, cy + 400), "Disimpan di Download/Tipis",
           font=f_card_small, fill=(120, 127, 137))

    os.makedirs(os.path.dirname(out_path) or ".", exist_ok=True)
    img.save(out_path, optimize=True)
    print("OK", out_path, img.size)


if __name__ == "__main__":
    main(sys.argv[1] if len(sys.argv) > 1 else "docs/banner.png")
