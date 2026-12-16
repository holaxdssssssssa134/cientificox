#!/usr/bin/env python3
"""Pinta la Cientifica Desertora. Uso: python3 tools/pintar_cientifica.py"""
import os, sys, math
import numpy as np
from PIL import Image, ImageDraw
sys.path.insert(0, os.path.dirname(__file__))
import pintar as P
import modelo_cientifica as MC

rgb = P.rgb
PAL = {
    "pelo": (rgb((255, 150, 84)), rgb((224, 74, 42)), rgb((142, 36, 34))),
    "bata_limpia": (rgb((252, 253, 255)), rgb((228, 236, 248)), rgb((172, 188, 216))),
    "camisa": (rgb((160, 208, 244)), rgb((108, 162, 224)), rgb((62, 110, 172))),
    "piel_clara": (rgb((255, 234, 216)), rgb((248, 212, 188)), rgb((218, 168, 146))),
    "zapato": (rgb((78, 98, 150)), rgb((42, 54, 100)), rgb((22, 28, 60))),
    "medias": (rgb((242, 247, 255)), rgb((216, 226, 244)), rgb((162, 178, 208))),
    "azul": (rgb((140, 226, 255)), rgb((66, 176, 250)), rgb((30, 112, 204))),
    "amarillo": (rgb((255, 240, 130)), rgb((248, 204, 64)), rgb((196, 144, 30))),
    "boca_int": (rgb((236, 126, 136)), rgb((176, 64, 84)), rgb((112, 32, 52))),
    "azul_glow": (rgb((190, 250, 255)), rgb((100, 210, 255)), rgb((50, 140, 230))),
}


def tinte(atlas, glow, rects, cara, mult):
    x, y, fw, fh = rects[cara]
    atlas[y:y + fh, x:x + fw, :3] *= mult


