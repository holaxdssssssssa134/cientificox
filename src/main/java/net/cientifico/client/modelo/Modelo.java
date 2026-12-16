package net.cientifico.client.modelo;

import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * Motor generico de modelos de cubos con jerarquia. Los datos (partes, pivotes, cubos, UV) vienen de una clase
 * *Datos generada por tools/pintar.py; la animacion se hace escribiendo en rot/pos/esc y llamando a calcular().
 * No depende de Minecraft (solo JOML).
 */
public final class Modelo {
    public final int n;
    public final float[][] rot, pos;
    public final float[] esc, escY;
    private final String[] nombres;
    private final int[] padre;
    private final float[][] pivote, cubos;
    private final int atlas;
    private final Matrix4f[] mundo, eye;
    private final Luz luz;
    private final Vector3f[] p = {new Vector3f(), new Vector3f(), new Vector3f(), new Vector3f()};
    private final Vector3f nrm = new Vector3f(), cen = new Vector3f();

    public Modelo(String[] nombres, int[] padre, float[][] pivote, float[][] cubos, int atlas, Luz luz) {
        this.n = nombres.length;
        this.nombres = nombres;
        this.padre = padre;
        this.pivote = pivote;
        this.cubos = cubos;
        this.atlas = atlas;
        this.luz = luz;
        rot = new float[n][3];
        pos = new float[n][3];
        esc = new float[n];
        escY = new float[n];
        mundo = new Matrix4f[n];
        eye = new Matrix4f[n];
        for (int i = 0; i < n; i++) {
            mundo[i] = new Matrix4f();
            eye[i] = new Matrix4f();
        }
        reiniciar();
    }

    public int idx(String nombre) {
        for (int i = 0; i < n; i++) if (nombres[i].equals(nombre)) return i;
        throw new IllegalStateException("Parte desconocida: " + nombre);
    }

    public boolean[] subarbol(String... nombresRaiz) {
        boolean[] r = new boolean[n];
        for (String s : nombresRaiz) r[idx(s)] = true;
        for (int i = 0; i < n; i++) if (padre[i] >= 0 && r[padre[i]]) r[i] = true;
        return r;
    }

    public void reiniciar() {
        for (int i = 0; i < n; i++) {
            rot[i][0] = rot[i][1] = rot[i][2] = 0f;
            pos[i][0] = pos[i][1] = pos[i][2] = 0f;
            esc[i] = 1f;
            escY[i] = 1f;
        }
    }

    /** Calcula las matrices (parte -> raiz) con la pose actual. */
    public void calcular() {
        for (int i = 0; i < n; i++) {
            Matrix4f m = mundo[i];
            if (padre[i] >= 0) m.set(mundo[padre[i]]); else m.identity();
            float[] pv = pivote[i];
            m.translate(pv[0] + pos[i][0], pv[1] + pos[i][1], pv[2] + pos[i][2]);
            m.rotateZ(pv[5] + rot[i][2]);
            m.rotateY(pv[4] + rot[i][1]);
            m.rotateX(pv[3] + rot[i][0]);
            if (esc[i] != 1f || escY[i] != 1f) m.scale(esc[i], esc[i] * escY[i], esc[i]);
        }
    }

    /** Posicion de un punto local de una parte, en espacio de camara. */
    public Vector3f puntoEye(Matrix4f vista, String parte, float lx, float ly, float lz, Vector3f dest) {
        new Matrix4f(vista).mul(mundo[idx(parte)]).transformPosition(lx, ly, lz, dest);
        return dest;
    }

    private static final float[][][] CARAS = {
        {{0, 1, 1}, {1, 1, 1}, {1, 0, 1}, {0, 0, 1}},   // front +z
        {{1, 1, 0}, {0, 1, 0}, {0, 0, 0}, {1, 0, 0}},   // back  -z
        {{0, 1, 0}, {0, 1, 1}, {0, 0, 1}, {0, 0, 0}},   // right -x
        {{1, 1, 1}, {1, 1, 0}, {1, 0, 0}, {1, 0, 1}},   // left  +x
        {{0, 1, 0}, {1, 1, 0}, {1, 1, 1}, {0, 1, 1}},   // top   +y
        {{0, 0, 1}, {1, 0, 1}, {1, 0, 0}, {0, 0, 0}},   // bottom -y
    };
    private static final float[][] NORMALES = {{0, 0, 1}, {0, 0, -1}, {-1, 0, 0}, {1, 0, 0}, {0, 1, 0}, {0, -1, 0}};
    private static final float[][] UV4 = {{0, 0}, {1, 0}, {1, 1}, {0, 1}};

