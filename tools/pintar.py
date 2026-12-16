#!/usr/bin/env python3
"""
Genera, a partir de modelo_def.py:
  - assets/cientifico/textures/entity/criatura.png       (difusa)
  - assets/cientifico/textures/entity/criatura_glow.png  (capa que brilla: ojos, tubos, jeringa...)
  - src/main/java/net/cientifico/client/modelo/CriaturaDatos.java  (geometria + UV)

Uso:  python3 tools/pintar.py          (necesita numpy + pillow)
"""
import math
import os
import zlib
import random
import sys

import numpy as np
from PIL import Image, ImageDraw, ImageFilter

sys.path.insert(0, os.path.dirname(__file__))
import modelo_def as M  # noqa: E402  (modulo por defecto: el cientifico malo)

RAIZ = os.path.join(os.path.dirname(__file__), "..")
TEX_DIR = os.path.join(RAIZ, "src", "main", "resources", "assets", "cientifico", "textures", "entity")
JAVA_DIR = os.path.join(RAIZ, "src", "main", "java", "net", "cientifico", "client", "modelo")
JAVA_CLASE = "CriaturaDatos"
TEX_BASE = "criatura"
ESPECIALES_EXTRA = {}
MAT_EXTRA = {}

TPU = 4            # texels por unidad
ATLAS = 1024

def configurar(modulo, tpu, atlas, tex_base, clase, especiales=None, materiales=None, paletas=None):
    global M, TPU, ATLAS, TEX_BASE, JAVA_CLASE, ESPECIALES_EXTRA, MAT_EXTRA
    M, TPU, ATLAS, TEX_BASE, JAVA_CLASE = modulo, tpu, atlas, tex_base, clase
    ESPECIALES_EXTRA = especiales or {}
    MAT_EXTRA = materiales or {}
    if paletas:
        PALETAS.update(paletas)


rng = random.Random(1337)
nrng = np.random.default_rng(1337)


# ------------------------------------------------------------------ utilidades de color / ruido
def rgb(h):
    return np.array(h, dtype=np.float32)


def lerp(a, b, t):
    return a + (b - a) * t


def ruido(h, w, escala, seed):
    """Ruido de valor suave (0..1)."""
    r = np.random.default_rng(seed)
    gh, gw = max(2, int(h / escala) + 2), max(2, int(w / escala) + 2)
    g = r.random((gh, gw)).astype(np.float32)
    img = Image.fromarray((g * 255).astype(np.uint8)).resize((w, h), Image.BICUBIC)
    return np.asarray(img, dtype=np.float32) / 255.0


def fbm(h, w, seed, escalas=(8, 4, 2)):
    t = np.zeros((h, w), np.float32)
    amp, tot = 1.0, 0.0
    for i, e in enumerate(escalas):
        t += ruido(h, w, e, seed + i * 17) * amp
        tot += amp
        amp *= 0.55
    return t / tot


SUAVES = ('bata_limpia', 'medias', 'piel_clara', 'camisa', 'azul', 'amarillo', 'zapato', 'boca_int')

PALETAS = {
    # (claro, base, oscuro)
    "piel":   (rgb((132, 158, 96)), rgb((92, 122, 76)), rgb((54, 78, 56))),
    "bata":   (rgb((168, 172, 150)), rgb((126, 130, 112)), rgb((66, 70, 58))),
    "hueso":  (rgb((238, 230, 196)), rgb((208, 198, 160)), rgb((128, 114, 84))),
    "carne":  (rgb((190, 92, 96)), rgb((142, 58, 70)), rgb((78, 28, 50))),
    "metal":  (rgb((96, 104, 112)), rgb((58, 62, 70)), rgb((26, 28, 34))),
    "oscuro": (rgb((26, 10, 14)), rgb((16, 6, 8)), rgb((6, 2, 4))),
    "tubo":   (rgb((120, 255, 140)), rgb((52, 210, 96)), rgb((16, 96, 52))),
    "ojo":    (rgb((246, 255, 150)), rgb((200, 255, 70)), rgb((120, 200, 40))),
    "cristal": (rgb((200, 255, 220)), rgb((150, 230, 190)), rgb((90, 170, 140))),
    "jeringa": (rgb((220, 240, 230)), rgb((170, 200, 190)), rgb((100, 130, 120))),
}


