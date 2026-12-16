#!/usr/bin/env python3
"""Botones de la votacion. Usa tools/fuentes/icono_malo.png e icono_bueno.png (renders de las caras 3D)."""
import os, numpy as np
from PIL import Image, ImageDraw, ImageFilter
dest = os.path.join(os.path.dirname(__file__), "..", "src", "main", "resources", "assets", "cientifico", "textures", "gui")
os.makedirs(dest, exist_ok=True)
W, H = 300, 380


def recorte(path):
    a = np.asarray(Image.open(path).convert("RGB")).astype(int)
    m = (a[..., 0] > 235) & (a[..., 1] < 25) & (a[..., 2] > 235)
    rgba = np.dstack([a, np.where(m, 0, 255)]).astype(np.uint8)
    return Image.fromarray(rgba, "RGBA")


def boton(nombre, icono, c1, c2, borde, brillo, deco):
    img = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    for y in range(H):                                        # degradado vertical
        t = y / H
        d.line([(0, y), (W, y)], fill=tuple(int(c1[i] + (c2[i] - c1[i]) * t) for i in range(3)) + (255,))
    mask = Image.new("L", (W, H), 0)
    ImageDraw.Draw(mask).rounded_rectangle([0, 0, W - 1, H - 1], 26, fill=255)
    img.putalpha(mask)
    d = ImageDraw.Draw(img)
    d.rounded_rectangle([3, 3, W - 4, H - 4], 24, outline=borde, width=6)
    d.rounded_rectangle([14, 14, W - 15, H - 15], 18, outline=brillo + (90,), width=2)
    ico = recorte(icono).resize((250, 250), Image.NEAREST)
    glow = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    ImageDraw.Draw(glow).ellipse([30, 40, 270, 290], fill=brillo + (110,))
    img.alpha_composite(glow.filter(ImageFilter.GaussianBlur(24)))
    img.alpha_composite(ico, (25, 36))
    deco(ImageDraw.Draw(img))
    img.save(os.path.join(dest, nombre))


def jeringa(d):
    # jeringa diagonal verde
    d.polygon([(200, 300), (262, 238), (274, 250), (212, 312)], fill=(210, 240, 230, 255), outline=(30, 60, 50, 255))
    d.polygon([(206, 294), (254, 246), (262, 254), (214, 302)], fill=(110, 255, 100, 255))
    d.line([(262, 238), (282, 218)], fill=(40, 40, 50, 255), width=5)
    d.line([(200, 312), (180, 332)], fill=(200, 200, 210, 255), width=3)
    d.rectangle([226, 262, 246, 270], fill=(60, 70, 70, 255))


def corazon(d):
    import math
    pts = []
    for i in range(60):
        t = i / 60 * 2 * math.pi
        x = 16 * math.sin(t) ** 3
        y = 13 * math.cos(t) - 5 * math.cos(2 * t) - 2 * math.cos(3 * t) - math.cos(4 * t)
        pts.append((232 + x * 2.6, 290 - y * 2.6))
    d.polygon(pts, fill=(255, 140, 190, 255), outline=(255, 255, 255, 255))


boton("boton_malo.png", os.path.join(os.path.dirname(__file__), "fuentes", "icono_malo.png"), (70, 8, 12), (8, 40, 14), (230, 40, 40), (120, 255, 90), jeringa)
boton("boton_bueno.png", os.path.join(os.path.dirname(__file__), "fuentes", "icono_bueno.png"), (150, 215, 255), (30, 90, 200), (255, 255, 255), (200, 240, 255), corazon)
print("botones listos")
