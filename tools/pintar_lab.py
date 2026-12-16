#!/usr/bin/env python3
"""Pinta el laboratorio (dos variantes). Uso: python3 tools/pintar_lab.py"""
import os, sys, zlib
import numpy as np
from PIL import Image, ImageDraw
sys.path.insert(0, os.path.dirname(__file__))
import pintar as P
import modelo_lab as ML

rgb = P.rgb
VARIANTES = {
    "malo": dict(
        pared=((92, 108, 96), (62, 76, 66), (30, 38, 34)), suelo=((70, 80, 72), (36, 44, 40), (14, 18, 16)),
        liquido=((150, 255, 130), (60, 230, 90), (20, 140, 50)), luz=(190, 255, 190), pantalla=(110, 255, 120),
        vial=[(110, 255, 90), (255, 90, 70), (200, 255, 70), (90, 255, 200)], sucio=0.55),
    "bueno": dict(
        pared=((250, 252, 255), (226, 236, 248), (176, 196, 224)), suelo=((246, 250, 255), (206, 224, 244), (150, 176, 214)),
        liquido=((190, 240, 255), (90, 200, 255), (40, 120, 230)), luz=(255, 250, 235), pantalla=(120, 220, 255),
        vial=[(90, 200, 255), (255, 150, 200), (190, 150, 255), (255, 235, 130)], sucio=0.0),
}
V = None


def pal(nombre):
    return tuple(rgb(c) for c in V[nombre])


