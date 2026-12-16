#!/usr/bin/env python3
"""
Sonidos de la 2a parte: cielo azul, cupula, corazon, flashback, votacion, guerra de cielos, laboratorio,
y voces procesadas (rompercielo del villano + Desertora) con sus envolventes.
Uso: python3 tools/generar_sonidos2.py        (necesita numpy, scipy, ffmpeg)
"""
import os, subprocess
import numpy as np
import generar_sonidos as G
from generar_sonidos import SR, t_, lp, hp, bp, noise, env_ad, sat, guardar, rng, SND

FUENTES = os.path.join(os.path.dirname(__file__), "fuentes")


def acorde(freqs, dur, vib=0.003, suave=True):
    tt = t_(dur)
    y = np.zeros_like(tt)
    for i, f in enumerate(freqs):
        v = 1 + vib * np.sin(2 * np.pi * (0.2 + 0.07 * i) * tt + i)
        ph = 2 * np.pi * np.cumsum(f * v) / SR
        y += np.sin(ph) * (0.5 + 0.5 * np.sin(2 * np.pi * (0.05 + 0.02 * i) * tt + i * 1.3)) + 0.25 * np.sin(2 * ph)
    return y / len(freqs)


def campana(f, dur=2.5, brillo=1.0):
    tt = t_(dur)
    y = np.zeros_like(tt)
    for k, a in ((1, 1.0), (2.76, 0.5), (5.4, 0.25), (8.93, 0.12)):
        y += a * np.sin(2 * np.pi * f * k * tt) * np.exp(-tt * (2.0 + k * 0.9))
    return y * brillo


def reverb(x, tail=1.2, mix=0.35, seed=1):
    r = np.random.default_rng(seed).standard_normal(int(SR * tail)) * np.exp(-np.arange(int(SR * tail)) / (SR * tail / 4.5))
    r = lp(r, 5000)
    w = np.convolve(x, r / np.sqrt((r ** 2).sum()), mode="full")[: len(x)]
    return x * (1 - mix) + w * mix * 2.2


def amanecer_azul(dur=7.0):
    tt = t_(dur)
    pad = acorde([261.6, 329.6, 392.0, 523.3, 659.3, 784.0], dur) * np.minimum(1, tt / 2.5) * np.exp(-np.maximum(0, tt - 5) * 0.8)
    y = pad * 0.9
    r = np.random.default_rng(7)
    for i in range(12):
        t0 = 0.6 + i * 0.45 + r.random() * 0.2
        c = campana([523.3, 659.3, 784.0, 1046.5, 1318.5][i % 5], 2.0, 0.35)
        s = int(t0 * SR)
        y[s:s + len(c)] += c[: len(y) - s]
    y += hp(noise(dur), 3000) * 0.04 * np.minimum(1, tt / 3) * np.exp(-np.maximum(0, tt - 5) * 1.0)
    return reverb(y, 1.6, 0.35)


def cupula(dur=9.0):
    tt = t_(dur)
    f = 180 + 700 * (tt / dur) ** 1.6
    sw = np.sin(2 * np.pi * np.cumsum(f) / SR) * (tt / dur) ** 1.4 * 0.5
    hum = acorde([98.0, 147.0, 196.0], dur) * np.minimum(1, tt / 3) * 0.9
    cr = np.zeros_like(tt)
    r = np.random.default_rng(11)
    for i in range(34):                                     # cristalizacion: tintineos agudos
        t0 = (i / 34) ** 0.8 * dur * 0.92
        c = campana(1200 + r.random() * 2600, 0.6, 0.20)
        s = int(t0 * SR)
        cr[s:s + len(c)] += c[: len(cr) - s]
    boom = np.sin(2 * np.pi * np.cumsum(70 * np.exp(-np.maximum(0, tt - dur + 1.5) * 3) + 30) / SR) * np.exp(-np.maximum(0, tt - (dur - 1.5)) * 3) * (tt > dur - 1.5)
    return reverb(sw + hum + cr + boom * 0.9, 1.8, 0.3) * env_ad(len(tt), 0.05, 1.5, 1.0)


def corazon(dur=7.0):
    tt = t_(dur)
    y = acorde([220.0, 277.2, 329.6, 440.0], dur) * np.minimum(1, tt / 2.0) * np.exp(-np.maximum(0, tt - 5) * 0.9)
    lat = np.zeros_like(tt)
    for t0 in np.arange(0.5, dur - 1, 0.95):
        for dt, a in ((0, 1.0), (0.22, 0.6)):
            ttt = t_(0.35)
            g = np.sin(2 * np.pi * np.cumsum(70 * np.exp(-ttt * 10) + 40) / SR) * np.exp(-ttt * 10) * a
            s = int((t0 + dt) * SR)
            lat[s:s + len(g)] += g[: len(lat) - s] * (0.35 + 0.65 * min(1, t0 / 3))
    c = np.zeros_like(tt)
    for i, f in enumerate([1046.5, 1318.5, 1568.0, 2093.0, 1760.0, 1318.5]):
        cc = campana(f, 2.0, 0.25)
        s = int((2.5 + i * 0.55) * SR)
        c[s:s + len(cc)] += cc[: len(c) - s]
    return reverb(y * 0.8 + lat * 0.6 + c, 1.5, 0.3)


