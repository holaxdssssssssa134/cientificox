#!/usr/bin/env python3
"""
Sintetiza los efectos de sonido del evento, procesa la voz y calcula la envolvente para sincronizar la boca.
Uso: python3 tools/generar_sonidos.py [ruta_voz.mp3]     (necesita numpy, scipy y ffmpeg)
"""
import os, subprocess, sys, wave
import numpy as np
from scipy import signal

SR = 44100
RAIZ = os.path.join(os.path.dirname(__file__), "..")
SND = os.path.join(RAIZ, "src", "main", "resources", "assets", "cientifico", "sounds")
JAVA = os.path.join(RAIZ, "src", "main", "java", "net", "cientifico", "client", "modelo", "Envolventes.java")
rng = np.random.default_rng(666)


def t_(s):
    return np.arange(int(SR * s)) / SR


def lp(x, f, o=4):
    return signal.lfilter(*signal.butter(o, f / (SR / 2), "low"), x)


def hp(x, f, o=4):
    return signal.lfilter(*signal.butter(o, f / (SR / 2), "high"), x)


def bp(x, f0, f1, o=3):
    return signal.lfilter(*signal.butter(o, [f0 / (SR / 2), f1 / (SR / 2)], "band"), x)


def noise(s):
    return rng.standard_normal(int(SR * s))


def env_ad(n, a, d, curva=2.0):
    e = np.ones(n)
    na, nd = int(a * SR), int(d * SR)
    if na: e[:na] = np.linspace(0, 1, na)
    if nd: e[-nd:] = np.linspace(1, 0, nd) ** curva
    return e


def norm(x, pico=0.92):
    m = np.max(np.abs(x)) or 1
    return x / m * pico


def guardar(nombre, x):
    x = np.clip(norm(x), -1, 1)
    wavp = "/tmp/_%s.wav" % nombre
    with wave.open(wavp, "wb") as w:
        w.setnchannels(1); w.setsampwidth(2); w.setframerate(SR)
        w.writeframes((x * 32767).astype(np.int16).tobytes())
    os.makedirs(SND, exist_ok=True)
    subprocess.run(["ffmpeg", "-v", "error", "-y", "-i", wavp, "-ac", "1", "-ar", str(SR), "-c:a", "libvorbis", "-q:a", "4",
                    os.path.join(SND, nombre + ".ogg")], check=True)
    print("  %-14s %.1fs" % (nombre, len(x) / SR))


def sat(x, g):
    return np.tanh(x * g) / np.tanh(g)


# ------------------------------------------------------------------ latido (doble golpe grave)
def latido():
    n = int(SR * 1.0)
    y = np.zeros(n)
    for t0, amp in ((0.0, 1.0), (0.26, 0.7)):
        tt = t_(0.5)
        f = 62 * np.exp(-tt * 9) + 34
        ph = 2 * np.pi * np.cumsum(f) / SR
        g = np.sin(ph) * np.exp(-tt * 9) * amp
        g += lp(noise(0.5), 160) * np.exp(-tt * 30) * 0.8 * amp
        i = int(t0 * SR)
        y[i:i + len(g)] += g[: n - i]
    return sat(y, 2.2)


# ------------------------------------------------------------------ rugido
def rugido(dur=3.2, base=88, fin=46, rabia=1.0):
    tt = t_(dur)
    prog = tt / dur
    f0 = base * (1 - prog) + fin * prog
    f0 = f0 * (1 + 0.06 * np.sin(2 * np.pi * 7 * tt) + 0.03 * np.sin(2 * np.pi * 23 * tt))
    ph = 2 * np.pi * np.cumsum(f0) / SR
    s = sum(np.sin(ph * k) / (k ** 0.8) for k in range(1, 28))            # diente de sierra aproximado
    aire = noise(dur)
    voz = bp(s, 300, 900) * 1.0 + bp(s, 900, 2200) * 0.7 + lp(s, 200) * 0.9
    voz += bp(aire, 600, 3000) * 0.5 * rabia
    amp = np.minimum(1, tt / 0.18) * np.exp(-np.maximum(0, tt - dur * 0.35) * 1.4)
    y = sat(voz * amp, 3.5)
    y += lp(noise(dur), 90) * 0.6 * amp
    return y