def baldosa(cu, atlas, glow, rects):
    for cara, (x, y, fw, fh) in rects.items():
        cl, ba, os_ = pal("suelo")
        yy, xx = np.mgrid[0:fh, 0:fw]
        cell = 14
        chk = (((xx // cell) + (yy // cell)) % 2).astype(np.float32)[..., None]
        col = P.lerp(ba, cl, chk)
        n = P.fbm(fh, fw, zlib.crc32((cu["id"] + cara).encode()) & 0xFFFF, (6, 3))[..., None]
        col = col * (0.85 + 0.3 * n)
        col[(xx % cell == 0) | (yy % cell == 0)] *= 0.45
        if V["sucio"] > 0:
            m = P.fbm(fh, fw, 9, (10, 4))
            col[m > 0.62] = P.lerp(col[m > 0.62], rgb((40, 90, 40)), 0.5 * V["sucio"])
        atlas[y:y + fh, x:x + fw, :3] = np.clip(col, 0, 255)
        atlas[y:y + fh, x:x + fw, 3] = 255


def pared(cu, atlas, glow, rects):
    for cara, (x, y, fw, fh) in rects.items():
        cl, ba, os_ = pal("pared")
        n = P.fbm(fh, fw, zlib.crc32((cu["id"] + cara).encode()) & 0xFFFF, (12, 5, 2))[..., None]
        col = P.lerp(os_, cl, n * 0.8 + 0.1)
        yy, xx = np.mgrid[0:fh, 0:fw]
        col[(xx % 48 == 0)] *= 0.55            # juntas de paneles
        col[(yy % 40 == 0)] *= 0.6
        col[((xx % 48) < 2) & ((yy % 40) < 2)] *= 1.3
        if V["sucio"] > 0:
            m = P.fbm(fh, fw, 21, (16, 6))
            col[m > 0.6] = P.lerp(col[m > 0.6], rgb((20, 60, 24)), 0.55)
            col *= (0.7 + 0.3 * np.linspace(1, 0.4, fh)[:, None, None])
        atlas[y:y + fh, x:x + fw, :3] = np.clip(col, 0, 255)
        atlas[y:y + fh, x:x + fw, 3] = 255


def estante(cu, atlas, glow, rects):
    for cara, (x, y, fw, fh) in rects.items():
        col = np.zeros((fh, fw, 3), np.float32) + (rgb((120, 100, 80)) if V["sucio"] else rgb((200, 210, 225)))
        col *= (0.85 + 0.3 * P.fbm(fh, fw, 4, (4, 2))[..., None])
        atlas[y:y + fh, x:x + fw, :3] = col
        atlas[y:y + fh, x:x + fw, 3] = 255


def vial(cu, atlas, glow, rects):
    cols = V["vial"]
    c0 = cols[zlib.crc32(cu["id"].encode()) % len(cols)]
    for cara, (x, y, fw, fh) in rects.items():
        yy = np.linspace(0, 1, fh)[:, None, None]
        col = np.zeros((fh, fw, 3), np.float32) + np.array(c0, np.float32) * (0.7 + 0.3 * (1 - yy))
        col[: max(1, fh // 5)] = rgb((220, 230, 230))     # tapon
        atlas[y:y + fh, x:x + fw, :3] = col
        atlas[y:y + fh, x:x + fw, 3] = 255
        g = np.zeros((fh, fw, 4), np.float32)
        g[..., :3] = col
        g[..., 3] = 150
        g[: max(1, fh // 5), :, 3] = 0
        glow[y:y + fh, x:x + fw] = g


def tanque(cu, atlas, glow, rects):
    cl, ba, os_ = (rgb(c) for c in V["liquido"])
    for cara, (x, y, fw, fh) in rects.items():
        n = P.fbm(fh, fw, zlib.crc32((cu["id"] + cara).encode()) & 0xFFFF, (10, 4))[..., None]
        col = P.lerp(os_, cl, n)
        r = np.random.default_rng(3)
        for _ in range(fw * fh // 90):                      # burbujas
            bx, by = int(r.integers(0, fw)), int(r.integers(0, fh))
            col[by, bx] = (240, 255, 245)
        col[:, :2] *= 0.6
        col[:, -2:] *= 0.6
        atlas[y:y + fh, x:x + fw, :3] = np.clip(col, 0, 255)
        atlas[y:y + fh, x:x + fw, 3] = 255
        g = np.zeros((fh, fw, 4), np.float32)
        g[..., :3] = col
        g[..., 3] = 170
        glow[y:y + fh, x:x + fw] = g


def luz(cu, atlas, glow, rects):
    c0 = np.array(V["luz"], np.float32)
    for cara, (x, y, fw, fh) in rects.items():
        atlas[y:y + fh, x:x + fw, :3] = c0
        atlas[y:y + fh, x:x + fw, 3] = 255
        g = np.zeros((fh, fw, 4), np.float32)
        g[..., :3] = c0
        g[..., 3] = 255
        glow[y:y + fh, x:x + fw] = g


def mesa(cu, atlas, glow, rects):
    for cara, (x, y, fw, fh) in rects.items():
        base = rgb((70, 76, 72)) if V["sucio"] else rgb((232, 238, 246))
        col = np.zeros((fh, fw, 3), np.float32) + base
        col *= (0.8 + 0.4 * P.fbm(fh, fw, 6, (6, 3))[..., None])
        if cara == "top":
            col *= 1.1
        atlas[y:y + fh, x:x + fw, :3] = np.clip(col, 0, 255)
        atlas[y:y + fh, x:x + fw, 3] = 255


def pantalla(cu, atlas, glow, rects):
    c0 = np.array(V["pantalla"], np.float32)
    for cara, (x, y, fw, fh) in rects.items():
        col = np.zeros((fh, fw, 3), np.float32) + rgb((8, 14, 12))
        g = np.zeros((fh, fw, 4), np.float32)
        if cara == "front":
            r = np.random.default_rng(zlib.crc32(cu["id"].encode()) & 0xFFFF)
            for yy in range(3, fh - 3, 4):                   # lineas de texto
                L = int(r.integers(fw // 4, fw - 6))
                col[yy, 3:3 + L] = c0
                g[yy, 3:3 + L, :3] = c0
                g[yy, 3:3 + L, 3] = 230
            # grafica
            col[fh // 2:fh - 3, fw - 12:fw - 4] = c0 * 0.4
        atlas[y:y + fh, x:x + fw, :3] = col
        atlas[y:y + fh, x:x + fw, 3] = 255
        glow[y:y + fh, x:x + fw] = g


def puerta(cu, atlas, glow, rects):
    for cara, (x, y, fw, fh) in rects.items():
        base = rgb((60, 70, 64)) if V["sucio"] else rgb((210, 222, 238))
        col = np.zeros((fh, fw, 3), np.float32) + base
        col *= (0.85 + 0.3 * P.fbm(fh, fw, 8, (8, 3))[..., None])
        if cara == "front":
            col[fh // 8:fh // 2, fw // 4:fw * 3 // 4] = np.array(V["pantalla"], np.float32) * 0.35     # ventanilla
            col[:, fw // 2 - 1:fw // 2 + 1] *= 0.5
            col[fh - fh // 8:fh - fh // 8 + 3] = np.array((220, 190, 40) if V["sucio"] else (90, 150, 230), np.float32)
        atlas[y:y + fh, x:x + fw, :3] = np.clip(col, 0, 255)
        atlas[y:y + fh, x:x + fw, 3] = 255


def main():
    global V
    for nombre, v in VARIANTES.items():
        V = v
        pal_ = {"estante": (rgb((200, 170, 130)), rgb((120, 100, 80)), rgb((60, 48, 36)))}
        P.configurar(ML, 0.6, 2048, "lab_" + nombre, "LabDatos",
                     materiales={"baldosa": baldosa, "pared": pared, "estante": estante, "vial": vial, "tanque": tanque,
                                 "luz": luz, "mesa": mesa, "pantalla": pantalla, "puerta": puerta},
                     paletas=pal_)
        P.main()


if __name__ == "__main__":
    main()