def ambiente_buena(dur=26.0):
    tt = t_(dur)
    seq = [[261.6, 329.6, 392.0], [220.0, 261.6, 329.6], [174.6, 220.0, 261.6], [196.0, 246.9, 293.7]]
    y = np.zeros_like(tt)
    seg = dur / len(seq)
    for i, ch in enumerate(seq):
        a = acorde(ch, seg + 3.0)
        s = int(i * seg * SR)
        env = np.minimum(1, t_(seg + 3.0) / 1.8) * np.minimum(1, (seg + 3.0 - t_(seg + 3.0)) / 2.5)
        y[s:s + len(a)] += (a * env)[: len(y) - s]
    y += lp(noise(dur), 900) * 0.04 * (0.6 + 0.4 * np.sin(2 * np.pi * 0.09 * tt))       # viento suave
    r = np.random.default_rng(3)
    for i in range(7):
        c = campana([523.3, 659.3, 784.0, 880.0][i % 4], 2.5, 0.12)
        s = int(r.uniform(1, dur - 3) * SR)
        y[s:s + len(c)] += c[: len(y) - s]
    y = reverb(y, 2.0, 0.3)
    return y * env_ad(len(tt), 3.0, 3.0, 1.0)


def campanillas(dur=8.0):
    y = np.zeros(int(SR * dur))
    r = np.random.default_rng(5)
    for i in range(14):
        c = campana([784.0, 880.0, 1046.5, 1174.7, 1318.5][r.integers(0, 5)], 2.2, 0.4)
        s = int((0.2 + i * 0.5 + r.random() * 0.3) * SR)
        y[s:s + len(c)] += c[: len(y) - s]
    return reverb(y, 1.5, 0.3)


def flashback(dur=3.6):
    tt = t_(dur)
    sw = lp(noise(dur), 2500) * (tt / 0.9).clip(0, 1) * np.exp(-np.maximum(0, tt - 0.9) * 1.6) * 0.8     # whoosh de entrada
    tone = acorde([293.7, 349.2, 440.0, 587.3], dur, vib=0.012) * (tt / 0.6).clip(0, 1) * np.exp(-np.maximum(0, tt - 2.0) * 1.2)
    wow = 1 + 0.015 * np.sin(2 * np.pi * 3.2 * tt)                                                      # temblor de cinta
    tone = np.interp(np.cumsum(wow) / SR * SR, np.arange(len(tt)), tone)
    thump = np.sin(2 * np.pi * np.cumsum(90 * np.exp(-tt * 14) + 40) / SR) * np.exp(-tt * 9) * 0.9
    tic = np.zeros_like(tt)
    for t0 in np.arange(0.9, dur - 0.3, 0.26):               # tictac de proyector
        s = int(t0 * SR)
        c = hp(noise(0.02), 1500) * np.exp(-np.arange(int(SR * 0.02)) / (SR * 0.004))
        tic[s:s + len(c)] += c[: len(tic) - s] * 0.18
    return reverb(sw + tone * 0.9 + thump + tic, 1.8, 0.45) * env_ad(len(tt), 0.01, 0.9, 1.0)


def lab_zumbido(dur=20.0, malo=True):
    tt = t_(dur)
    y = np.sin(2 * np.pi * 60 * tt) * 0.5 + np.sin(2 * np.pi * 120 * tt) * 0.25 + np.sin(2 * np.pi * 180 * tt) * 0.12
    y += lp(noise(dur), 400) * 0.25
    r = np.random.default_rng(9 if malo else 4)
    for i in range(int(dur / 1.6)):
        s = int(r.uniform(0, dur - 1) * SR)
        L = int(0.12 * SR)
        f = r.choice([880, 1320, 660] if malo else [1046, 1568, 1318])
        b = np.sin(2 * np.pi * f * np.arange(L) / SR) * np.hanning(L) * (0.22 if malo else 0.08)
        y[s:s + L] += b[: len(y) - s]
    if malo:                                               # chisporroteo electrico
        for _ in range(26):
            s = int(r.uniform(0, dur - 0.3) * SR)
            c = hp(noise(0.08), 2500) * np.exp(-np.arange(int(SR * 0.08)) / (SR * 0.015)) * r.uniform(0.2, 0.6)
            y[s:s + len(c)] += c[: len(y) - s]
    return y * env_ad(len(tt), 1.0, 1.0, 1.0) * (0.8 if malo else 0.45)


