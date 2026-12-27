#!/usr/bin/env python3
# SPDX-License-Identifier: GPL-3.0-or-later
# Copyright © 2026 ernestomicco2026-cell e gli autori dei contributi
"""Realistico di giorno (dalla 2.0.2).
Crea in MG4Clima/app/assets/cruscotto/:
  realistico_chiaro_base.webp           foto del cruscotto schiarita, sfondo chiaro, schermi rifatti
  realistico_chiaro_volante.webp        volante schiarito
  realistico_chiaro_volante_caldo.webp  volante schiarito + arancio tenue (come make_volante_caldo.py)
Uso: python3 tools/make_realistico_chiaro.py [chiari|neri]   (di serie chiari = quasi bianchi, quelli dell'APK; neri = vetro scuro)
Serve Pillow, numpy e scipy."""
import os, sys
import numpy as np
from PIL import Image, ImageDraw, ImageFilter
from scipy import ndimage as nd

SCHERMI = sys.argv[1] if len(sys.argv) > 1 else "chiari"   # 2.0.2: nell'APK ci sono gli schermi chiari
D = os.path.join(os.path.dirname(os.path.dirname(os.path.abspath(__file__))), "MG4Clima", "app", "assets", "cruscotto")

orig = np.asarray(Image.open(os.path.join(D, "realistico_base.webp")).convert("RGB")).astype(float) / 255
H, W, _ = orig.shape
yy = np.linspace(0, 1, H)[:, None, None]

# 1) maschera piena del cruscotto: tutto ciò che si stacca dallo sfondo scuro, riempito colonna per colonna
bgc = np.array([10, 12, 23]) / 255 * (1 - yy) + np.array([18, 21, 31]) / 255 * yy
fg = nd.binary_opening(np.sqrt(((orig - bgc) ** 2).sum(-1)) >= 0.035, iterations=1)
fill = fg.copy()
for x in range(W):
    r = np.where(fg[:, x])[0]
    if len(r) > 1:
        fill[r[0]:r[-1] + 1, x] = True
fill = nd.binary_opening(fill, structure=np.ones((1, 9)), iterations=2)
fill = nd.binary_fill_holes(nd.binary_closing(fill, iterations=6))
m = Image.fromarray((fill * 255).astype("uint8")).filter(ImageFilter.GaussianBlur(1.5))
a = np.asarray(m).astype(float)[..., None] / 255


def tone(rgb):
    """Schiarisce tenendo il contrasto: nero → grigio medio, riflessi → quasi bianco, tinta appena fredda."""
    lum = (0.299 * rgb[..., 0] + 0.587 * rgb[..., 1] + 0.114 * rgb[..., 2])[..., None]
    L = np.clip((lum - 0.02) / 0.55, 0, 1)
    return (0.30 + 0.62 * L ** 0.7) * np.array([0.965, 0.975, 1.0])


# 2) sfondo chiaro del tema giorno con un'ombra morbida sotto la plancia
bgl = np.array([0xEC, 0xEE, 0xF1]) / 255 * (1 - yy) + np.array([0xE0, 0xE4, 0xE9]) / 255 * yy
sh = np.roll(np.asarray(m.filter(ImageFilter.GaussianBlur(22))).astype(float)[..., None] / 255, 14, 0)
bgl = bgl * (1 - 0.16 * sh)
base = Image.fromarray((np.clip(bgl * (1 - a) + tone(orig) * a, 0, 1) * 255).astype("uint8"))

# 3) schermi: rettangoli puliti dentro le cornici vere (centrale e quadrante dietro il volante)
R = [(560, 81, 835, 195), (277, 119, 410, 207)]
sm = Image.new("L", base.size, 0)
dr = ImageDraw.Draw(sm)
for r in R:
    dr.rounded_rectangle(r, radius=5, fill=255)
sm = sm.filter(ImageFilter.GaussianBlur(0.8))
if SCHERMI == "chiari":
    scr = Image.new("RGB", base.size, (0xF7, 0xF8, 0xFA))
else:
    gy, gx = np.mgrid[0:H, 0:W]
    glass = np.zeros((H, W, 3)) + np.array([16, 18, 26])
    glass += (np.clip(1 - np.abs((gx * 0.35 + gy) - (0.35 * 600 + 95)) / 60, 0, 1) * 10)[..., None]
    scr = Image.fromarray(np.clip(glass, 0, 255).astype("uint8"))
base = Image.composite(scr, base, sm)
base.save(os.path.join(D, "realistico_chiaro_base.webp"), quality=92)

# 4) volante schiarito e volante caldo
w = np.asarray(Image.open(os.path.join(D, "realistico_volante.webp")).convert("RGBA")).astype(float) / 255
vol = Image.fromarray((np.concatenate([np.clip(tone(w[..., :3]), 0, 1), w[..., 3:]], -1) * 255).astype("uint8"), "RGBA")
vol.save(os.path.join(D, "realistico_chiaro_volante.webp"), quality=90)
v = np.asarray(vol).astype(float)
rgb, al = v[..., :3], v[..., 3:]
lum = (0.299 * rgb[..., 0] + 0.587 * rgb[..., 1] + 0.114 * rgb[..., 2])[..., None] / 255
col = np.clip(np.array([255, 122, 61.0]) * (0.25 + lum * 1.5), 0, 255)
tinted = Image.fromarray(np.concatenate([rgb * 0.55 + col * 0.45, al], -1).astype("uint8"), "RGBA")
out = Image.new("RGBA", vol.size, (255, 122, 61, 0))
out.putalpha(vol.getchannel("A").filter(ImageFilter.GaussianBlur(14)).point(lambda q: int(q * 0.30)))
out.alpha_composite(tinted)
out.save(os.path.join(D, "realistico_chiaro_volante_caldo.webp"), quality=90)
print("scritti realistico_chiaro_*.webp (schermi %s)" % SCHERMI)
