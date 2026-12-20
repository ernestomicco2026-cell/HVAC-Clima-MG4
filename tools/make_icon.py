#!/usr/bin/env python3
# SPDX-License-Identifier: GPL-3.0-or-later
# Copyright © 2026 ernestomicco2026-cell e gli autori dei contributi
"""Icona di MG4 Clima sul modello comune delle app MG4 (come MG4 Energia, repository MG4-Energy).

Riquadro scuro 96x96 con angoli di raggio 20 (pannello 15171B), simbolo bianco grande al centro (F2F3F5),
riga colorata sotto il simbolo (x 20..76, y 86..90) con il colore dell'app: caldo FF7A3D della palette MG4.

2.0.1: anche la versione chiara per il tema giorno, col metodo comune delle app MG4 (launcher, Store, Energia):
fondo 15171B -> E3E8F0, ventola F2F3F5 -> 111318, riga uguale. Nessun colore nuovo.

Scrive:
  MG4Clima/app/res/drawable/ic_clima.xml        (vettoriale, per chi lo usa)
  MG4Clima/app/res/drawable/ic_clima_giorno.xml (vettoriale chiara: meta-data mg4.icona_giorno)
  tools/icona/ic_clima_giorno.svg e ic_clima_giorno-192.png (versione chiara per lo Store)
  MG4Clima/app/res/mipmap-*/ic_clima.png         (mdpi 48, hdpi 72, xhdpi 96, xxhdpi 144, xxxhdpi 192)
  tools/icona/ic_clima.svg e ic_clima-192.png     (sorgente e copia per lo Store)
Serve rsvg-convert. Uso: python3 tools/make_icon.py (dalla radice del repository).
"""
import os
import re
import subprocess
import sys

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
RES = os.path.join(ROOT, "MG4Clima", "app", "res")

PANEL, WHITE, STRIPE = "15171B", "F2F3F5", "FF7A3D"
GIORNO_FONDO, GIORNO_SIMBOLO = "E3E8F0", "111318"   # 2.0.1: versione chiara
BOX = "M20,0h56a20,20 0 0 1 20,20v56a20,20 0 0 1 -20,20h-56a20,20 0 0 1 -20,-20v-56a20,20 0 0 1 20,-20z"
LINE = "M20,86h56v4h-56z"

# pale della ventola dell'icona vecchia (viewport 108, centro 54,54), ingrandite e portate al centro del riquadro 96
OLD_BLADES = [
    "M54,54 C46,44 47,30 57,29 C66,29 64,44 54,54Z",
    "M54,54 C66,52 77,61 72,69 C67,77 57,66 54,54Z",
    "M54,54 C48,65 35,70 32,61 C30,52 44,52 54,54Z",
]
SCALE, CX, CY = 1.36, 48.0, 46.0
HUB_R = 6.5


def move(path):
    xy = 0

    def tr(m):
        nonlocal xy
        v = float(m.group(0))
        r = (v - 54) * SCALE + (CX if xy % 2 == 0 else CY)
        xy += 1
        return ("%.2f" % r).rstrip("0").rstrip(".")
    return re.sub(r"-?\d+(?:\.\d+)?", tr, path)


BLADES = [move(p) for p in OLD_BLADES]
HUB = "M%g,%ga%g,%g 0 1 1 0,%g a%g,%g 0 1 1 0,%g z" % (CX, CY - HUB_R, HUB_R, HUB_R, 2 * HUB_R, HUB_R, HUB_R, -2 * HUB_R)


def svg(fondo=PANEL, simbolo=WHITE):
    p = ['<svg xmlns="http://www.w3.org/2000/svg" width="96" height="96" viewBox="0 0 96 96">',
         '<path fill="#%s" d="%s"/>' % (fondo, BOX)]
    p += ['<path fill="#%s" d="%s"/>' % (simbolo, b) for b in BLADES]
    p += ['<path fill="#%s" d="%s"/>' % (fondo, HUB), '<path fill="#%s" d="%s"/>' % (STRIPE, LINE), '</svg>']
    return "\n".join(p) + "\n"


def vector(fondo=PANEL, simbolo=WHITE):
    if fondo == PANEL:
        nota = ['<!-- 1.5.0: icona sul modello comune delle app MG4 (come MG4 Energia): riquadro scuro 15171B, ventola bianca',
                '     F2F3F5, riga sotto nel colore dell\'app (caldo FF7A3D). Generata da tools/make_icon.py -->']
    else:
        nota = ['<!-- 2.0.1: versione chiara per il tema giorno (meta-data mg4.icona_giorno): fondo E3E8F0, ventola 111318,',
                '     riga FF7A3D. Generata da tools/make_icon.py (non modificare a mano) -->']
    p = ['<?xml version="1.0" encoding="utf-8"?>'] + nota + [
         '<vector xmlns:android="http://schemas.android.com/apk/res/android"',
         '    android:width="96dp" android:height="96dp" android:viewportWidth="96" android:viewportHeight="96">',
         '    <path android:fillColor="#FF%s" android:pathData="%s" />' % (fondo, BOX)]
    p += ['    <path android:fillColor="#FF%s" android:pathData="%s" />' % (simbolo, b) for b in BLADES]
    p += ['    <path android:fillColor="#FF%s" android:pathData="%s" />' % (fondo, HUB),
          '    <path android:fillColor="#FF%s" android:pathData="%s" />' % (STRIPE, LINE), '</vector>']
    return "\n".join(p) + "\n"


def main():
    out = os.path.join(ROOT, "tools", "icona")
    os.makedirs(out, exist_ok=True)
    src = os.path.join(out, "ic_clima.svg")
    with open(src, "w") as f:
        f.write(svg())
    with open(os.path.join(RES, "drawable", "ic_clima.xml"), "w") as f:
        f.write(vector())
    for d, px in (("mdpi", 48), ("hdpi", 72), ("xhdpi", 96), ("xxhdpi", 144), ("xxxhdpi", 192)):
        dd = os.path.join(RES, "mipmap-" + d)
        os.makedirs(dd, exist_ok=True)
        subprocess.check_call(["rsvg-convert", "-w", str(px), "-h", str(px), "-o", os.path.join(dd, "ic_clima.png"), src])
    subprocess.check_call(["rsvg-convert", "-w", "192", "-h", "192", "-o", os.path.join(out, "ic_clima-192.png"), src])
    # 2.0.1: versione chiara (vettoriale nell'app, PNG 192 per lo Store)
    chiara = os.path.join(out, "ic_clima_giorno.svg")
    with open(chiara, "w") as f:
        f.write(svg(GIORNO_FONDO, GIORNO_SIMBOLO))
    with open(os.path.join(RES, "drawable", "ic_clima_giorno.xml"), "w") as f:
        f.write(vector(GIORNO_FONDO, GIORNO_SIMBOLO))
    subprocess.check_call(["rsvg-convert", "-w", "192", "-h", "192", "-o", os.path.join(out, "ic_clima_giorno-192.png"), chiara])
    print("icona scritta: drawable/ic_clima.xml e ic_clima_giorno.xml, mipmap-*/ic_clima.png, tools/icona/")


if __name__ == "__main__":
    sys.exit(main())
