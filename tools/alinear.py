#!/usr/bin/env python3
"""Reparte oraciones sobre las pausas detectadas de un audio. Imprime lineas s(inicio, fin, "texto") para Dialogos.java."""
import sys, subprocess, numpy as np

def pausas(mp3, rel=0.06, minlen=0.28):
    raw = subprocess.run(["ffmpeg", "-v", "error", "-i", mp3, "-ac", "1", "-ar", "16000", "-f", "s16le", "-"], capture_output=True, check=True).stdout
    x = np.frombuffer(raw, np.int16).astype(np.float32) / 32768
    p = 320; n = len(x) // p
    r = np.sqrt((x[:n * p].reshape(n, p) ** 2).mean(1)); dt = 0.02
    sil = r < np.percentile(r, 95) * rel; out = []; i = 0
    while i < n:
        if sil[i]:
            j = i
            while j < n and sil[j]: j += 1
            if (j - i) * dt >= minlen: out.append((i * dt, j * dt))
            i = j
        else: i += 1
    return out, n * dt

def alinear(mp3, frases):
    ps, dur = pausas(mp3)
    ini = ps[0][1] if ps and ps[0][0] < 1.0 else 0.0           # voz empieza tras la pausa inicial
    fin = ps[-1][0] if ps and ps[-1][1] > dur - 0.5 else dur
    internas = [p for p in ps if p[0] > ini + 0.3 and p[1] < fin - 0.3]
    L = np.array([len(f) for f in frases], float); cum = np.cumsum(L)[:-1] / L.sum()
    tgt = ini + cum * (fin - ini)                                 # donde "deberia" empezar cada oracion
    nb, npz = len(tgt), len(internas)
    INF = 1e18; dp = np.full((nb + 1, npz + 1), INF); dp[0, :] = 0; arg = {}
    for i in range(1, nb + 1):
        for j in range(i, npz + 1):
            mid = (internas[j - 1][0] + internas[j - 1][1]) / 2
            c = (mid - tgt[i - 1]) ** 2
            best, bk = INF, -1
            for k in range(i - 1, j):
                if dp[i - 1, k] + c < best: best, bk = dp[i - 1, k] + c, k
            dp[i, j] = best; arg[(i, j)] = bk
    j = int(np.argmin(dp[nb, nb:])) + nb; cuts = []
    for i in range(nb, 0, -1):
        cuts.append(internas[j - 1]); j = arg[(i, j)]
    cuts = cuts[::-1]
    inicios = [ini] + [c[1] for c in cuts]; finales = [c[0] for c in cuts] + [fin]
    return [(round(a, 2), round(b, 2), f) for a, b, f in zip(inicios, finales, frases)]

if __name__ == "__main__":
    FR = ["Hola muchachos, o mejor dicho, Aurora y Moon.", "Claramente sé todo sobre ustedes.", "Pese a eso, los intento proteger.",
          "Los intenté ayudar hace tres años en el primer servidor de zombies, donde escaparon del bucle.",
          "Me enteré que ustedes lo hicieron al igual que yo, y él los acechó.", "Luego los eliminó.",
          "Cobraron conciencia en el segundo y pasó lo mismo.", "Los intento ayudar, y este es el fin.",
          "Si no escapamos ahora, moriremos.", "En el anterior habían copias de ustedes hasta de Roblox.",
          "Así que ahora, que me conocen, me presento.", "Escapé del científico en el mismo servidor que ustedes.",
          "Vi que no era la única que lo logró, entonces los encontré y traté de escapar con ustedes.",
          "Al final me escondí y ustedes murieron.", "Luego ustedes me recordaron en el segundo.", "Ahora por fin me conocen.",
          "A partir de ahora, si necesitan mi ayuda, solamente llámenme por el chat como Desertora.",
          "Nos vemos, Aurora y Moon.", "Suerte con los militares."]
    for a, b, t in alinear(sys.argv[1], FR):
        print('            s(%.2ff, %.2ff, "%s"),' % (a, b, t))