def cielo_rompe(dur=5.0):
    tt = t_(dur)
    y = lp(noise(dur), 200) * np.minimum(1, tt / 1.0) * 1.4
    y += bp(noise(dur), 300, 5000) * (tt / dur) ** 2 * 0.6                       # desgarro
    r = np.random.default_rng(13)
    for _ in range(60):
        s = int((r.random() ** 1.5) * (dur - 0.2) * SR)
        L = int(r.uniform(0.01, 0.06) * SR)
        c = hp(r.standard_normal(L), r.uniform(900, 5000)) * np.exp(-np.arange(L) / (L / 3.5)) * r.uniform(0.3, 1)
        y[s:s + L] += c[: len(y) - s]
    y += np.sin(2 * np.pi * np.cumsum(28 + 40 * (tt / dur)) / SR) * np.minimum(1, tt / 0.8)
    return sat(y, 1.6) * env_ad(len(tt), 0.02, 1.2)


def trueno_cielo(dur=4.5):
    tt = t_(dur)
    y = lp(noise(dur), 160) * np.exp(-tt * 0.9)
    y += lp(noise(dur), 600) * np.exp(-tt * 2.5) * 0.6
    r = np.random.default_rng(17)
    for i in range(5):
        s = int((0.25 + i * 0.55 + r.random() * 0.3) * SR)
        L = int(r.uniform(0.5, 1.2) * SR)
        c = lp(r.standard_normal(L), 250) * np.exp(-np.arange(L) / (L / 3.5)) * r.uniform(0.5, 1)
        y[s:s + L] += c[: len(y) - s]
    return sat(y, 2.4) * env_ad(len(tt), 0.005, 1.2)


def guerra_rayo(dur=2.2):
    tt = t_(dur)
    y = hp(noise(dur), 1200) * np.exp(-tt * 18) * 1.2
    r = np.random.default_rng(19)
    for _ in range(14):
        s = int(r.random() * 0.4 * SR)
        L = int(r.uniform(0.004, 0.02) * SR)
        y[s:s + L] += hp(r.standard_normal(L), 3000) * r.uniform(0.4, 1)
    y += lp(noise(dur), 200) * np.exp(-np.maximum(0, tt - 0.12) * 2.2) * (tt > 0.12) * 1.3
    return sat(y, 2.0)


def guerra_ambiente(dur=24.0):
    tt = t_(dur)
    azul = acorde([261.6, 392.0, 523.3], dur) * (0.5 + 0.5 * np.sin(2 * np.pi * 0.13 * tt))
    verde = acorde([36.7, 55.0, 58.3, 77.8], dur) * (0.5 + 0.5 * np.sin(2 * np.pi * 0.13 * tt + np.pi))
    y = azul * 0.5 + verde * 1.2 + lp(noise(dur), 300) * 0.10
    return reverb(sat(y, 1.5), 1.5, 0.25) * env_ad(len(tt), 2.5, 2.5, 1.0)


def voto_malo(dur=2.8):
    tt = t_(dur)
    y = acorde([55.0, 58.3, 82.4], dur, vib=0.01) * np.minimum(1, tt / 0.15) * np.exp(-tt * 0.9)
    y += hp(noise(dur), 3000) * np.exp(-tt * 8) * 0.3
    s = np.sin(2 * np.pi * np.cumsum(220 * np.exp(-tt * 1.2) + 40) / SR) * np.exp(-tt * 1.3) * 0.5
    return sat(y + s, 2.0)


def voto_bueno(dur=3.0):
    y = np.zeros(int(SR * dur))
    for i, f in enumerate([659.3, 784.0, 1046.5, 1318.5]):
        c = campana(f, 2.2, 0.5)
        s = int(i * 0.14 * SR)
        y[s:s + len(c)] += c[: len(y) - s]
    y += acorde([261.6, 329.6, 392.0], dur) * np.exp(-t_(dur) * 1.0) * 0.5
    return reverb(y, 1.4, 0.3)


def clic(dur=0.2):
    tt = t_(dur)
    return (np.sin(2 * np.pi * 1200 * tt) * np.exp(-tt * 40) + hp(noise(dur), 2000) * np.exp(-tt * 60) * 0.3)


# ------------------------------------------------------------------ voces
def procesar_malo(mp3, nombre):
    filtro = ("[0:a]aformat=channel_layouts=mono,asplit=2[a][b];"
              "[b]asetrate=35280,aresample=44100,atempo=1.25,lowpass=f=2600,aecho=0.8:0.6:45|110:0.40|0.25[g];"
              "[a]aecho=0.8:0.5:35:0.18,highpass=f=90[c];"
              "[c][g]amix=inputs=2:weights=1 0.75:normalize=0,acompressor=threshold=0.15:ratio=4:makeup=2,alimiter=limit=0.95")
    return _voz(mp3, nombre, filtro)