# ------------------------------------------------------------------ empaquetado del atlas
def dims_texel(cu):
    return (max(2, int(round(cu["w"] * TPU))), max(2, int(round(cu["h"] * TPU))),
            max(2, int(round(cu["d"] * TPU))))


def empaquetar():
    cubos = []
    for pi, p in enumerate(M.PARTES):
        for cu in p["cubos"]:
            tw, th, td = dims_texel(cu)
            cu["_tw"], cu["_th"], cu["_td"] = tw, th, td
            cu["_parte"] = pi
            cu["_ancho"] = 2 * td + 2 * tw
            cu["_alto"] = td + th
            cubos.append(cu)
    orden = sorted(cubos, key=lambda c_: (-c_["_alto"], -c_["_ancho"]))
    x = y = fila = 0
    for cu in orden:
        if x + cu["_ancho"] + 1 > ATLAS:
            x = 0
            y += fila + 1
            fila = 0
        cu["_u"], cu["_v"] = x, y
        x += cu["_ancho"] + 1
        fila = max(fila, cu["_alto"])
    if y + fila > ATLAS:
        raise SystemExit("El atlas no alcanza (%d px). Sube ATLAS." % (y + fila))
    return cubos, y + fila


def caras(cu):
    """Rectangulos (x, y, ancho, alto) de cada cara en el atlas (distribucion tipo skin de Minecraft)."""
    u, v, tw, th, td = cu["_u"], cu["_v"], cu["_tw"], cu["_th"], cu["_td"]
    return {
        "top":    (u + td, v, tw, td),
        "bottom": (u + td + tw, v, tw, td),
        "right":  (u, v + td, td, th),               # cara -x
        "front":  (u + td, v + td, tw, th),          # cara +z
        "left":   (u + td + tw, v + td, td, th),     # cara +x
        "back":   (u + td + tw + td, v + td, tw, th),  # cara -z
    }


# ------------------------------------------------------------------ pintado generico por material
def base_material(mat, fw, fh, seed, cara):
    cl, ba, os_ = PALETAS[mat]
    n = fbm(fh, fw, seed, (6, 3, 2))
    n2 = fbm(fh, fw, seed + 99, (3, 2, 1))
    t = np.clip(n * 1.25 - 0.1, 0, 1)[..., None]
    if mat in SUAVES:
        t = 0.5 + (t - 0.5) * 0.22
    col = np.where(t < 0.5, lerp(os_, ba, t * 2), lerp(ba, cl, (t - 0.5) * 2))
    col = col.astype(np.float32)
    # variacion fina
    col *= (0.93 + 0.14 * n2)[..., None]
    # iluminacion "horneada" por orientacion de la cara
    if cara == "top":
        col *= 1.10
    elif cara == "bottom":
        col *= 0.62 if mat not in SUAVES else 0.92
    return col


def oscurecer_bordes(col, fuerza=0.35, ancho=1.2):
    h, w = col.shape[:2]
    yy, xx = np.mgrid[0:h, 0:w].astype(np.float32)
    d = np.minimum(np.minimum(xx, w - 1 - xx), np.minimum(yy, h - 1 - yy))
    f = np.clip(1.0 - d / ancho, 0, 1) * fuerza
    return col * (1.0 - f)[..., None]


