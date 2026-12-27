#!/usr/bin/env python3
# SPDX-License-Identifier: GPL-3.0-or-later
# Copyright © 2026 ernestomicco2026-cell e gli autori dei contributi
"""Immagine di testa del README di MG4 Clima: docs/hero.png (1920x720). Stessa copertina dei launcher (SWI132).

Uso:  python3 tools/make_hero.py [SCHERMATA_NOTTE SCHERMATA_GIORNO [uscita]]
      di serie: docs/2.0.2-scritte-notte.png e docs/2.0.2-realistico-giorno.png → docs/hero.png
      In basso a sinistra le due icone dell'app, chiara e scura (tools/icona/ic_clima_giorno-192.png e ic_clima-192.png).

Le due schermate sono quelle di MG4 Clima (1920x720, le stesse di docs/). Vanno dentro una cornice che ricorda lo
schermo dell'auto, con i colori della palette MG4 (come nel launcher). Nessun logo MG/SAIC: solo il nome dell'app e
una frase in italiano e in inglese. Serve Pillow (pip install pillow). Carattere: Roboto (anche .woff), se c'è;
si può indicare la cartella dei caratteri con MG4_FONTS.
"""
import os
import sys

from PIL import Image, ImageDraw, ImageFilter, ImageFont

W, H = 1920, 720
# palette MG4 (Theme.java del launcher, tema notte: la stessa di MG4 Clima)
BG = (10, 11, 13)
PANEL = (21, 23, 27)
TRACK = (38, 42, 48)
TEXT = (242, 243, 245)
SUB = (155, 161, 169)
BATTERY = (52, 199, 123)

FONT_DIRS = ([os.environ["MG4_FONTS"]] if os.environ.get("MG4_FONTS") else []) + ["/usr/share/fonts", "/usr/local/share/fonts", os.path.expanduser("~/.fonts"), "/System/Library/Fonts",
             "/Library/Fonts"]


def font(names, size):
    """Primo carattere trovato tra quelli indicati (Roboto come il launcher, poi Inter, poi DejaVu)."""
    for n in names:
        for d in FONT_DIRS:
            for root, _, files in os.walk(d):
                if n in files:
                    return ImageFont.truetype(os.path.join(root, n), size)
    return ImageFont.load_default()


def medium(size):
    return font(["Roboto-Medium.ttf", "Roboto-Medium.woff", "Inter-Medium.otf", "DejaVuSans-Bold.ttf"], size)


def regular(size):
    return font(["Roboto-Regular.ttf", "Roboto-Regular.woff", "Inter-Regular.otf", "DejaVuSans.ttf"], size)


def italic(size):
    return font(["Roboto-Italic.ttf", "Roboto-RegularItalic.woff", "Inter-Italic.otf", "DejaVuSans-Oblique.ttf"], size)


def screen(shot, width):
    """Schermata dentro la cornice dello schermo: bordo scuro arrotondato e ombra."""
    img = Image.open(shot).convert("RGB")
    h = round(width * img.height / img.width)
    img = img.resize((width, h), Image.LANCZOS)
    pad = 14
    fw, fh = width + 2 * pad, h + 2 * pad
    frame = Image.new("RGBA", (fw, fh), (0, 0, 0, 0))
    d = ImageDraw.Draw(frame)
    d.rounded_rectangle((0, 0, fw - 1, fh - 1), radius=30, fill=PANEL + (255,), outline=TRACK + (255,), width=2)
    mask = Image.new("L", (width, h), 0)
    ImageDraw.Draw(mask).rounded_rectangle((0, 0, width - 1, h - 1), radius=18, fill=255)
    frame.paste(img, (pad, pad), mask)
    return frame


def shadow(size, blur=28, alpha=150):
    s = Image.new("RGBA", (size[0] + 4 * blur, size[1] + 4 * blur), (0, 0, 0, 0))
    ImageDraw.Draw(s).rounded_rectangle((2 * blur, 2 * blur, 2 * blur + size[0], 2 * blur + size[1]), radius=30,
                                        fill=(0, 0, 0, alpha))
    return s.filter(ImageFilter.GaussianBlur(blur)), 2 * blur


def main():
    docs = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "docs")
    night = sys.argv[1] if len(sys.argv) > 1 else os.path.join(docs, "2.0.2-scritte-notte.png")
    day = sys.argv[2] if len(sys.argv) > 2 else os.path.join(docs, "2.0.2-realistico-giorno.png")
    out = sys.argv[3] if len(sys.argv) > 3 else os.path.join(docs, "hero.png")

    hero = Image.new("RGBA", (W, H), BG + (255,))
    # leggero alone dietro gli schermi (colore glow del tema notte)
    glow = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    ImageDraw.Draw(glow).ellipse((900, 40, 1980, 700), fill=(31, 42, 58, 200))
    hero.alpha_composite(glow.filter(ImageFilter.GaussianBlur(120)))

    # schermo dietro (giorno), più piccolo e spostato in alto a destra
    back = screen(day, 720)
    sh, off = shadow(back.size)
    bx, by = 1130, 52
    hero.alpha_composite(sh, (bx - off, by - off + 10))
    hero.alpha_composite(back, (bx, by))
    # schermo davanti (notte)
    front = screen(night, 960)
    sh, off = shadow(front.size, alpha=190)
    fx, fy = 820, 262
    hero.alpha_composite(sh, (fx - off, fy - off + 14))
    hero.alpha_composite(front, (fx, fy))

    d = ImageDraw.Draw(hero)
    x = 96
    d.text((x, 150), "MG4 Clima", font=medium(86), fill=TEXT)
    d.text((x, 258), "SWI68 · SWI69 · SWI132 · SWI133", font=regular(34), fill=SUB)
    d.rounded_rectangle((x, 330, x + 64, 336), radius=3, fill=BATTERY)
    d.text((x, 372), "Il clima in stile Tesla", font=regular(38), fill=TEXT)
    d.text((x, 420), "per la tua MG4", font=regular(38), fill=TEXT)
    d.text((x, 488), "A Tesla-style climate screen", font=italic(32), fill=SUB)
    d.text((x, 530), "for your MG4", font=italic(32), fill=SUB)
    # icone dell'app, scura e chiara (seguono il tema nel launcher e nello Store)
    icone = os.path.join(os.path.dirname(os.path.abspath(__file__)), "icona")
    for i, n in enumerate(("ic_clima-192.png", "ic_clima_giorno-192.png")):
        p = os.path.join(icone, n)
        if os.path.exists(p):
            ic = Image.open(p).convert("RGBA").resize((88, 88), Image.LANCZOS)
            hero.alpha_composite(ic, (x + i * 108, 596))

    hero.convert("RGB").save(out, optimize=True)
    print("scritta", os.path.normpath(out))


if __name__ == "__main__":
    main()
