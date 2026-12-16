"""Laboratorio de fondo (estatico). Origen = donde esta el personaje; la camara mira hacia -z."""
PARTES = []


def parte(nombre, padre, pivote, cubos=(), rot=(0, 0, 0)):
    PARTES.append(dict(nombre=nombre, padre=padre, pivote=tuple(pivote), rot=tuple(rot), cubos=list(cubos)))


def c(x, y, z, w, h, d, mat, **kw):
    d_ = dict(x=x, y=y, z=z, w=w, h=h, d=d, mat=mat)
    d_.update(kw)
    return d_


parte("raiz", None, (0, 0, 0))
cubos = []
# estructura
cubos += [c(-260, -40, -170, 520, 6, 230, "baldosa", id="suelo")]
cubos += [c(-260, -34, -106, 520, 170, 6, "pared", id="fondo")]
cubos += [c(-196, -34, -106, 6, 170, 120, "pared", id="paredI"), c(190, -34, -106, 6, 170, 120, "pared", id="paredD")]
cubos += [c(-260, 130, -170, 520, 6, 230, "pared", id="techo")]
# puerta central con ventanilla
cubos += [c(-26, -34, -99, 52, 82, 2.5, "puerta", id="puerta"), c(-30, 46, -99.5, 60, 5, 3, "metal", id="dintel")]
cubos += [c(-30, -34, -99.5, 4, 82, 3, "metal", id="jambaI"), c(26, -34, -99.5, 4, 82, 3, "metal", id="jambaD")]
# luces de techo
for i, x in enumerate((-120, 0, 120)):
    cubos += [c(x - 18, 124, -92, 36, 3, 14, "luz", id="luz%d" % i, brillo=True)]
    cubos += [c(x - 18, 124, -60, 36, 3, 14, "luz", id="luzb%d" % i, brillo=True)]
# estanterias con viales
for lado, x0 in (("I", -190), ("D", 70)):
    for nivel, y in enumerate((-2, 28, 58)):
        cubos += [c(x0, y, -100, 120, 2.2, 10, "estante", id="est%s%d" % (lado, nivel))]
        for k in range(15):
            alto = 6 + (k * 7 + nivel * 3) % 5
            cubos += [c(x0 + 4 + k * 7.6, y + 2.2, -97 + (k % 2) * 1.5, 4.2, alto, 4.2, "vial", id="vial%s%d_%d" % (lado, nivel, k), brillo=True)]
# tanques de cristal con liquido
for lado, x in (("I", -150), ("D", 150)):
    cubos += [c(x - 15, -34, -70, 30, 4, 30, "metal", id="base%s" % lado)]
    cubos += [c(x - 12, -30, -67, 24, 70, 24, "tanque", id="tanque%s" % lado, brillo=True)]
    cubos += [c(x - 15, 40, -70, 30, 4, 30, "metal", id="tapa%s" % lado)]
# mesas y monitores
for lado, x in (("I", -70), ("D", 70)):
    cubos += [c(x - 32, -34, -92, 64, 24, 26, "mesa", id="mesa%s" % lado)]
    cubos += [c(x - 14, -8, -84, 28, 18, 2.5, "pantalla", id="pant%s" % lado, brillo=True)]
    cubos += [c(x - 4, -10, -83, 8, 3, 6, "metal", id="soporte%s" % lado)]
# tuberias
cubos += [c(-260, 100, -102, 520, 4, 4, "tubo", id="tuboH0"), c(-260, 108, -100, 520, 3, 3, "metal", id="tuboH1")]
for i, x in enumerate((-100, -40, 40, 100)):
    cubos += [c(x - 2, -34, -101, 4, 170, 4, "metal", id="tuboV%d" % i)]
# cables colgando (solo en la variante mala)
cables = []
for i in range(8):
    cables += [c(-160 + i * 46 + (i % 3) * 5, 60 - (i % 4) * 8, -60 - (i % 3) * 14, 1.8, 70 + (i % 4) * 8, 1.8, "tubo", id="cable%d" % i, brillo=True)]
parte("lab", "raiz", (0, 0, 0), cubos)
parte("cables", "raiz", (0, 0, 0), cables)
