#!/usr/bin/env python3
"""
Definicion GEOMETRICA del Cientifico Mutado (fuente unica de verdad).

Convenciones (1 unidad = 1/16 de bloque):
  +x = derecha de la pantalla, +y = arriba, +z = hacia el espectador (el frente de la criatura).
Cada parte tiene un pivote (relativo a su padre) y cubos [x,y,z,w,h,d] (esquina minima + tamaño).
Cada cubo tiene un material que decide como se pinta (ver pintar.py).
"""

PARTES = []   # lista ordenada (padres antes que hijos)


def parte(nombre, padre, pivote, cubos=(), rot=(0, 0, 0)):
    PARTES.append(dict(nombre=nombre, padre=padre, pivote=tuple(pivote),
                       rot=tuple(rot), cubos=list(cubos)))


def c(x, y, z, w, h, d, mat, **kw):
    d_ = dict(x=x, y=y, z=z, w=w, h=h, d=d, mat=mat)
    d_.update(kw)
    return d_


# ------------------------------------------------------------------ CUERPO
parte("raiz", None, (0, 0, 0))
parte("torso", "raiz", (0, 0, 0), [
    c(-11, 0, -6, 22, 20, 12, "bata", id="pecho"),
    c(-9, -4, -5, 18, 5, 10, "bata", id="cintura"),
    # costillas expuestas (hueco del abdomen, lado izquierdo del espectador)
    c(-10.2, 4, 0.5, 7, 11, 6.2, "carne", id="herida"),
])
parte("costillas", "torso", (0, 0, 0), [
    c(-10.8, 5 + i * 2.4, 5.6, 7.2, 1.1, 1.8, "hueso", id="costilla%d" % i) for i in range(4)
])
# solapas / cuello de la bata
parte("cuello_bata_i", "torso", (-6, 19, 3), [
    c(-4.5, 0, -1, 5, 8, 2.4, "bata", id="solapaI"),
], rot=(-0.25, 0.0, 0.35))
parte("cuello_bata_d", "torso", (6, 19, 3), [
    c(-0.5, 0, -1, 5, 8, 2.4, "bata", id="solapaD"),
], rot=(-0.25, 0.0, -0.35))
# hombreras rotas
parte("hombro_i_pad", "torso", (-12, 18, 0), [
    c(-4.5, -1, -5, 6, 4, 10, "carne", id="padI"),
])
parte("hombro_d_pad", "torso", (12, 18, 0), [
    c(-1.5, -1, -5, 6, 4, 10, "carne", id="padD"),
])
# pinchos oseos en los hombros
for i, (sx, sy, sz, rz) in enumerate([(-14, 21, -1, 0.5), (-15, 18, 2, 0.9), (14, 21, -1, -0.5), (15, 18, 2, -0.9)]):
    parte("pincho%d" % i, "torso", (sx, sy, sz), [
        c(-1.4, 0, -1.4, 2.8, 9 - (i % 2) * 2, 2.8, "hueso", id="pincho%d" % i),
    ], rot=(0.0, 0.0, rz))