# ------------------------------------------------------------------ desgarro de la grieta
def grieta(dur=3.4):
    tt = t_(dur)
    y = np.zeros_like(tt)
    # chasquidos de hielo / vidrio
    for _ in range(46):
        t0 = rng.random() ** 1.6 * dur * 0.9
        i = int(t0 * SR)
        L = int(rng.uniform(0.004, 0.03) * SR)
        c = hp(rng.standard_normal(L), rng.uniform(1500, 6000)) * np.exp(-np.arange(L) / (L / 4)) * rng.uniform(0.3, 1)
        y[i:i + L] += c[: len(y) - i]
    y += lp(noise(dur), 220) * np.minimum(1, tt / 1.2) * 0.9                  # retumbo
    y += bp(noise(dur), 2000, 9000) * 0.18 * np.minimum(1, tt / 0.6) * np.exp(-np.maximum(0, tt - 2) * 1.2)
    sub = np.sin(2 * np.pi * np.cumsum(30 + 40 * (tt / dur)) / SR) * np.minimum(1, tt / 1.0) * 0.8
    return sat(y + sub, 1.8) * env_ad(len(tt), 0.01, 0.8)


# ------------------------------------------------------------------ zarpazo
def zarpazo(dur=1.6):
    tt = t_(dur)
    w = bp(noise(dur), 300, 4000) * np.exp(-((tt - 0.25) ** 2) / 0.012) * 1.0
    w += lp(noise(dur), 300) * np.exp(-((tt - 0.3) ** 2) / 0.004) * 1.5      # golpe
    f = 150 * np.exp(-tt * 3.5) + 40
    g = np.sin(2 * np.pi * np.cumsum(f) / SR) * np.exp(-tt * 3.5) * 1.2
    gr = rugido(dur, 120, 60, 0.6)[: len(tt)] * 0.5 * np.exp(-tt * 1.8)
    return sat(w + g + gr, 2.0)


# ------------------------------------------------------------------ drone / pad ominoso
def drone(dur=24.0):
    tt = t_(dur)
    y = np.zeros_like(tt)
    for f, a in ((36.7, 1.0), (55.0, 0.6), (58.3, 0.55), (73.4, 0.4), (110.0, 0.2), (116.5, 0.2), (155.6, 0.1)):
        vib = 1 + 0.004 * np.sin(2 * np.pi * (0.13 + f / 900) * tt + f)
        ph = 2 * np.pi * np.cumsum(f * vib) / SR
        y += a * np.sin(ph) * (0.7 + 0.3 * np.sin(2 * np.pi * (0.08 + f / 1500) * tt + f))
    y += lp(noise(dur), 400) * 0.25 * (0.6 + 0.4 * np.sin(2 * np.pi * 0.11 * tt))
    y = sat(y / 3, 2.0)
    return y * env_ad(len(tt), 2.5, 2.5, 1.0)


# ------------------------------------------------------------------ susurros
def susurros(dur=10.0):
    tt = t_(dur)
    y = np.zeros_like(tt)
    for _ in range(14):
        t0 = rng.uniform(0, dur - 1.2)
        L = int(rng.uniform(0.35, 1.1) * SR)
        i = int(t0 * SR)
        s = rng.standard_normal(L)
        fc = rng.uniform(1500, 3200)
        s = bp(s, fc * 0.6, fc * 1.5, 2)
        # modulacion silabica
        m = 0.5 + 0.5 * np.sin(2 * np.pi * rng.uniform(5, 9) * np.arange(L) / SR + rng.uniform(0, 6))
        s = s * m * np.hanning(L)
        # formantes para que suene a boca
        f1 = bp(s, 500, 900) + 0.8 * bp(s, 1800, 2600)
        y[i:i + L] += (s + f1)[: len(y) - i] * rng.uniform(0.5, 1.0)
    return y


