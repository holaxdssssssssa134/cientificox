package net.cientifico.client.modelo;

import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * Esqueleto + animacion procedural del Cientifico Mutado.
 *
 * No depende de Minecraft: solo de JOML. Genera cuadrilateros en espacio de camara y se los pasa
 * a un {@link Sumidero} (en el juego es el BufferBuilder; en las pruebas, un rasterizador de software).
 *
 * Ejes del modelo: +x derecha de la pantalla, +y arriba, +z hacia el espectador.
 */
public final class CriaturaRig {
    private static final float PI = (float) Math.PI;

    private final Modelo mod = new Modelo(CriaturaDatos.NOMBRES, CriaturaDatos.PADRE, CriaturaDatos.PIVOTE,
        CriaturaDatos.CUBOS, CriaturaDatos.ATLAS, Luz.MALO);
    private final float[][] rot = mod.rot;
    private final float[][] pos = mod.pos;
    private final float[] esc = mod.esc;

    /** Indices de partes que se animan a mano. */
    private final int torso, cuello, cabeza, mandibula, ojoI, ojoD, jeringa, lentes;
    private final int[] hombro = new int[2], brazo = new int[2], ante = new int[2], mano = new int[2], pulgar = new int[2];
    private final int[][] dedo = new int[2][4], falange = new int[2][4];
    private final int[][] tent = new int[5][4];
    private final int[] pincho = new int[4];

    public CriaturaRig() {
        torso = idx("torso");
        cuello = idx("cuello");
        cabeza = idx("cabeza");
        mandibula = idx("mandibula");
        ojoI = idx("ojo_i");
        ojoD = idx("ojo_d");
        jeringa = idx("jeringa");
        lentes = idx("lentes");
        String[] lado = {"i", "d"};
        for (int s = 0; s < 2; s++) {
            hombro[s] = idx("hombro_" + lado[s]);
            brazo[s] = idx("brazo_" + lado[s]);
            ante[s] = idx("antebrazo_" + lado[s]);
            mano[s] = idx("mano_" + lado[s]);
            pulgar[s] = idx("pulgar_" + lado[s]);
            for (int k = 0; k < 4; k++) {
                dedo[s][k] = idx("dedo" + k + "_" + lado[s]);
                falange[s][k] = idx("falange" + k + "_" + lado[s]);
            }
        }
        for (int k = 0; k < 5; k++) {
            for (int s = 0; s < 4; s++) tent[k][s] = idx("tent" + k + "_" + s);
        }
        for (int k = 0; k < 4; k++) pincho[k] = idx("pincho" + k);
    }

    private int idx(String nombre) { return mod.idx(nombre); }

    /** Marca (true) la parte con ese nombre y todos sus descendientes. */
    public boolean[] subarbol(String... nombres) { return mod.subarbol(nombres); }

    // ===================================================================== ANIMACION
    private static float sin(double x) { return (float) Math.sin(x); }
    private static float cos(double x) { return (float) Math.cos(x); }
    private static float lerp(float a, float b, float f) { return a + (b - a) * f; }
    private static float clamp(float v, float a, float b) { return v < a ? a : (v > b ? b : v); }
    private static float suave(float x) { x = clamp(x, 0f, 1f); return x * x * (3f - 2f * x); }