def pelo(cu, atlas, glow, rects):
    for cara, (x, y, fw, fh) in rects.items():
        r = np.random.default_rng(abs(hash(cu["id"] + cara)) % 9999 if False else (sum(map(ord, cu["id"] + cara)) % 9999))
        cl, ba, os_ = PAL["pelo"]
        col = np.zeros((fh, fw, 3), np.float32)
        # mechas verticales: cada columna tiene su tono
        cols = r.random(fw)
        cols = np.convolve(cols, [0.3, 0.4, 0.3], mode="same")
        for xx in range(fw):
            t = 0.25 + 0.6 * cols[xx]
            grad = np.linspace(0, 1, fh)[:, None]
            base = P.lerp(P.lerp(os_, ba, min(1, t * 1.6)), cl, np.clip((t - 0.55) * 1.8, 0, 1))
            col[:, xx] = base * (0.82 + 0.25 * (1 - grad) * 0.5 + 0.15 * grad)
        # brillo suave (banda de luz)
        yy = np.arange(fh)[:, None]
        band = np.exp(-((yy - fh * 0.30) ** 2) / (2 * max(1.0, fh * 0.10) ** 2))
        col += band[..., None] * np.array([40, 30, 20], np.float32)
        # puntas mas claras
        col[-max(1, fh // 12):] *= 1.08
        col = P.oscurecer_bordes(col, 0.22, 1.0)
        atlas[y:y + fh, x:x + fw, :3] = np.clip(col, 0, 255)
        atlas[y:y + fh, x:x + fw, 3] = 255


def largo(cu, atlas, glow, rects):
    pelo(cu, atlas, glow, rects)
    # el pelo de la espalda: mas sombra en la cara trasera, puntas degradadas
    for cara in ("back", "front"):
        x, y, fw, fh = rects[cara]
        for k in range(fh):
            atlas[y + k, x:x + fw, :3] *= (0.78 + 0.22 * (1 - k / fh)) if cara == "front" else 1.0


def cara(cu, atlas, glow, rects):
    P.pintar_generico(cu, atlas, glow, rects)
    x, y, fw, fh = rects["front"]
    base = atlas[y:y + fh, x:x + fw, :3].copy()
    base[:] = base * 0.25 + np.array([250, 218, 196], np.float32) * 0.75     # piel limpia
    img, gim = P.lienzo(fw, fh, base)
    d = ImageDraw.Draw(img, "RGBA")
    dg = ImageDraw.Draw(gim, "RGBA")
    S = P.SS
    sx, sy = fw / 9.6, fh / 9.6

    def pt(ux, uy):
        return (ux + 4.8) * sx, (9.6 - uy) * sy

    for ex in (-2.5, 2.5):
        px, py = pt(ex, 4.35)
        rx, ry = 1.75 * sx, 2.0 * sy
        P.elipse(d, px, py, rx * 1.08, ry * 1.06, (255, 255, 255, 255), S)            # esclera
        P.elipse(d, px, py + 0.05 * sy, rx * 0.86, ry * 0.97, (150, 70, 20, 255), S)  # borde del iris
        P.elipse(d, px, py + 0.1 * sy, rx * 0.78, ry * 0.9, (236, 150, 38, 255), S)   # iris
        P.elipse(d, px, py + 0.55 * sy, rx * 0.62, ry * 0.55, (255, 214, 96, 255), S)  # brillo inferior
        P.elipse(d, px, py - 0.05 * sy, rx * 0.30, ry * 0.42, (40, 18, 14, 255), S)    # pupila
        P.elipse(d, px - rx * 0.30, py - ry * 0.38, rx * 0.26, ry * 0.26, (255, 255, 255, 255), S)  # reflejo grande
        P.elipse(d, px + rx * 0.28, py + ry * 0.30, rx * 0.12, ry * 0.12, (255, 255, 255, 220), S)  # reflejo chico
        # pestanas / parpado superior
        d.arc([(px - rx * 1.1) * S, (py - ry * 1.15) * S, (px + rx * 1.1) * S, (py + ry * 0.9) * S], 190, 350,
              fill=(70, 28, 22, 255), width=int(S * 1.5))
        d.line([(px + (rx * 1.05 if ex > 0 else -rx * 1.05)) * S, (py - ry * 0.55) * S,
                (px + (rx * 1.35 if ex > 0 else -rx * 1.35)) * S, (py - ry * 0.85) * S], fill=(70, 28, 22, 255), width=int(S * 1.0))
        # ceja
        bx, by = pt(ex * 1.02, 6.55)
        d.arc([(bx - 1.6 * sx) * S, (by - 0.7 * sy) * S, (bx + 1.6 * sx) * S, (by + 1.0 * sy) * S], 200, 340,
              fill=(150, 52, 34, 255), width=int(S * 1.1))
        # rubor
        cx, cy = pt(ex * 1.45, 2.65)
        P.elipse(d, cx, cy, 1.15 * sx, 0.6 * sy, (255, 120, 130, 120), S)
    # nariz diminuta
    nx, ny = pt(0, 3.1)
    d.line([nx * S, (ny - 0.25 * sy) * S, (nx + 0.18 * sx) * S, (ny + 0.15 * sy) * S], fill=(200, 140, 120, 255), width=int(S * 0.7))
    # sonrisa amable
    mx, my = pt(0, 2.15)
    d.arc([(mx - 1.5 * sx) * S, (my - 0.9 * sy) * S, (mx + 1.5 * sx) * S, (my + 0.7 * sy) * S], 20, 160,
          fill=(170, 60, 70, 255), width=int(S * 0.9))
    a, g = P.volcar(img, gim, fw, fh)
    atlas[y:y + fh, x:x + fw, :3] = a
    # resto de caras: piel limpia
    for c_ in ("back", "bottom", "left", "right"):
        xx, yy, w2, h2 = rects[c_]
        atlas[yy:yy + h2, xx:xx + w2, :3] = np.array([246, 210, 186], np.float32) * (0.9 + 0.1 * P.fbm(h2, w2, 5, (3,))[..., None])


def parpado(cu, atlas, glow, rects):
    P.pintar_generico(cu, atlas, glow, rects)
    for cara_, (x, y, fw, fh) in rects.items():
        atlas[y:y + fh, x:x + fw, :3] = np.array([250, 218, 196], np.float32)
    x, y, fw, fh = rects["front"]
    atlas[y + fh - 2:y + fh, x:x + fw, :3] = np.array([70, 28, 22], np.float32)      # linea de pestanas


def bata(cu, atlas, glow, rects):
    P.pintar_generico(cu, atlas, glow, rects)
    x, y, fw, fh = rects["front"]
    img, gim = P.lienzo(fw, fh, atlas[y:y + fh, x:x + fw, :3].copy())
    d = ImageDraw.Draw(img, "RGBA")
    S = P.SS
    # abertura central: camisa azul + corbata
    cx = fw / 2
    d.rectangle([(cx - fw * 0.17) * S, 0, (cx + fw * 0.17) * S, fh * S], fill=(110, 164, 226, 255))
    d.polygon([((cx - fw * 0.05) * S, fh * 0.02 * S), ((cx + fw * 0.05) * S, fh * 0.02 * S),
               ((cx + fw * 0.075) * S, fh * 0.55 * S), (cx * S, fh * 0.64 * S), ((cx - fw * 0.075) * S, fh * 0.55 * S)],
              fill=(40, 90, 190, 255))
    # solapas con ribete azul
    d.line([(cx - fw * 0.17) * S, 0, (cx - fw * 0.17) * S, fh * S], fill=(70, 130, 220, 255), width=int(S * 1.4))
    d.line([(cx + fw * 0.17) * S, 0, (cx + fw * 0.17) * S, fh * S], fill=(70, 130, 220, 255), width=int(S * 1.4))
    # bolsillo
    d.rectangle([fw * 0.64 * S, fh * 0.52 * S, fw * 0.92 * S, fh * 0.78 * S], outline=(170, 190, 222, 255), width=int(S * 0.9))
    # lapiz en el bolsillo
    d.rectangle([fw * 0.80 * S, fh * 0.44 * S, fw * 0.84 * S, fh * 0.58 * S], fill=(240, 90, 80, 255))
    a, g = P.volcar(img, gim, fw, fh)
    atlas[y:y + fh, x:x + fw, :3] = a
    # ribete azul en el borde inferior de todas las caras laterales
    for c_ in ("front", "back", "left", "right"):
        xx, yy, w2, h2 = rects[c_]
        atlas[yy + h2 - 2:yy + h2, xx:xx + w2, :3] = np.array([76, 140, 226], np.float32)


def falda(cu, atlas, glow, rects):
    P.pintar_generico(cu, atlas, glow, rects)
    for c_ in ("front", "back", "left", "right"):
        x, y, fw, fh = rects[c_]
        atlas[y + fh - 3:y + fh, x:x + fw, :3] = np.array([76, 140, 226], np.float32)
    x, y, fw, fh = rects["front"]
    atlas[y:y + fh, x + fw // 2, :3] *= 0.82


def manga(cu, atlas, glow, rects):
    P.pintar_generico(cu, atlas, glow, rects)
    for c_ in ("front", "back", "left", "right"):
        x, y, fw, fh = rects[c_]
        atlas[y + fh // 2:y + fh // 2 + 1, x:x + fw, :3] *= 0.9


def azul_glow(cu, atlas, glow, rects):
    for cara_, (x, y, fw, fh) in rects.items():
        yy, xx = np.mgrid[0:fh, 0:fw].astype(np.float32)
        d = np.sqrt(((xx - fw / 2) / (fw / 2 + 0.01)) ** 2 + ((yy - fh / 2) / (fh / 2 + 0.01)) ** 2)
        col = P.lerp(rgb((120, 220, 255)), rgb((230, 255, 255)), np.clip(1 - d, 0, 1)[..., None])
        atlas[y:y + fh, x:x + fw, :3] = col
        atlas[y:y + fh, x:x + fw, 3] = 255
        g = np.zeros((fh, fw, 4), np.float32)
        g[..., :3] = col
        g[..., 3] = 235
        glow[y:y + fh, x:x + fw] = g


def main():
    P.configurar(MC, 5, 1024, "cientifica", "CientificaDatos",
                 especiales={"cara": cara, "largo": largo, "parpado": parpado, "bata": bata, "falda": falda, "manga": manga},
                 materiales={"pelo": pelo, "azul_glow": azul_glow},
                 paletas=PAL)
    P.main()


if __name__ == "__main__":
    main()