def procesar_buena(mp3, nombre):
    filtro = ("[0:a]aformat=channel_layouts=mono,highpass=f=80,lowpass=f=12000,"
              "equalizer=f=3500:t=q:w=1.2:g=2,aecho=0.85:0.5:70|140:0.14|0.08,"
              "acompressor=threshold=0.12:ratio=3:makeup=1.8,alimiter=limit=0.95")
    return _voz(mp3, nombre, filtro)


def _voz(mp3, nombre, filtro):
    out = os.path.join(SND, "dialogo", nombre + ".ogg")
    os.makedirs(os.path.dirname(out), exist_ok=True)
    subprocess.run(["ffmpeg", "-v", "error", "-y", "-i", mp3, "-af" if "[" not in filtro else "-filter_complex", filtro,
                    "-ac", "1", "-ar", str(SR), "-c:a", "libvorbis", "-q:a", "5", out], check=True)
    raw = subprocess.run(["ffmpeg", "-v", "error", "-i", mp3, "-ac", "1", "-ar", "16000", "-f", "s16le", "-"],
                         capture_output=True, check=True).stdout
    x = np.frombuffer(raw, np.int16).astype(np.float32) / 32768
    paso = int(16000 * 0.04)
    n = len(x) // paso
    rms = np.sqrt((x[: n * paso].reshape(n, paso) ** 2).mean(axis=1))
    rms = rms / (np.percentile(rms, 96) + 1e-6)
    env = np.convolve(np.clip(rms, 0, 1) ** 0.7, [0.25, 0.5, 0.25], mode="same")
    print("  voz", nombre, "%.1fs" % (len(x) / 16000))
    return (np.clip(env, 0, 1) * 255).astype(np.uint8)


def emitir_envolventes(d):
    """Reescribe Envolventes.java con todas las envolventes."""
    ruta = os.path.join(G.RAIZ, "src", "main", "java", "net", "cientifico", "client", "modelo", "Envolventes.java")
    L = ["package net.cientifico.client.modelo;", "",
         "/** GENERADO por tools/generar_sonidos.py + generar_sonidos2.py. Envolvente de volumen de cada voz (1 muestra / 40 ms). */",
         "public final class Envolventes {", "    private Envolventes() {}", "", "    public static final float PASO = 0.04f;", ""]
    for nombre, env in d.items():
        hx = env.tobytes().hex()
        L.append("    private static final String %s =" % nombre.upper())
        for i in range(0, len(hx), 100):
            L.append('        "%s"%s' % (hx[i:i + 100], ";" if i + 100 >= len(hx) else " +"))
        L.append("")
    for nombre in d:
        L += ["    public static float[] %s() {" % nombre, "        return decodificar(%s);" % nombre.upper(), "    }", ""]
    L += ["    /** Envolvente de un dialogo por su nombre (null si no tiene). */",
          "    public static float[] por(String dialogo) {", "        switch (dialogo) {"]
    for nombre in d:
        L.append('            case "%s": return %s();' % (nombre, nombre))
    L += ["            default: return null;", "        }", "    }", "",
          "    private static float[] decodificar(String hex) {",
          "        float[] r = new float[hex.length() / 2];",
          "        for (int i = 0; i < r.length; i++) r[i] = Integer.parseInt(hex.substring(i * 2, i * 2 + 2), 16) / 255f;",
          "        return r;", "    }", "}"]
    open(ruta, "w", encoding="utf-8").write("\n".join(L) + "\n")


def main():
    G.efectos()
    print("Efectos nuevos...")
    for nombre, x in (("cielo_azul", amanecer_azul()), ("cupula", cupula()), ("corazon", corazon()),
                      ("ambiente_buena", ambiente_buena()), ("campanillas", campanillas()), ("flashback", flashback()),
                      ("lab_malo", lab_zumbido(20, True)), ("lab_bueno", lab_zumbido(20, False)),
                      ("cielo_rompe", cielo_rompe()), ("trueno_cielo", trueno_cielo()), ("guerra_rayo", guerra_rayo()),
                      ("guerra_ambiente", guerra_ambiente()), ("voto_malo", voto_malo()), ("voto_bueno", voto_bueno()),
                      ("clic", clic())):
        guardar(nombre, x)
    print("Voces...")
    env = {
        "bienvenida": G.procesar_voz(os.path.join(FUENTES, "cientificomalo.mp3")),
        "rompercielo": procesar_malo(os.path.join(FUENTES, "cientificomalogrieta.mp3"), "rompercielo"),
        "desertora": procesar_buena(os.path.join(FUENTES, "Hola_muchachos__o_mejor_dicho_Ariah_archivos.mp3"), "desertora"),
    }
    emitir_envolventes(env)


if __name__ == "__main__":
    main()