# ------------------------------------------------------------------ CABEZA
parte("cuello", "torso", (0, 18, 1), [
    c(-4, -1, -4, 8, 6, 8, "piel", id="cuello"),
])
parte("cabeza", "cuello", (0, 5, 0), [
    c(-8, 0, -8, 16, 18, 15, "piel", id="craneo", especial="craneo"),
    # cresta frontal / ceja
    c(-8.6, 11.8, 5.6, 17.2, 2.6, 3.0, "piel", id="ceja", especial="ceja"),
    # bulto cerebral expuesto (lado derecho del espectador)
    c(2.5, 13, -3, 6.5, 6.5, 7.5, "carne", id="tumor_cabeza", brillo=True),
    # cavidad trasera de la boca (evita ver "dentro" de la cabeza al abrirla)
    c(-6.5, -2.3, -6.5, 13, 3, 3, "oscuro", id="garganta"),
])
parte("mandibula", "cabeza", (0, 2.2, -6.0), [
    c(-7.2, -6.2, 0, 14.4, 6.2, 13.2, "piel", id="mandibula", especial="mandibula"),
    # colmillos inferiores
    c(-5.8, 0, 10.5, 1.7, 4.2, 1.7, "hueso", id="colmI0"),
    c(-1.4, 0, 11.6, 1.5, 3.2, 1.5, "hueso", id="colmI1"),
    c(2.2, 0, 11.6, 1.5, 3.2, 1.5, "hueso", id="colmI2"),
    c(4.2, 0, 10.5, 1.7, 4.2, 1.7, "hueso", id="colmI3"),
])
# colmillos superiores (cuelgan de la cabeza)
parte("dientes_sup", "cabeza", (0, 0, 0), [
    c(-5.5, -3.8, 6.4, 1.6, 4.2, 1.6, "hueso", id="colmS0"),
    c(-2.5, -2.8, 7.0, 1.4, 3.2, 1.4, "hueso", id="colmS1"),
    c(1.1, -2.8, 7.0, 1.4, 3.2, 1.4, "hueso", id="colmS2"),
    c(3.9, -3.8, 6.4, 1.6, 4.2, 1.6, "hueso", id="colmS3"),
])
# ojos como cubos hundidos que brillan
parte("ojo_i", "cabeza", (-3.8, 10.2, 7.0), [
    c(-2.0, -1.7, 0, 4.0, 3.4, 1.0, "ojo", id="ojoI"),
])
parte("ojo_d", "cabeza", (3.8, 10.2, 7.0), [
    c(-2.0, -1.7, 0, 4.0, 3.4, 1.0, "ojo", id="ojoD"),
])
# lentes rotos (marcos finos delante de los ojos)
parte("lentes", "cabeza", (0, 10.2, 8.1), [
    c(-7.4, -3.4, 0, 6.6, 0.8, 0.8, "metal", id="lenteIup"),
    c(-7.4, 2.4, 0, 6.6, 0.8, 0.8, "metal", id="lenteIdn"),
    c(-7.4, -3.4, 0, 0.8, 6.6, 0.8, "metal", id="lenteIl"),
    c(-0.9, -3.4, 0, 0.8, 6.6, 0.8, "metal", id="lenteIr"),
    c(0.9, -3.4, 0, 6.6, 0.8, 0.8, "metal", id="lenteDup"),
    c(0.9, 2.4, 0, 6.6, 0.8, 0.8, "metal", id="lenteDdn"),
    c(0.9, -3.4, 0, 0.8, 6.6, 0.8, "metal", id="lenteDl"),
    c(6.5, -3.4, 0, 0.8, 6.6, 0.8, "metal", id="lenteDr"),
    c(-1.0, 0.2, 0, 2.0, 0.8, 0.8, "metal", id="puente"),
    # cristal roto (cuarteado) delante del ojo izquierdo
    c(-6.6, -2.6, 0.25, 5.0, 5.0, 0.25, "cristal", id="cristalI"),
])
# jeringa clavada en la cabeza
parte("jeringa", "cabeza", (-4.5, 17.5, -1.0), [
    c(-1.6, 1.0, -1.6, 3.2, 9.5, 3.2, "jeringa", id="barril", brillo=True),
    c(-2.4, 10.4, -2.4, 4.8, 1.1, 4.8, "metal", id="aleta"),
    c(-0.7, 11.5, -0.7, 1.4, 4.0, 1.4, "metal", id="embolo"),
    c(-2.8, 15.3, -2.8, 5.6, 1.1, 5.6, "metal", id="pulgar"),
    c(-0.45, -2.5, -0.45, 0.9, 3.6, 0.9, "metal", id="aguja"),
], rot=(0.0, 0.0, 0.28))
# antenas / tubos clavados en el craneo
parte("tubo_cr0", "cabeza", (5.5, 18, 2.5), [
    c(-0.8, 0, -0.8, 1.6, 6.5, 1.6, "tubo", id="tcr0", brillo=True)], rot=(0.0, 0.0, -0.45))