    private static float clamp(float v, float a, float b) { return v < a ? a : (v > b ? b : v); }

    /**
     * Emite los quads visibles.
     *
     * @param brillo    true = solo la capa que brilla
     * @param intens    intensidad de la capa que brilla (0..1) / flash en la capa normal
     * @param filtro    partes a dibujar (null = todas)
     */
    public void emitir(Matrix4f vista, boolean brillo, float intens, boolean[] filtro, Sumidero out) {
        for (int i = 0; i < n; i++) eye[i].set(vista).mul(mundo[i]);
        final float inv = 1f / atlas;
        final float eps = 0.02f;
        for (float[] c : cubos) {
            int pi = (int) c[0];
            if (filtro != null && !filtro[pi]) continue;
            if (brillo && c[12] == 0f) continue;
            Matrix4f m = eye[pi];
            float[] lx = {c[1], c[1] + c[4]};
            float[] ly = {c[2], c[2] + c[5]};
            float[] lz = {c[3], c[3] + c[6]};
            float u = c[7], vv = c[8], tw = c[9], th = c[10], td = c[11];
            float[][] uvr = {
                {u + td, vv + td, tw, th}, {u + td + tw + td, vv + td, tw, th},
                {u, vv + td, td, th}, {u + td + tw, vv + td, td, th},
                {u + td, vv, tw, td}, {u + td + tw, vv, tw, td},
            };
            for (int f = 0; f < 6; f++) {
                float[][] cr = CARAS[f];
                cen.set(0, 0, 0);
                for (int k = 0; k < 4; k++) {
                    m.transformPosition(lx[(int) cr[k][0]], ly[(int) cr[k][1]], lz[(int) cr[k][2]], p[k]);
                    cen.add(p[k]);
                }
                cen.mul(0.25f);
                m.transformDirection(NORMALES[f][0], NORMALES[f][1], NORMALES[f][2], nrm);
                nrm.normalize();
                if (nrm.dot(cen) >= 0f) continue;
                float r, g, b;
                if (brillo) {
                    r = g = b = intens;
                } else {
                    float kk = Math.max(0f, nrm.x * luz.kd[0] + nrm.y * luz.kd[1] + nrm.z * luz.kd[2]);
                    float ff = Math.max(0f, nrm.x * luz.fd[0] + nrm.y * luz.fd[1] + nrm.z * luz.fd[2]);
                    float rr = Math.max(0f, nrm.x * luz.rd[0] + nrm.y * luz.rd[1] + nrm.z * luz.rd[2]);
                    r = luz.amb[0] + kk * luz.key[0] + ff * luz.fill[0] + rr * luz.rim[0];
                    g = luz.amb[1] + kk * luz.key[1] + ff * luz.fill[1] + rr * luz.rim[1];
                    b = luz.amb[2] + kk * luz.key[2] + ff * luz.fill[2] + rr * luz.rim[2];
                    float dim = 1f - luz.profundidad * clamp((-cen.z - 20f) / 120f, 0f, 1f);
                    r = clamp(r * dim + intens * 0.30f, 0f, 1f);
                    g = clamp(g * dim + intens * 0.45f, 0f, 1f);
                    b = clamp(b * dim + intens * 0.30f, 0f, 1f);
                }
                float[] ur = uvr[f];
                for (int k = 0; k < 4; k++) {
                    float tu = (ur[0] + (UV4[k][0] == 0f ? eps : ur[2] - eps)) * inv;
                    float tv = (ur[1] + (UV4[k][1] == 0f ? eps : ur[3] - eps)) * inv;
                    out.vertice(p[k].x, p[k].y, p[k].z, tu, tv, r, g, b, 1f);
                }
            }
        }
    }
}
