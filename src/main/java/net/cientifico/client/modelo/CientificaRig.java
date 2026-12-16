package net.cientifico.client.modelo;

import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * Animacion de la Cientifica Desertora: movimientos suaves, nada brusco. Parpadea, el pelo se mece,
 * mueve la boca con la voz y abre el corazon con las manos.
 *
 * Campos de Estado que usa: t, aparicion, voz, enfasis, abrir (brazos levantados abriendo el corazon),
 * gesto (manos al pecho, sincera) y zarpazoD reutilizado como "saludo" (mano derecha saludando).
 */
public final class CientificaRig {
    private static final float PI = (float) Math.PI;

    private final Modelo mod = new Modelo(CientificaDatos.NOMBRES, CientificaDatos.PADRE, CientificaDatos.PIVOTE,
        CientificaDatos.CUBOS, CientificaDatos.ATLAS, Luz.BUENA);
    private final float[][] rot = mod.rot, pos = mod.pos;
    private final float[] esc = mod.esc, escY = mod.escY;

    private final int raiz, torso, cuello, cabeza, falda, boca, pelo, ahoge;
    private final int[] hombro = new int[2], antebrazo = new int[2], mano = new int[2], pulgar = new int[2], pierna = new int[2],
        parpado = new int[2], mechon = new int[2];
    private final int[] coleta = new int[3];

    public CientificaRig() {
        raiz = mod.idx("raiz");
        torso = mod.idx("torso");
        cuello = mod.idx("cuello");
        cabeza = mod.idx("cabeza");
        falda = mod.idx("falda");
        boca = mod.idx("boca");
        pelo = mod.idx("pelo_atras");
        ahoge = mod.idx("ahoge");
        String[] l = {"i", "d"};
        for (int s = 0; s < 2; s++) {
            hombro[s] = mod.idx("brazo_" + l[s]);
            antebrazo[s] = mod.idx("antebrazo_" + l[s]);
            mano[s] = mod.idx("mano_" + l[s]);
            pulgar[s] = mod.idx("pulgar_" + l[s]);
            pierna[s] = mod.idx("pierna_" + l[s]);
            parpado[s] = mod.idx("parpado_" + l[s]);
            mechon[s] = mod.idx("mechon_" + l[s]);
        }
        for (int k = 0; k < 3; k++) coleta[k] = mod.idx("coleta" + k);
    }

    public boolean[] subarbol(String... n) { return mod.subarbol(n); }

    private static float sin(double x) { return (float) Math.sin(x); }
    private static float lerp(float a, float b, float f) { return a + (b - a) * f; }
    private static float cl(float v) { return v < 0f ? 0f : (v > 1f ? 1f : v); }
    private static float suave(float x) { x = cl(x); return x * x * (3f - 2f * x); }

