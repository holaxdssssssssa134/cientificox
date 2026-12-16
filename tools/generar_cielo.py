#!/usr/bin/env python3
"""Textura polar del vortice del cielo (centro = vortice). Uso: python3 tools/generar_cielo.py"""
import os
import numpy as np
from PIL import Image

N = 768
OUT = os.path.join(os.path.dirname(__file__), "..", "src", "main", "resources", "assets", "cientifico", "textures", "environment")
os.makedirs(OUT, exist_ok=True)
r = np.random.default_rng(5)


def ruido(sh, esc, seed):
    g = np.random.default_rng(seed).random((sh // esc + 3, sh // esc + 3)).astype(np.float32)
    return np.asarray(Image.fromarray((g * 255).astype(np.uint8)).resize((sh, sh), Image.BICUBIC), np.float32) / 255


yy, xx = np.mgrid[0:N, 0:N].astype(np.float32)
x = (xx - N / 2) / (N / 2)
y = (yy - N / 2) / (N / 2)
rad = np.sqrt(x * x + y * y)
phi = np.arctan2(y, x)

warp = (ruido(N, 64, 1) - 0.5) * 0.9 + (ruido(N, 24, 2) - 0.5) * 0.4
rr = np.clip(rad, 1e-3, 1.5)
espiral = phi * 3 + np.log(rr + 0.05) * 5.2 + warp          # 3 brazos principales
arms = 0.5 + 0.5 * np.sin(espiral * 1.0 * 1.0)
arms = arms ** 2.2
fino = 0.5 + 0.5 * np.sin(phi * 9 + np.log(rr + 0.05) * 12 + warp * 2.0)
grano = ruido(N, 6, 3) * 0.6 + ruido(N, 14, 4) * 0.4

base = np.array([2, 16, 6], np.float32)
medio = np.array([12, 95, 28], np.float32)
claro = np.array([90, 240, 110], np.float32)
t = np.clip(arms * (0.55 + 0.6 * grano), 0, 1)[..., None]
col = base + (medio - base) * t
borde = np.clip((arms - 0.78) * 5, 0, 1)[..., None] * (0.5 + 0.5 * fino[..., None])
col = col + (claro - col) * borde * 0.85
col *= (0.75 + 0.5 * grano)[..., None]
# centro: agujero casi negro con halo
centro = np.clip(1 - rad / 0.16, 0, 1)[..., None]
col = col * (1 - centro * 0.95) + np.array([30, 120, 50], np.float32) * (np.clip(1 - np.abs(rad - 0.05) / 0.05, 0, 1)[..., None] * 0.6)
# fuera del disco -> verde muy oscuro uniforme
fuera = np.clip((rad - 0.93) / 0.07, 0, 1)[..., None]
col = col * (1 - fuera) + base * 0.6 * fuera
img = np.dstack([np.clip(col, 0, 255), np.full((N, N), 255, np.float32)]).astype(np.uint8)
Image.fromarray(img, "RGBA").save(os.path.join(OUT, "vortice.png"))
open(os.path.join(OUT, "vortice.png.mcmeta"), "w").write('{\n  "texture": { "blur": true, "clamp": true }\n}\n')
print("vortice.png listo")
