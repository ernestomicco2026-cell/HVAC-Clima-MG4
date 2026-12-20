#!/usr/bin/env python3
# SPDX-License-Identifier: GPL-3.0-or-later
# Copyright © 2026 ernestomicco2026-cell e gli autori dei contributi
"""1.5.1: volante riscaldato = l'immagine del volante normale colorata di arancio tenue (FF7A3D al 45%) con un alone
leggero, al posto del grande alone arancione delle versioni prima. Uso: python3 tools/make_volante_caldo.py (serve Pillow
e numpy). Riscrive MG4Clima/app/assets/cruscotto/*_volante_caldo.webp dai rispettivi *_volante.webp."""
import os
import numpy as np
from PIL import Image, ImageFilter

D = os.path.join(os.path.dirname(os.path.dirname(os.path.abspath(__file__))), "MG4Clima", "app", "assets", "cruscotto")
for src in ("realistico_volante", "disegnato_volante", "disegnato_chiaro_volante"):
    w = Image.open(os.path.join(D, src + ".webp")).convert("RGBA")
    a = np.asarray(w).astype(float)
    rgb, al = a[..., :3], a[..., 3:]
    lum = (0.299 * rgb[..., 0] + 0.587 * rgb[..., 1] + 0.114 * rgb[..., 2])[..., None] / 255
    col = np.clip(np.array([255, 122, 61.0]) * (0.25 + lum * 1.5), 0, 255)
    tinted = Image.fromarray(np.concatenate([rgb * 0.55 + col * 0.45, al], -1).astype("uint8"), "RGBA")
    out = Image.new("RGBA", w.size, (255, 122, 61, 0))
    out.putalpha(w.getchannel("A").filter(ImageFilter.GaussianBlur(14)).point(lambda v: int(v * 0.30)))
    out.alpha_composite(tinted)
    out.save(os.path.join(D, src + "_caldo.webp"), quality=90)
    print("scritto", src + "_caldo.webp")