    public void animar(Estado e) {
        mod.reiniciar();
        final float t = e.t;
        final float ap = suave(e.aparicion);
        final float v = e.voz;
        final float abrir = suave(e.abrir);
        final float gesto = suave(e.gesto) * (1f - abrir);
        final float saludo = suave(e.zarpazoD);
        final float resp = sin(t * 1.5f);

        // aparece flotando suavemente desde abajo
        pos[raiz][1] = -(1f - ap) * 9f + 0.35f * sin(t * 1.1f);
        rot[raiz][1] = sin(t * 0.35f) * 0.06f;

        // respira, se mece
        rot[torso][0] = 0.02f + 0.012f * resp;
        rot[torso][2] = sin(t * 0.5f) * 0.02f;
        rot[cuello][1] = sin(t * 0.42f) * 0.07f;
        rot[cabeza][0] = 0.03f + 0.04f * sin(t * 2.3f) * v - 0.05f * e.enfasis;
        rot[cabeza][1] = sin(t * 0.33f + 1f) * 0.06f;
        rot[cabeza][2] = sin(t * 0.27f) * 0.045f + 0.03f * abrir;

        // pelo
        rot[pelo][0] = 0.05f + 0.03f * sin(t * 1.0f);
        rot[pelo][2] = 0.02f * sin(t * 0.7f);
        rot[mechon[0]][2] = 0.04f + 0.03f * sin(t * 1.3f);
        rot[mechon[1]][2] = -0.04f - 0.03f * sin(t * 1.3f + 1f);
        rot[mechon[0]][0] = 0.03f * sin(t * 1.1f + 2f);
        rot[mechon[1]][0] = 0.03f * sin(t * 1.1f);
        for (int k = 0; k < 3; k++) {
            rot[coleta[k]][2] += 0.10f * sin(t * 1.6f + k * 0.9f);
            rot[coleta[k]][0] += 0.06f * sin(t * 1.2f + k * 0.7f);
        }
        rot[ahoge][2] += 0.12f * sin(t * 2.1f);

        // parpadeo (cada 3.6 s, con un segundo parpadeo rapido de vez en cuando)
        float ph = t % 3.6f;
        float cierre = ph < 0.16f ? sin(ph / 0.16f * PI) : 0f;
        float ph2 = (t + 1.3f) % 7.9f;
        if (ph2 < 0.14f) cierre = Math.max(cierre, sin(ph2 / 0.14f * PI));
        for (int s = 0; s < 2; s++) escY[parpado[s]] = Math.max(0.02f, cierre);

        // boca sincronizada con la voz
        escY[boca] = v < 0.07f ? 0.0001f : 0.18f + 1.0f * v;      // cerrada = invisible (queda solo la sonrisa pintada)

        // brazos
        for (int s = 0; s < 2; s++) {
            float lado = s == 0 ? -1f : 1f;
            // reposo: manos relajadas al frente
            float sz = lado * 0.10f, sx = 0.05f, ex = -0.22f;
            // manos al pecho al hablar
            sz = lerp(sz, lado * 0.32f, gesto);
            sx = lerp(sx, -0.75f + 0.10f * sin(t * 1.7f + s) * (0.3f + v), gesto);
            ex = lerp(ex, -1.35f - 0.12f * v, gesto);
            // brazos arriba, abriendo el corazon (palmas hacia afuera)
            sz = lerp(sz, lado * 2.05f + lado * 0.05f * sin(t * 0.9f + s), abrir);
            sx = lerp(sx, 0.10f, abrir);
            ex = lerp(ex, -0.25f + 0.05f * sin(t + s), abrir);
            rot[hombro[s]][0] = sx;
            rot[hombro[s]][2] = sz;
            rot[antebrazo[s]][0] = ex;
            rot[mano[s]][0] = lerp(-0.1f, 0.15f, abrir);
            rot[pulgar[s]][2] = 0.1f * sin(t * 2f + s);
            // pierna: leve cambio de peso
            rot[pierna[s]][0] = 0.02f * sin(t * 0.6f + s * PI);
        }
        // saludo con la mano derecha (lado 'd')
        if (saludo > 0.001f) {
            rot[hombro[1]][2] = lerp(rot[hombro[1]][2], 2.6f, saludo);
            rot[hombro[1]][0] = lerp(rot[hombro[1]][0], 0.1f, saludo);
            rot[antebrazo[1]][2] = 0.5f * sin(t * 6f) * saludo;
            rot[antebrazo[1]][0] = lerp(rot[antebrazo[1]][0], -0.5f, saludo);
        }
        rot[falda][2] = sin(t * 0.8f) * 0.015f;
        mod.calcular();
    }

    public void emitir(Matrix4f vista, Estado e, boolean brillo, boolean[] filtro, Sumidero out) {
        mod.emitir(vista, brillo, brillo ? 0.75f + 0.25f * sin(e.t * 2.0f) : e.flash, filtro, out);
    }

    public Vector3f punto(Matrix4f vista, String parte, float lx, float ly, float lz, Vector3f dest) {
        return mod.puntoEye(vista, parte, lx, ly, lz, dest);
    }
}