# ------------------------------------------------------------------ cierre: implosion
def cierre(dur=3.4):
    tt = t_(dur)
    f = 900 * np.exp(-tt * 1.5) + 40
    s = np.sin(2 * np.pi * np.cumsum(f) / SR) * (tt / dur) ** 1.5
    n = bp(noise(dur), 200, 5000) * (tt / dur) ** 2
    boom = lp(noise(dur), 120) * np.exp(-np.maximum(0, tt - 2.2) * 6) * (tt > 2.2) * 2.5
    boom += np.sin(2 * np.pi * np.cumsum(70 * np.exp(-np.maximum(0, tt - 2.2) * 2) + 25) / SR) * np.exp(-np.maximum(0, tt - 2.2) * 3) * (tt > 2.2) * 1.8
    return sat(s * 0.7 + n * 0.6 + boom, 1.8)


# ------------------------------------------------------------------ voz procesada
def procesar_voz(mp3):
    filtro = ("[0:a]aformat=channel_layouts=mono,asplit=2[a][b];"
              "[b]asetrate=35280,aresample=44100,atempo=1.25,lowpass=f=2600,"
              "aecho=0.8:0.6:45|110:0.40|0.25[g];"
              "[a]aecho=0.8:0.5:35:0.18,highpass=f=90[c];"
              "[c][g]amix=inputs=2:weights=1 0.75:normalize=0,acompressor=threshold=0.15:ratio=4:makeup=2,alimiter=limit=0.95")
    out = os.path.join(SND, "dialogo", "bienvenida.ogg")
    os.makedirs(os.path.dirname(out), exist_ok=True)
    subprocess.run(["ffmpeg", "-v", "error", "-y", "-i", mp3, "-filter_complex", filtro, "-ac", "1", "-ar", str(SR),
                    "-c:a", "libvorbis", "-q:a", "5", out], check=True)
    print("  voz procesada ->", out)
    # envolvente de la voz original (para la mandibula)
    raw = subprocess.run(["ffmpeg", "-v", "error", "-i", mp3, "-ac", "1", "-ar", "16000", "-f", "s16le", "-"],
                         capture_output=True, check=True).stdout
    x = np.frombuffer(raw, np.int16).astype(np.float32) / 32768
    paso = int(16000 * 0.04)
    n = len(x) // paso
    rms = np.sqrt((x[: n * paso].reshape(n, paso) ** 2).mean(axis=1))
    rms = rms / (np.percentile(rms, 96) + 1e-6)
    env = np.clip(rms, 0, 1) ** 0.7
    env = np.convolve(env, [0.25, 0.5, 0.25], mode="same")
    return (np.clip(env, 0, 1) * 255).astype(np.uint8)


def emitir_env(env):
    hexs = env.tobytes().hex()
    L = ["package net.cientifico.client.modelo;", "",
         "/** GENERADO por tools/generar_sonidos.py. Envolvente de volumen de cada voz (1 muestra cada 40 ms). */",
         "public final class Envolventes {", "    private Envolventes() {}", "",
         "    public static final float PASO = 0.04f;", "",
         "    private static final String BIENVENIDA ="]
    for i in range(0, len(hexs), 100):
        L.append('        "%s"%s' % (hexs[i:i + 100], ";" if i + 100 >= len(hexs) else " +"))
    L += ["", "    public static float[] bienvenida() {", "        return decodificar(BIENVENIDA);", "    }", "",
          "    private static float[] decodificar(String hex) {",
          "        float[] r = new float[hex.length() / 2];",
          "        for (int i = 0; i < r.length; i++) r[i] = Integer.parseInt(hex.substring(i * 2, i * 2 + 2), 16) / 255f;",
          "        return r;", "    }", "}"]
    open(JAVA, "w", encoding="utf-8").write("\n".join(L) + "\n")


def efectos():
    print("Sintetizando efectos del evento original...")
    guardar("latido", latido())
    guardar("rugido", rugido(3.4, 90, 44))
    guardar("rugido2", rugido(2.2, 120, 70, 1.4))
    guardar("grieta", grieta())
    guardar("zarpazo", zarpazo())
    guardar("drone", drone())
    guardar("susurros", susurros())
    guardar("cierre", cierre())


def main():
    """Solo efectos + voz del holograma. Para TODO (incluidas las envolventes de la boca) usa generar_sonidos2.py."""
    efectos()
    mp3 = sys.argv[1] if len(sys.argv) > 1 else os.path.join(os.path.dirname(__file__), "fuentes", "cientificomalo.mp3")
    procesar_voz(mp3)


if __name__ == "__main__":
    main()
