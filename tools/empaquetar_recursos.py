#!/usr/bin/env python3
"""
Empaqueta TODOS los archivos de src/main/resources como texto (base64) en varios JSON dentro de
src/main/recursos-embebidos/ :
    recursos_texto.json     (.json .toml .mcmeta  -> sounds.json, lang, mods.toml, pack.mcmeta ...)
    recursos_imagenes.json  (.png)
    recursos_sonidos.json   (.ogg)
    recursos_otros.json     (cualquier otro tipo, si lo hubiera)

Por que: algunos entornos descartan archivos al copiar el proyecto (hemos visto perder .png, .toml, .mcmeta y hasta
sounds.json) y el .jar sale incompleto. La tarea 'restaurarRecursos' de build.gradle recrea desde estos JSON cualquier archivo
que falte en src/main/resources, y la verificacion del .jar comprueba que TODOS esten dentro.

Uso: python3 tools/empaquetar_recursos.py     (ejecutalo despues de cambiar cualquier recurso)
"""
import base64, json, os, glob

RAIZ = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..")
RES = os.path.join(RAIZ, "src", "main", "resources")
SALIDA = os.path.join(RAIZ, "src", "main", "recursos-embebidos")

CATEGORIAS = [("texto", (".json", ".toml", ".mcmeta")), ("imagenes", (".png",)), ("sonidos", (".ogg",))]

grupos = {nombre: {} for nombre, _ in CATEGORIAS}
grupos["otros"] = {}
for raiz, _, archivos in os.walk(RES):
    for f in sorted(archivos):
        ruta = os.path.join(raiz, f)
        rel = os.path.relpath(ruta, RES).replace(os.sep, "/")
        destino = "otros"
        for nombre, exts in CATEGORIAS:
            if f.endswith(exts):
                destino = nombre
                break
        grupos[destino][rel] = base64.b64encode(open(ruta, "rb").read()).decode("ascii")

os.makedirs(SALIDA, exist_ok=True)
for viejo in glob.glob(os.path.join(SALIDA, "*.json")):
    os.remove(viejo)
total = 0
for nombre, datos in grupos.items():
    if not datos:
        continue
    ruta = os.path.join(SALIDA, "recursos_%s.json" % nombre)
    with open(ruta, "w", encoding="ascii") as fh:
        json.dump(datos, fh, indent=0, sort_keys=True)
    total += len(datos)
    print("%-22s %3d archivos  %.1f MB" % (os.path.basename(ruta), len(datos), os.path.getsize(ruta) / 1e6))
print("TOTAL %d archivos empaquetados" % total)
