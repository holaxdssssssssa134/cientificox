#!/usr/bin/env python3
"""Cielo azul (polar, suave y amable) y patron hexagonal de la cupula. Uso: python3 tools/generar_cielo_azul.py"""
import os, math
import numpy as np
from PIL import Image, ImageDraw, ImageFilter

DEST = os.path.join(os.path.dirname(__file__), "..", "src", "main", "resources", "assets", "cientifico", "textures", "environment")
os.makedirs(DEST, exist_ok=True)
N = 768


def ruido(sh, esc, seed):
    g = np.random.default_rng(seed).random((sh // esc + 3, sh // esc + 3)).astype(np.float32)
    return np.asarray(Image.fromarray((g * 255).astype(np.uint8)).resize((sh, sh), Image.BICUBIC), np.float32) / 255


yy, xx = np.mgrid[0:N, 0:N].astype(np.float32)
x, y = (xx - N / 2) / (N / 2), (yy - N / 2) / (N / 2)
rad, phi = np.sqrt(x * x + y * y), np.arctan2(y, x)
warp = (ruido(N, 90, 11) - 0.5) * 1.2 + (ruido(N, 32, 12) - 0.5) * 0.35
sp = phi * 2 - np.log(np.clip(rad, 1e-3, 2) + 0.12) * 3.2 + warp          # 2 brazos anchos, sentido contrario al verde
arms = (0.5 + 0.5 * np.sin(sp)) ** 1.6
nube = ruido(N, 14, 13) * 0.6 + ruido(N, 40, 14) * 0.4
t = np.clip(arms * (0.55 + 0.7 * nube), 0, 1)[..., None]
prof = np.array([30, 90, 200], np.float32)       # azul profundo (borde)
medio = np.array([90, 180, 255], np.float32)     # celeste
claro = np.array([235, 250, 255], np.float32)    # nubes luminosas
base = prof + (medio - prof) * np.clip(1.1 - rad, 0, 1)[..., None] ** 1.2
col = base + (claro - base) * t * 0.85
col += np.array([120, 90, 40], np.float32) * (np.clip(1 - rad / 0.35, 0, 1)[..., None] ** 2) * 0.55   # luz calida del centro
# destellos
r = np.random.default_rng(3)
for _ in range(260):
    px, py = r.integers(0, N, 2)
    if rad[py, px] < 0.95:
        col[max(0, py - 1):py + 2, max(0, px - 1):px + 2] += 150
fuera = np.clip((rad - 0.93) / 0.07, 0, 1)[..., None]
col = col * (1 - fuera) + prof * 0.7 * fuera
Image.fromarray(np.dstack([np.clip(col, 0, 255), np.full((N, N), 255)]).astype(np.uint8), "RGBA").save(os.path.join(DEST, "vortice_azul.png"))
open(os.path.join(DEST, "vortice_azul.png.mcmeta"), "w").write('{\n  "texture": { "blur": true, "clamp": true }\n}\n')

# ---- cupula: red hexagonal
S = 512
im = Image.new("RGBA", (S, S), (140, 210, 255, 22))
d = ImageDraw.Draw(im)
R = 42.0
h = R * math.sqrt(3) / 2
for row in range(-1, int(S / (h * 1.0)) + 2):
    for col_ in range(-1, int(S / (R * 1.5)) + 2):
        cx = col_ * R * 1.5
        cy = row * h * 2 + (h if col_ % 2 else 0)
        pts = [(cx + R * math.cos(math.radians(60 * k)), cy + R * math.sin(math.radians(60 * k))) for k in range(6)]
        d.line(pts + [pts[0]], fill=(190, 235, 255, 210), width=3)
        if (row * 7 + col_ * 3) % 5 == 0:
            d.polygon(pts, fill=(170, 225, 255, 50))
im = im.filter(ImageFilter.GaussianBlur(0.8))
im.save(os.path.join(DEST, "cupula.png"))
print("cielo azul y cupula listos")