    /** Calcula la pose del instante e.t y las matrices de cada parte (modelo -> raiz). */
    public void animar(Estado e) {
        mod.reiniciar();
        final float t = e.t;
        final float ap = suave(e.aparicion);
        final float v = e.voz;

        // ---- torso: jorobado, respira pesadamente y se sacude con la voz
        float resp = sin(t * 1.7f);
        rot[torso][0] = 0.30f + 0.025f * resp + 0.05f * v - 0.18f * (1f - ap);
        rot[torso][1] = sin(t * 0.45f) * 0.07f;
        rot[torso][2] = sin(t * 0.31f) * 0.035f;
        pos[torso][1] = 0.5f * resp;
        esc[torso] = 1f + 0.012f * resp;

        // ---- cuello / cabeza: inspecciona, se inclina, tiene tics
        float tic = e.tic;
        float busca = sin(t * 0.5f) * 0.14f + sin(t * 1.31f + 1f) * 0.04f;
        rot[cuello][0] = -0.20f - 0.03f * v;
        rot[cuello][1] = busca;
        rot[cuello][2] = sin(t * 0.37f + 0.6f) * 0.10f;
        float temblor = tic * (sin(t * 71f) * 0.20f + sin(t * 43f) * 0.12f);
        rot[cabeza][0] = -0.05f + 0.07f * v * sin(t * 9f) - 0.10f * e.enfasis + temblor * 0.6f;
        rot[cabeza][1] = busca * 0.8f + temblor;
        rot[cabeza][2] = sin(t * 0.23f) * 0.06f + temblor * 0.8f;
        pos[cabeza][2] = 1.5f * e.enfasis;
        esc[cabeza] = 1.28f + 0.02f * e.enfasis;

        // ---- mandibula: sigue la voz; siempre un poco abierta y temblorosa
        rot[mandibula][0] = 0.18f + v * 0.95f + 0.025f * sin(t * 13f) + 0.03f * tic;
        pos[mandibula][2] = 0f;

        // ---- ojos: laten con la voz
        float pulso = 1f + 0.10f * sin(t * 6f) + 0.20f * v + 0.25f * e.flash;
        esc[ojoI] = pulso;
        esc[ojoD] = pulso * (1f + 0.06f * sin(t * 7.3f + 2f));
        // un ojo hace un tic (se achica de golpe)
        if (sin(t * 3.1f) * sin(t * 1.7f) > 0.82f) esc[ojoD] *= 0.6f;

        // ---- jeringa: tiembla al ritmo de los latidos
        rot[jeringa][2] = 0.02f * sin(t * 11f) + 0.04f * v;
        pos[jeringa][1] = -0.4f * (0.5f + 0.5f * sin(t * 2.6f)) * (1f + v);
        pos[lentes][1] = 0f;

        // ---- pinchos de los hombros respiran
        for (int k = 0; k < 4; k++) rot[pincho[k]][2] += 0.04f * resp * (k < 2 ? 1 : -1);

        // ---- brazos
        for (int s = 0; s < 2; s++) {
            float lado = (s == 0) ? -1f : 1f;
            float z = clamp(s == 0 ? e.zarpazoI : e.zarpazoD, 0f, 1f);
            z = suave(z);
            float fase = s * 1.7f;

            // pose de reposo: brazos levantados, codos hacia fuera, garras clavadas en el borde de la grieta
            float ab = e.controlAbrir ? suave(e.abrir) : 1f;
            float hz = lado * (2.55f + 0.05f * sin(t * 0.8f + fase));
            float hx = 0.45f + 0.04f * sin(t * 1.1f + fase);
            float ex = -1.6f + 0.08f * sin(t * 0.9f + fase) - 0.12f * v;
            float ez = lado * 0.20f;
            // abriendo el cielo: parte con las manos juntas al frente y las separa tirando de los bordes
            hz = lerp(lado * 0.35f, hz, ab);
            hx = lerp(-1.55f, hx, ab);
            ex = lerp(-0.35f, ex, ab);
            // zarpazo: el brazo sale disparado hacia la camara
            hz = lerp(hz, lado * 0.55f, z);
            hx = lerp(hx, -1.75f, z);
            ex = lerp(ex, -0.10f, z);
            ez = lerp(ez, 0f, z);

            rot[hombro[s]][0] = hx;
            rot[hombro[s]][2] = hz;
            pos[hombro[s]][2] = 12f * z;
            pos[hombro[s]][1] = 3f * z;
            rot[ante[s]][0] = ex;
            rot[ante[s]][2] = ez;
            rot[mano[s]][0] = lerp(-0.35f, 0.15f, z) + 0.06f * sin(t * 1.3f + fase);
            esc[mano[s]] = 1f + 0.55f * z;

            for (int k = 0; k < 4; k++) {
                float curl = lerp(0.95f + 0.30f * sin(t * 1.9f + k * 0.9f + fase), 0.18f, z);
                curl += 0.12f * v * sin(t * 12f + k);
                rot[dedo[s][k]][0] = -curl;
                rot[dedo[s][k]][2] = lado * (k - 1.5f) * 0.07f * (1f + 2f * z);
                rot[falange[s][k]][0] = -curl * 1.15f;
            }
            rot[pulgar[s]][0] = -0.5f - 0.25f * sin(t * 1.6f + fase) + 0.4f * z;
        }

        // ---- tentaculos / cables: ondulan como serpientes
        for (int k = 0; k < 5; k++) {
            float base = (k - 2) * 0.55f;
            for (int sg = 0; sg < 4; sg++) {
                int i = tent[k][sg];
                float onda = sin(t * 1.5f + k * 1.3f + sg * 0.8f);
                float onda2 = sin(t * 1.1f + k * 0.7f - sg * 0.9f);
                rot[i][2] += (sg == 0 ? -base * 1.6f : 0.0f) + onda * (0.20f + 0.06f * sg) * (1f + v);
                rot[i][0] += onda2 * (0.16f + 0.05f * sg) + (sg == 0 ? -0.25f : 0.0f);
            }
        }

        // ---- aparicion: la criatura sube desde el fondo
        pos[torso][1] += -(1f - ap) * 14f;

        mod.calcular();
    }

    // ===================================================================== EMISION
    public void emitir(Matrix4f vista, Estado e, boolean brillo, boolean[] filtro, Sumidero out) {
        mod.emitir(vista, brillo, brillo ? 1f : e.flash, filtro, out);
    }

    /** Posicion (espacio de camara) de un punto local de una parte, util para halos de los ojos. */
    public Vector3f centroEye(Matrix4f vista, String parte, float lx, float ly, float lz, Vector3f dest) {
        return mod.puntoEye(vista, parte, lx, ly, lz, dest);
    }
}
