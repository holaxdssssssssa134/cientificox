#!/usr/bin/env python3
"""Convierte la imagen del recuerdo en la textura 'flashback.png' (tono sepia/desvaido, resplandor, rayones)."""
import os
import numpy as np
from PIL import Image, ImageFilter
AQUI = os.path.dirname(__file__)
im = Image.open(os.path.join(AQUI, "fuentes", "flashback_original.png")).convert("RGB").resize((1280, 720), Image.LANCZOS)
a = np.asarray(im, np.float32) / 255
g = (a * [0.3, 0.59, 0.11]).sum(axis=2, keepdims=True)
col = a * 0.25 + g * 0.75                               # casi sin color
sep = np.concatenate([g * 1.08 + 0.05, g * 0.90 + 0.03, g * 0.68 + 0.02], axis=2)   # tinte sepia calido
out = col * 0.35 + sep * 0.65
out = (out - 0.5) * 0.82 + 0.54                         # menos contraste, mas "desvaido"
glow = np.asarray(Image.fromarray((np.clip(out, 0, 1) * 255).astype(np.uint8)).filter(ImageFilter.GaussianBlur(7)), np.float32) / 255
out = out * 0.6 + glow * 0.55                           # resplandor suave tipo recuerdo
r = np.random.default_rng(4)
out += (r.standard_normal(out.shape[:2])[..., None] * 0.018)    # grano
for _ in range(9):                                      # rayones verticales de pelicula
    x = int(r.integers(0, 1280)); out[:, x:x + 1] += r.uniform(-0.05, 0.08)
h, w = out.shape[:2]
yy, xx = np.mgrid[0:h, 0:w].astype(np.float32)
v = np.clip(1 - (((xx - w / 2) / (w * 0.62)) ** 2 + ((yy - h / 2) / (h * 0.66)) ** 2), 0, 1) ** 0.6
out = out * (0.45 + 0.55 * v)[..., None]
dest = os.path.join(AQUI, "..", "src", "main", "resources", "assets", "cientifico", "textures", "gui")
os.makedirs(dest, exist_ok=True)
Image.fromarray((np.clip(out, 0, 1) * 255).astype(np.uint8)).save(os.path.join(dest, "flashback.png"))
print("flashback.png listo")
