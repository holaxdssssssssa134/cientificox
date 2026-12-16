package net.cientifico.client.modelo;

/** Iluminacion fija en espacio de camara (direcciones apuntan HACIA la luz). */
public final class Luz {
    public final float[] amb, key, fill, rim;      // colores rgb
    public final float[] kd, fd, rd;               // direcciones
    public final float profundidad;                // cuanto se oscurece lo lejano (0..1)

    public Luz(float[] amb, float[] kd, float[] key, float[] fd, float[] fill, float[] rd, float[] rim, float profundidad) {
        this.amb = amb;
        this.kd = norm(kd);
        this.key = key;
        this.fd = norm(fd);
        this.fill = fill;
        this.rd = norm(rd);
        this.rim = rim;
        this.profundidad = profundidad;
    }

    private static float[] norm(float[] v) {
        float l = (float) Math.sqrt(v[0] * v[0] + v[1] * v[1] + v[2] * v[2]);
        return new float[]{v[0] / l, v[1] / l, v[2] / l};
    }

    /** Luz de terror: desde abajo, verde. */
    public static final Luz MALO = new Luz(
        new float[]{0.34f, 0.40f, 0.36f}, new float[]{-0.30f, -0.62f, 0.72f}, new float[]{0.45f, 0.68f, 0.40f},
        new float[]{0.55f, 0.75f, 0.35f}, new float[]{0.22f, 0.24f, 0.30f},
        new float[]{0.0f, 0.35f, -1.0f}, new float[]{0.10f, 0.45f, 0.20f}, 0.55f);

    /** Luz amable: calida y frontal con relleno celeste. */
    public static final Luz BUENA = new Luz(
        new float[]{0.62f, 0.64f, 0.70f}, new float[]{-0.25f, 0.45f, 0.85f}, new float[]{0.34f, 0.32f, 0.28f},
        new float[]{0.60f, 0.30f, 0.40f}, new float[]{0.10f, 0.16f, 0.24f},
        new float[]{0.0f, 0.4f, -1.0f}, new float[]{0.16f, 0.26f, 0.34f}, 0.35f);

    /** Laboratorio: plano y tenue. */
    public static final Luz LAB = new Luz(
        new float[]{0.80f, 0.80f, 0.80f}, new float[]{0.0f, 0.5f, 1.0f}, new float[]{0.18f, 0.18f, 0.18f},
        new float[]{0.5f, 0.5f, 0.2f}, new float[]{0.0f, 0.0f, 0.0f},
        new float[]{0.0f, 0.3f, -1.0f}, new float[]{0.0f, 0.0f, 0.0f}, 0.0f);
}