parte("tubo_cr1", "cabeza", (7.0, 14, -2.5), [
    c(-0.8, 0, -0.8, 1.6, 5.5, 1.6, "tubo", id="tcr1", brillo=True)], rot=(0.3, 0.0, -0.9))

# ------------------------------------------------------------------ BRAZOS
def brazo(lado):
    s = -1 if lado == "i" else 1
    sx = s * 13.5
    parte("hombro_" + lado, "torso", (sx, 17, 0), [
        c(-4.5, -4, -4.5, 9, 6, 9, "carne", id="hombro" + lado),
    ])
    parte("brazo_" + lado, "hombro_" + lado, (0, -2, 0), [
        c(-3.5, -15, -3.5, 7, 15, 7, "piel", id="brazo" + lado, especial="brazo"),
        c(-4, -7, -4, 8, 5, 8, "bata", id="manga" + lado),
    ])
    parte("antebrazo_" + lado, "brazo_" + lado, (0, -15, 0), [
        c(-3, -17, -3, 6, 17, 6, "piel", id="ante" + lado, especial="brazo"),
        c(-3.4, -4, -3.4, 6.8, 2.4, 6.8, "metal", id="venda" + lado),
    ])
    parte("mano_" + lado, "antebrazo_" + lado, (0, -17, 0), [
        c(-3.6, -4.5, -2.6, 7.2, 4.5, 5.2, "piel", id="palma" + lado, especial="palma"),
    ])
    # cuatro dedos (cada uno con 2 falanges + garra)
    for k in range(4):
        fx = -2.9 + k * 1.95
        larg = [5.6, 6.6, 6.0, 5.0][k]
        parte("dedo%d_%s" % (k, lado), "mano_" + lado, (fx + 0.9, -4.3, 2.0 - (k % 2) * 0.2), [
            c(-0.85, -larg, -0.85, 1.7, larg, 1.7, "piel", id="dedo%d%s" % (k, lado), especial="dedo"),
        ])
        parte("falange%d_%s" % (k, lado), "dedo%d_%s" % (k, lado), (0, -larg, 0), [
            c(-0.75, -larg * 0.85, -0.75, 1.5, larg * 0.85, 1.5, "piel", id="falange%d%s" % (k, lado), especial="dedo"),
            c(-0.5, -larg * 0.85 - 3.0, -0.5, 1.0, 3.2, 1.0, "hueso", id="garra%d%s" % (k, lado)),
        ])
    # pulgar
    parte("pulgar_" + lado, "mano_" + lado, (-s * 3.4, -1.5, 1.0), [
        c(-0.9, -5.0, -0.9, 1.8, 5.0, 1.8, "piel", id="pulgar" + lado, especial="dedo"),
        c(-0.5, -8.0, -0.5, 1.0, 3.2, 1.0, "hueso", id="garrap" + lado),
    ], rot=(0.0, 0.0, s * 0.7))


brazo("i")
brazo("d")

# ------------------------------------------------------------------ TENTACULOS / CABLES DE LA ESPALDA
for k in range(5):
    ang = [(-9, 15, -6), (-4, 19, -6), (2, 17, -6.5), (7, 19, -6), (10, 14, -6)][k]
    prev = "torso"
    for sgm in range(4):
        piv = ang if sgm == 0 else (0, 5.2, 0)
        nombre = "tent%d_%d" % (k, sgm)
        parte(nombre, prev if sgm == 0 else "tent%d_%d" % (k, sgm - 1), piv, [
            c(-1.3 + sgm * 0.1, 0, -1.3 + sgm * 0.1, 2.6 - sgm * 0.35, 5.4, 2.6 - sgm * 0.35,
              "tubo", id="t%d_%d" % (k, sgm), brillo=True)
        ], rot=(0.0, 0.0, 0.0))
        prev = nombre
