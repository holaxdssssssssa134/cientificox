"""Geometria de la Cientifica Desertora (3D, pelirroja, amable). Mismas convenciones que modelo_def.py."""
PARTES = []


def parte(nombre, padre, pivote, cubos=(), rot=(0, 0, 0)):
    PARTES.append(dict(nombre=nombre, padre=padre, pivote=tuple(pivote), rot=tuple(rot), cubos=list(cubos)))


def c(x, y, z, w, h, d, mat, **kw):
    d_ = dict(x=x, y=y, z=z, w=w, h=h, d=d, mat=mat)
    d_.update(kw)
    return d_


parte("raiz", None, (0, 0, 0))
# ---- piernas
for lado, sx in (("i", -2.2), ("d", 2.2)):
    parte("pierna_" + lado, "raiz", (sx, 0, 0), [
        c(-2.0, -14, -2.0, 4.0, 14, 4.0, "medias", id="pierna" + lado),
        c(-2.2, -16.2, -2.4, 4.4, 3.0, 5.6, "zapato", id="zapato" + lado),
    ])
parte("falda", "raiz", (0, 0, 0), [
    c(-5.3, -8.5, -3.3, 10.6, 9.0, 6.6, "bata_limpia", id="falda", especial="falda"),
])
# ---- torso
parte("torso", "raiz", (0, 0, 0), [
    c(-4.0, 0, -2.3, 8.0, 13.0, 4.6, "camisa", id="camisa"),
    c(-4.7, 0.4, -2.8, 9.4, 12.6, 5.6, "bata_limpia", id="bata", especial="bata"),
])
parte("insignia", "torso", (2.3, 8.2, 2.85), [c(-0.7, -0.7, 0, 1.4, 1.4, 0.3, "azul_glow", id="insignia")])
parte("colgante", "torso", (0, 6.2, 2.9), [c(-0.7, -0.7, 0, 1.4, 1.4, 0.35, "azul_glow", id="colgante")])
parte("cuello", "torso", (0, 13, 0), [c(-1.6, 0, -1.6, 3.2, 2.4, 3.2, "piel_clara", id="cuello")])

# ---- cabeza
parte("cabeza", "cuello", (0, 2.0, 0), [
    c(-4.8, 0, -4.8, 9.6, 9.6, 9.6, "piel_clara", id="cabeza", especial="cara"),
    c(-5.2, 7.5, -5.2, 10.4, 3.0, 10.4, "pelo", id="pelo_tapa"),
    c(-5.5, 0.6, -5.2, 1.0, 9.6, 10.2, "pelo", id="pelo_ladoI"),
    c(4.5, 0.6, -5.2, 1.0, 9.6, 10.2, "pelo", id="pelo_ladoD"),
    c(-5.3, -0.3, -5.5, 10.6, 10.8, 1.2, "pelo", id="pelo_nuca"),
    # flequillo: mechones separados (sin transparencias)
    c(-5.0, 6.2, 4.8, 2.4, 3.4, 0.9, "pelo", id="fle0"),
    c(-2.8, 6.9, 4.9, 2.0, 2.8, 0.9, "pelo", id="fle1"),
    c(-0.9, 6.4, 5.0, 1.9, 3.2, 0.9, "pelo", id="fle2"),
    c(0.9, 6.9, 4.9, 2.0, 2.8, 0.9, "pelo", id="fle3"),
    c(2.8, 6.2, 4.8, 2.4, 3.4, 0.9, "pelo", id="fle4"),
    # broches (X amarilla/naranja)
    c(-4.4, 8.0, 5.55, 2.2, 0.5, 0.3, "amarillo", id="broche0"),
    c(-4.4, 7.4, 5.55, 2.2, 0.5, 0.3, "amarillo", id="broche1"),
])
parte("mechon_i", "cabeza", (-5.0, 8.0, 4.4), [c(-1.2, -10.5, -0.8, 2.4, 10.5, 1.8, "pelo", id="mechonI")])
parte("mechon_d", "cabeza", (5.0, 8.0, 4.4), [c(-1.2, -10.5, -0.8, 2.4, 10.5, 1.8, "pelo", id="mechonD")])
parte("pelo_atras", "cabeza", (0, 9.0, -5.0), [c(-5.2, -20.5, -2.4, 10.4, 20.5, 2.6, "pelo", id="pelo_atras", especial="largo")])
parte("ahoge", "cabeza", (0.5, 10.2, 0), [c(-0.5, 0, -0.5, 1.0, 2.8, 1.0, "pelo", id="ahoge")], rot=(0, 0, 0.35))
parte("coleta0", "cabeza", (6.3, 7.3, 2.6), [
    c(-1.8, -0.9, -1.8, 3.6, 1.8, 3.6, "amarillo", id="lazo"),
    c(-1.5, -6.5, -1.5, 3.0, 5.7, 3.0, "pelo", id="coleta0"),
], rot=(0.10, 0, -0.18))
parte("coleta1", "coleta0", (0, -6.5, 0), [c(-1.4, -6.2, -1.4, 2.8, 6.2, 2.8, "pelo", id="coleta1")])
parte("coleta2", "coleta1", (0, -6.2, 0), [c(-1.1, -5.6, -1.1, 2.2, 5.6, 2.2, "pelo", id="coleta2")])
for lado, sx in (("i", -2.5), ("d", 2.5)):
    parte("parpado_" + lado, "cabeza", (sx, 6.1, 4.83), [c(-1.9, -3.3, 0, 3.8, 3.3, 0.14, "piel_clara", id="parpado" + lado, especial="parpado")])
parte("boca", "cabeza", (0, 1.85, 4.83), [c(-0.9, -0.5, 0, 1.8, 1.0, 0.16, "boca_int", id="boca")])

# ---- brazos
for lado, s in (("i", -1), ("d", 1)):
    parte("hombro_" + lado, "torso", (s * 5.6, 12.2, 0), [])
    parte("brazo_" + lado, "hombro_" + lado, (0, 0, 0), [
        c(-1.9, -6.8, -1.9, 3.8, 6.8, 3.8, "bata_limpia", id="brazo" + lado, especial="manga"),
    ])
    parte("antebrazo_" + lado, "brazo_" + lado, (0, -6.8, 0), [
        c(-1.8, -6.2, -1.8, 3.6, 6.2, 3.6, "bata_limpia", id="ante" + lado, especial="manga"),
        c(-2.0, -6.3, -2.0, 4.0, 1.8, 4.0, "azul", id="punho" + lado),
    ])
    parte("mano_" + lado, "antebrazo_" + lado, (0, -6.2, 0), [
        c(-1.6, -3.4, -1.6, 3.2, 3.4, 3.2, "piel_clara", id="mano" + lado),
    ])
    parte("pulgar_" + lado, "mano_" + lado, (-s * 1.6, -0.8, 0.8), [
        c(-0.6, -2.0, -0.6, 1.2, 2.0, 1.2, "piel_clara", id="pulgar" + lado),
    ], rot=(0, 0, s * 0.5))