def detalles(mat, col, glow, seed, cara):
    h, w = col.shape[:2]
    r = np.random.default_rng(seed + 5)
    if mat == "piel":
        # venas azuladas
        for _ in range(max(1, (w * h) // 220)):
            x, y = r.integers(0, w), r.integers(0, h)
            for _s in range(r.integers(3, 8)):
                if 0 <= x < w and 0 <= y < h:
                    col[y, x] = lerp(col[y, x], rgb((58, 70, 128)), 0.75)
                x += int(r.integers(-1, 2))
                y += int(r.integers(0, 2))
        # manchas enfermas
        m = fbm(h, w, seed + 21, (5, 3))
        col[m > 0.68] = lerp(col[m > 0.68], rgb((168, 164, 86)), 0.45)
        col[m < 0.22] = lerp(col[m < 0.22], rgb((44, 52, 80)), 0.35)
        # pustulas (brillan)
        for _ in range(max(0, (w * h) // 400)):
            x, y = int(r.integers(1, max(2, w - 1))), int(r.integers(1, max(2, h - 1)))
            col[y, x] = rgb((190, 255, 120))
            glow[y, x] = (160, 255, 90, 170)
    elif mat == "bata":
        m = fbm(h, w, seed + 31, (6, 3))
        col[m > 0.62] = lerp(col[m > 0.62], rgb((104, 160, 72)), 0.55)      # manchas toxicas
        col[m < 0.2] = lerp(col[m < 0.2], rgb((120, 120, 108)), 0.5)       # mugre
        for _ in range(max(1, (w * h) // 300)):                              # sangre oscura / quemaduras
            x, y = r.integers(0, w), r.integers(0, h)
            L = int(r.integers(2, 7))
            for k in range(L):
                if 0 <= y + k < h and 0 <= x < w:
                    col[y + k, x] = lerp(col[y + k, x], rgb((60, 44, 40)), 0.8)
        # costuras verticales
        if w > 10:
            xs = int(w * 0.5)
            col[:, xs] *= 0.78
    elif mat == "hueso":
        for _ in range(max(1, (w * h) // 160)):
            x, y = r.integers(0, w), r.integers(0, h)
            for _s in range(int(r.integers(3, 7))):
                if 0 <= x < w and 0 <= y < h:
                    col[y, x] *= 0.55
                x += int(r.integers(-1, 2))
                y += 1
        # manchas de sangre seca en la punta
        col[: max(1, h // 6)] = lerp(col[: max(1, h // 6)], rgb((92, 40, 36)), 0.35)
    elif mat == "carne":
        m = fbm(h, w, seed + 41, (4, 2))
        col[m > 0.66] = lerp(col[m > 0.66], rgb((96, 40, 100)), 0.6)
        for _ in range(max(1, (w * h) // 90)):
            x, y = r.integers(0, w), r.integers(0, h)
            col[y, x] = rgb((255, 150, 150))
        # pustulas verdes que brillan
        for _ in range(max(1, (w * h) // 140)):
            x, y = r.integers(1, max(2, w - 1)), r.integers(1, max(2, h - 1))
            col[y, x] = rgb((150, 255, 90))
            glow[y, x] = (130, 255, 80, 230)
    elif mat == "metal":
        col[:: 3] *= 1.12
        for _ in range(max(1, (w * h) // 80)):
            x, y = r.integers(0, w), r.integers(0, h)
            col[y, x] = rgb((130, 100, 70))
    return col, glow


def pintar_generico(cu, atlas, glow, rects):
    mat = cu["mat"]
    for cara, (x, y, fw, fh) in rects.items():
        seed = zlib.crc32((cu["id"] + cara).encode()) & 0xFFFF
        col = base_material(mat, fw, fh, seed, cara)
        g = np.zeros((fh, fw, 4), np.float32)
        col, g = detalles(mat, col, g, seed, cara)
        col = oscurecer_bordes(col, 0.30 if mat != "tubo" else 0.15)
        atlas[y:y + fh, x:x + fw, :3] = col
        atlas[y:y + fh, x:x + fw, 3] = 255
        glow[y:y + fh, x:x + fw] = np.maximum(glow[y:y + fh, x:x + fw], g)


# ------------------------------------------------------------------ pintados especiales
SS = 6   # supersampling para dibujos a mano


def lienzo(fw, fh, base):
    """Devuelve (imagen RGB grande ya con la base, glow RGBA grande)."""
    base_img = Image.fromarray(np.clip(base, 0, 255).astype(np.uint8)).resize((fw * SS, fh * SS), Image.NEAREST)
    return base_img, Image.new("RGBA", (fw * SS, fh * SS), (0, 0, 0, 0))


def volcar(img, gimg, fw, fh):
    a = np.asarray(img.convert("RGB").resize((fw, fh), Image.BOX), dtype=np.float32)
    g = np.asarray(gimg.resize((fw, fh), Image.BOX), dtype=np.float32)
    return a, g


def elipse(d, cx, cy, rx, ry, fill, s):
    d.ellipse([(cx - rx) * s, (cy - ry) * s, (cx + rx) * s, (cy + ry) * s], fill=fill)


def pintar_craneo(cu, atlas, glow, rects):
    pintar_generico(cu, atlas, glow, rects)
    # --- CARA FRONTAL  (x: -8..8, y: 0..18)
    x, y, fw, fh = rects["front"]
    base = atlas[y:y + fh, x:x + fw, :3].copy()
    img, gim = lienzo(fw, fh, base)
    d = ImageDraw.Draw(img, "RGBA")
    dg = ImageDraw.Draw(gim, "RGBA")
    sx, sy = fw / 16.0, fh / 18.0
    S = SS

    def P(ux, uy):          # unidades -> texels
        return (ux + 8) * sx, (18 - uy) * sy

    # sombras profundas bajo la ceja y pomulos
    for ex in (-3.8, 3.8):
        px, py = P(ex, 10.2)
        elipse(d, px, py, 4.3 * sx, 3.9 * sy, (20, 8, 24, 255), S)       # cuenca
        elipse(d, px, py, 3.6 * sx, 3.2 * sy, (6, 2, 10, 255), S)
        # venas moradas alrededor
        for k in range(9):
            a = rng.random() * 6.28
            r0, r1 = 4.2 * sx, (5.2 + rng.random() * 2.6) * sx
            d.line([(px + math.cos(a) * r0) * S, (py + math.sin(a) * r0) * S,
                    (px + math.cos(a) * r1) * S, (py + math.sin(a) * r1) * S],
                   fill=(70, 50, 120, 200), width=max(1, int(S * 0.5)))
    # nariz sin cartilago (dos ranuras)
    for nx in (-0.9, 0.9):
        px, py = P(nx, 6.0)
        d.polygon([((px - 0.35 * sx) * S, (py - 1.4 * sy) * S), ((px + 0.35 * sx) * S, (py - 1.4 * sy) * S),
                   ((px + 0.15 * sx) * S, (py + 1.4 * sy) * S), ((px - 0.15 * sx) * S, (py + 1.4 * sy) * S)],
                  fill=(8, 2, 6, 255))
    # hueso nasal expuesto
    px, py = P(0, 8.2)
    d.polygon([((px - 0.7 * sx) * S, (py - 1.6 * sy) * S), ((px + 0.7 * sx) * S, (py - 1.6 * sy) * S),
               ((px + 0.2 * sx) * S, (py + 1.2 * sy) * S), ((px - 0.2 * sx) * S, (py + 1.2 * sy) * S)],
              fill=(214, 204, 168, 255))
    # cicatrices con puntos de sutura (diagonal sobre la mejilla izquierda)
    p0, p1 = P(-7.2, 7.2), P(-2.6, 2.8)
    d.line([p0[0] * S, p0[1] * S, p1[0] * S, p1[1] * S], fill=(60, 24, 30, 255), width=int(S * 1.1))
    for k in range(7):
        t = (k + 0.5) / 7
        cx, cy = lerp(p0[0], p1[0], t), lerp(p0[1], p1[1], t)
        d.line([(cx - 1.0) * S, (cy - 1.0) * S, (cx + 1.0) * S, (cy + 1.0) * S], fill=(24, 20, 20, 255), width=int(S * 0.6))
        d.line([(cx - 1.0) * S, (cy + 1.0) * S, (cx + 1.0) * S, (cy - 1.0) * S], fill=(24, 20, 20, 255), width=int(S * 0.6))
    # tumor / ampolla en el pomulo derecho
    px, py = P(5.6, 4.4)
    elipse(d, px, py, 1.9 * sx, 1.9 * sy, (150, 120, 70, 255), S)
    elipse(d, px, py, 1.1 * sx, 1.1 * sy, (190, 255, 110, 255), S)
    elipse(dg, px, py, 1.1 * sx, 1.1 * sy, (160, 255, 90, 220), S)
    # encias superiores + bordes de la boca (zona y 0..2.4)
    for yy0 in (0.0,):
        d.rectangle([0, (fh - 2.6 * sy) * S, fw * S, fh * S], fill=(60, 14, 22, 255))
    # lagrimones de liquido verde que bajan desde los ojos
    for ex, L in ((-3.8, 6.0), (3.8, 4.4)):
        px, py = P(ex + 0.5, 8.2)
        d.line([px * S, py * S, (px + 0.2) * S, (py + L * sy) * S], fill=(120, 230, 70, 170), width=int(S * 0.9))
        dg.line([px * S, py * S, (px + 0.2) * S, (py + L * sy) * S], fill=(120, 255, 80, 110), width=int(S * 0.9))
    a, g = volcar(img, gim, fw, fh)
    atlas[y:y + fh, x:x + fw, :3] = a
    glow[y:y + fh, x:x + fw] = np.maximum(glow[y:y + fh, x:x + fw], g)

    # --- palatal (cara inferior de la cabeza): paladar y dientes superiores
    x, y, fw, fh = rects["bottom"]
    atlas[y:y + fh, x:x + fw, :3] = np.array([70, 18, 30], np.float32)
    n = fbm(fh, fw, 77, (3, 2))
    atlas[y:y + fh, x:x + fw, :3] *= (0.7 + 0.6 * n)[..., None]
    # costillas del paladar
    for k in range(2, fh - 1, 3):
        atlas[y + k, x:x + fw, :3] *= 0.7

    # --- cara trasera: pelo ralo, cables
    x, y, fw, fh = rects["back"]
    r2 = np.random.default_rng(3)
    for _ in range(fw * fh // 6):
        xx, yy = int(r2.integers(0, fw)), int(r2.integers(0, fh // 2 + 2))
        atlas[y + yy, x + xx, :3] = rgb((110, 112, 100)) * (0.5 + r2.random() * 0.6)
    # --- cara superior: calva con pelos
    x, y, fw, fh = rects["top"]
    for _ in range(fw * fh // 5):
        xx, yy = int(r2.integers(0, fw)), int(r2.integers(0, fh))
        atlas[y + yy, x + xx, :3] = rgb((120, 122, 108)) * (0.5 + r2.random() * 0.6)


def pintar_ceja(cu, atlas, glow, rects):
    pintar_generico(cu, atlas, glow, rects)
    x, y, fw, fh = rects["front"]
    atlas[y:y + fh, x:x + fw, :3] *= 0.62
    atlas[y:y + max(1, fh // 3), x:x + fw, :3] *= 0.8
    # grietas
    for xx in range(2, fw, 7):
        atlas[y:y + fh, x + xx, :3] *= 0.6
    x, y, fw, fh = rects["bottom"]
    atlas[y:y + fh, x:x + fw, :3] *= 0.4


def pintar_mandibula(cu, atlas, glow, rects):
    pintar_generico(cu, atlas, glow, rects)
    # --- cara superior: interior de la boca (lengua + encias + huecos de dientes)
    x, y, fw, fh = rects["top"]
    n = fbm(fh, fw, 123, (3, 2))
    col = np.zeros((fh, fw, 3), np.float32)
    col[:] = lerp(rgb((70, 14, 26)), rgb((180, 60, 80)), n[..., None])
    # lengua al centro
    yy, xx = np.mgrid[0:fh, 0:fw].astype(np.float32)
    lengua = (((xx - fw / 2) / (fw * 0.30)) ** 2 + ((yy - fh * 0.55) / (fh * 0.32)) ** 2) < 1
    col[lengua] = lerp(rgb((190, 70, 90)), rgb((110, 30, 50)), n[lengua][..., None])
    # surco de la lengua
    col[:, fw // 2] *= 0.72
    atlas[y:y + fh, x:x + fw, :3] = col
    glow[y:y + fh, x:x + fw] = np.maximum(glow[y:y + fh, x:x + fw], (0, 0, 0, 0))
    # baba verde brillante
    for _ in range(fw * fh // 40):
        xx, yy = int(rng.random() * fw), int(rng.random() * fh)
        atlas[y + yy, x + xx, :3] = (150, 255, 110)
        glow[y + yy, x + xx] = (120, 255, 80, 160)
    # --- frente de la mandibula: labio roto, puntadas, baba
    x, y, fw, fh = rects["front"]
    img, gim = lienzo(fw, fh, atlas[y:y + fh, x:x + fw, :3].copy())
    d = ImageDraw.Draw(img, "RGBA")
    dg = ImageDraw.Draw(gim, "RGBA")
    for k in range(9):
        cx = (k + 0.5) * fw / 9
        d.line([cx * SS, 0, cx * SS, fh * 0.32 * SS], fill=(40, 20, 20, 255), width=int(SS * 0.7))
        d.line([(cx - 1.1) * SS, fh * 0.16 * SS, (cx + 1.1) * SS, fh * 0.16 * SS], fill=(40, 20, 20, 255), width=int(SS * 0.6))
    for dx in (0.2, 0.55, 0.8):
        L = fh * (0.6 + rng.random() * 0.4)
        d.line([dx * fw * SS, fh * 0.45 * SS, dx * fw * SS, L * SS], fill=(130, 240, 80, 190), width=int(SS * 1.0))
        dg.line([dx * fw * SS, fh * 0.45 * SS, dx * fw * SS, L * SS], fill=(130, 255, 80, 150), width=int(SS * 1.0))
    a, g = volcar(img, gim, fw, fh)
    atlas[y:y + fh, x:x + fw, :3] = a
    glow[y:y + fh, x:x + fw] = np.maximum(glow[y:y + fh, x:x + fw], g)


def pintar_brazo(cu, atlas, glow, rects):
    pintar_generico(cu, atlas, glow, rects)
    # costuras en espiral y venas verdes que brillan un poco
    r2 = np.random.default_rng(zlib.crc32(cu["id"].encode()) & 0xFFFF)
    for cara in ("front", "back", "left", "right"):
        x, y, fw, fh = rects[cara]
        for yy in range(2, fh - 1, 9):
            atlas[y + yy, x:x + fw, :3] *= 0.55
            for xx in range(0, fw, 3):
                atlas[y + yy - 1: y + yy + 2, x + xx, :3] *= 0.5
        for _ in range(3):
            xx = int(r2.integers(1, max(2, fw - 1)))
            yy = int(r2.integers(0, fh - 8))
            for k in range(8):
                atlas[y + yy + k, min(x + fw - 1, x + xx + (k // 3)), :3] = rgb((120, 255, 110))
                glow[y + yy + k, min(x + fw - 1, x + xx + (k // 3))] = (110, 255, 90, 130)


def pintar_palma(cu, atlas, glow, rects):
    pintar_generico(cu, atlas, glow, rects)
    for cara in ("front", "back"):
        x, y, fw, fh = rects[cara]
        # callos y lineas de la mano
        for k in range(3):
            atlas[y + int(fh * (0.25 + k * 0.22)), x:x + fw, :3] *= 0.6


def pintar_dedo(cu, atlas, glow, rects):
    pintar_generico(cu, atlas, glow, rects)
    for cara in ("front", "back", "left", "right"):
        x, y, fw, fh = rects[cara]
        for yy in range(fh // 2, fh, max(2, fh // 3)):
            atlas[y + yy, x:x + fw, :3] *= 0.6


def pintar_ojo(cu, atlas, glow, rects):
    pintar_generico(cu, atlas, glow, rects)
    x, y, fw, fh = rects["front"]
    img, gim = lienzo(fw, fh, np.zeros((fh, fw, 3), np.float32) + rgb((14, 22, 6)))
    d = ImageDraw.Draw(img, "RGBA")
    dg = ImageDraw.Draw(gim, "RGBA")
    elipse(d, fw / 2, fh / 2, fw * 0.36, fh * 0.46, (120, 190, 30, 255), SS)
    elipse(d, fw / 2, fh / 2, fw * 0.26, fh * 0.36, (230, 255, 90, 255), SS)
    d.rectangle([(fw / 2 - fw * 0.045) * SS, fh * 0.08 * SS, (fw / 2 + fw * 0.045) * SS, fh * 0.92 * SS], fill=(10, 20, 0, 255))
    elipse(dg, fw / 2, fh / 2, fw * 0.30, fh * 0.40, (200, 255, 70, 255), SS)
    dg.rectangle([(fw / 2 - fw * 0.045) * SS, fh * 0.08 * SS, (fw / 2 + fw * 0.045) * SS, fh * 0.92 * SS], fill=(0, 0, 0, 0))
    a, g = volcar(img, gim, fw, fh)
    atlas[y:y + fh, x:x + fw, :3] = a
    glow[y:y + fh, x:x + fw] = g
    for cara in ("top", "bottom", "left", "right", "back"):
        xx, yy, fw2, fh2 = rects[cara]
        atlas[yy:yy + fh2, xx:xx + fw2, :3] = rgb((14, 22, 6))


def pintar_cristal(cu, atlas, glow, rects):
    # cristal cuarteado: telarana de grietas
    for cara, (x, y, fw, fh) in rects.items():
        img = Image.new("RGBA", (fw * SS, fh * SS), (150, 215, 190, 70))
        d = ImageDraw.Draw(img)
        if cara in ("front", "back"):
            cx, cy = fw * 0.35, fh * 0.4
            for k in range(11):
                a = k * 6.283 / 11 + rng.random() * 0.4
                L = fw * (0.5 + rng.random() * 0.6)
                d.line([cx * SS, cy * SS, (cx + math.cos(a) * L) * SS, (cy + math.sin(a) * L) * SS],
                       fill=(235, 255, 245, 255), width=max(1, int(SS * 0.35)))
            for r in (fw * 0.18, fw * 0.34):
                d.ellipse([(cx - r) * SS, (cy - r) * SS, (cx + r) * SS, (cy + r) * SS],
                          outline=(220, 250, 240, 200), width=max(1, int(SS * 0.25)))
        a = np.asarray(img.resize((fw, fh), Image.BOX), dtype=np.float32)
        atlas[y:y + fh, x:x + fw] = a


def pintar_jeringa(cu, atlas, glow, rects):
    for cara, (x, y, fw, fh) in rects.items():
        img = Image.new("RGBA", (fw * SS, fh * SS), (190, 215, 205, 255))
        d = ImageDraw.Draw(img)
        dg_img = Image.new("RGBA", (fw * SS, fh * SS), (0, 0, 0, 0))
        dg = ImageDraw.Draw(dg_img)
        if cara in ("front", "back", "left", "right"):
            nivel = fh * 0.30
            d.rectangle([fw * 0.12 * SS, nivel * SS, fw * 0.88 * SS, fh * 0.97 * SS], fill=(90, 235, 80, 255))
            dg.rectangle([fw * 0.12 * SS, nivel * SS, fw * 0.88 * SS, fh * 0.97 * SS], fill=(110, 255, 80, 255))
            for k in range(0, int(fh), 4):
                d.line([0, k * SS, fw * (0.35 if k % 8 == 0 else 0.2) * SS, k * SS], fill=(30, 50, 40, 255), width=max(1, int(SS * 0.4)))
            # burbujas
            for _ in range(6):
                bx, by = rng.random() * fw, nivel + rng.random() * (fh - nivel)
                elipse(d, bx, by, 0.5, 0.5, (210, 255, 190, 255), SS)
        else:
            d.rectangle([0, 0, fw * SS, fh * SS], fill=(150, 255, 120, 255))
            dg.rectangle([0, 0, fw * SS, fh * SS], fill=(130, 255, 90, 255))
        a = np.asarray(img.resize((fw, fh), Image.BOX), dtype=np.float32)
        g = np.asarray(dg_img.resize((fw, fh), Image.BOX), dtype=np.float32)
        atlas[y:y + fh, x:x + fw] = a
        glow[y:y + fh, x:x + fw] = np.maximum(glow[y:y + fh, x:x + fw], g)


def pintar_tubo(cu, atlas, glow, rects):
    for cara, (x, y, fw, fh) in rects.items():
        n = fbm(fh, fw, zlib.crc32((cu["id"] + cara).encode()) & 0xFFFF, (5, 3))
        col = lerp(rgb((20, 130, 70)), rgb((130, 255, 150)), n[..., None])
        for yy in range(0, fh, 5):                 # anillos de goma
            col[yy] = rgb((20, 40, 30))
        atlas[y:y + fh, x:x + fw, :3] = col
        atlas[y:y + fh, x:x + fw, 3] = 255
        g = np.zeros((fh, fw, 4), np.float32)
        g[..., :3] = col
        g[..., 3] = 200
        for yy in range(0, fh, 5):
            g[yy, :, 3] = 40
        glow[y:y + fh, x:x + fw] = g


ESPECIALES = {
    "craneo": pintar_craneo, "ceja": pintar_ceja, "mandibula": pintar_mandibula,
    "brazo": pintar_brazo, "palma": pintar_palma, "dedo": pintar_dedo,
}
POR_MATERIAL = {"ojo": pintar_ojo, "cristal": pintar_cristal, "jeringa": pintar_jeringa, "tubo": pintar_tubo}


def main(modulo=None):
    cubos, alto = empaquetar()
    atlas = np.zeros((ATLAS, ATLAS, 4), np.float32)
    glow = np.zeros((ATLAS, ATLAS, 4), np.float32)
    atlas[..., :3] = (255, 0, 255)           # magenta = zona sin usar (se nota si algo sale mal)
    atlas[..., 3] = 255
    for cu in cubos:
        rects = caras(cu)
        f = ESPECIALES_EXTRA.get(cu.get("especial")) or ESPECIALES.get(cu.get("especial")) or MAT_EXTRA.get(cu["mat"]) or POR_MATERIAL.get(cu["mat"]) or pintar_generico
        f(cu, atlas, glow, rects)
    # limpia magenta de la zona no usada
    mask = (atlas[..., 0] == 255) & (atlas[..., 1] == 0) & (atlas[..., 2] == 255)
    atlas[mask] = (0, 0, 0, 0)

    os.makedirs(TEX_DIR, exist_ok=True)
    Image.fromarray(np.clip(atlas, 0, 255).astype(np.uint8), "RGBA").save(os.path.join(TEX_DIR, TEX_BASE + ".png"))
    gl = np.clip(glow, 0, 255).astype(np.uint8)
    Image.fromarray(gl, "RGBA").save(os.path.join(TEX_DIR, TEX_BASE + "_glow.png"))

    for cu in cubos:
        tot = 0
        for (x, y, fw, fh) in caras(cu).values():
            tot += float(glow[y:y + fh, x:x + fw, 3].sum())
        cu['brillo'] = tot > 0
    emitir_java(cubos)
    print("Atlas usado: %d/%d px de alto, %d cubos, %d partes" % (alto, ATLAS, len(cubos), len(M.PARTES)))


def f(v):
    t = ("%.4f" % v).rstrip("0")
    if t.endswith("."):
        t += "0"
    return t + "f"


def emitir_java(cubos):
    nombres = [p["nombre"] for p in M.PARTES]
    indice = {n: i for i, n in enumerate(nombres)}
    L = []
    L.append("package net.cientifico.client.modelo;\n")
    L.append("/** GENERADO por tools/pintar.py a partir de tools/modelo_def.py. No editar a mano. */")
    L.append("public final class %s {" % JAVA_CLASE)
    L.append("    private %s() {}\n" % JAVA_CLASE)
    L.append("    public static final int ATLAS = %d;" % ATLAS)
    L.append("    public static final int NUM_PARTES = %d;\n" % len(M.PARTES))
    L.append("    public static final String[] NOMBRES = {")
    for i in range(0, len(nombres), 6):
        L.append("        " + ", ".join('"%s"' % n for n in nombres[i:i + 6]) + ",")
    L.append("    };\n")
    L.append("    /** Indice del padre de cada parte (-1 = raiz). */")
    L.append("    public static final int[] PADRE = {")
    pads = [indice[p["padre"]] if p["padre"] else -1 for p in M.PARTES]
    for i in range(0, len(pads), 16):
        L.append("        " + ", ".join(str(v) for v in pads[i:i + 16]) + ",")
    L.append("    };\n")
    L.append("    /** Pivote (x,y,z) y rotacion de reposo (rx,ry,rz) de cada parte. */")
    L.append("    public static final float[][] PIVOTE = {")
    for p in M.PARTES:
        L.append("        {%s, %s, %s, %s, %s, %s}," % tuple(f(v) for v in (*p["pivote"], *p["rot"])))
    L.append("    };\n")
    L.append("    /** Cubo: parte, x,y,z, w,h,d (unidades), u,v,tw,th,td (texels), brilla(0/1). */")
    L.append("    public static final float[][] CUBOS = {")
    for cu in sorted(cubos, key=lambda c_: c_["_parte"]):
        L.append("        {%d, %s, %s, %s, %s, %s, %s, %d, %d, %d, %d, %d, %d}," % (
            cu["_parte"], f(cu["x"]), f(cu["y"]), f(cu["z"]), f(cu["w"]), f(cu["h"]), f(cu["d"]),
            cu["_u"], cu["_v"], cu["_tw"], cu["_th"], cu["_td"], 1 if cu.get("brillo") else 0))
    L.append("    };")
    L.append("}")
    os.makedirs(JAVA_DIR, exist_ok=True)
    with open(os.path.join(JAVA_DIR, JAVA_CLASE + ".java"), "w", encoding="utf-8") as fh:
        fh.write("\n".join(L) + "\n")


if __name__ == "__main__":
    main()
