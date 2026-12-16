package net.cientifico.client.modelo;

import org.joml.Matrix4f;

/** El laboratorio de fondo (estatico; solo parpadean las luces). */
public final class LabRig {
    private final Modelo mod = new Modelo(LabDatos.NOMBRES, LabDatos.PADRE, LabDatos.PIVOTE,
        LabDatos.CUBOS, LabDatos.ATLAS, Luz.LAB);

    private final boolean[] sinCables;

    public LabRig() {
        mod.calcular();
        sinCables = new boolean[mod.n];
        for (int i = 0; i < mod.n; i++) sinCables[i] = true;
        sinCables[mod.idx("cables")] = false;
    }

    /** @param intens brillo de la capa luminosa (0..1+): las luces titilan */
    public void emitir(Matrix4f vista, boolean brillo, float intens, boolean malo, Sumidero out) {
        mod.emitir(vista, brillo, intens, malo ? null : sinCables, out);
    }

    /** Parpadeo electrico de las luces: 1 = normal. */
    public static float titileo(float t, boolean malo) {
        if (!malo) return 0.95f + 0.05f * (float) Math.sin(t * 2.0);
        float f = 0.80f + 0.20f * (float) Math.sin(t * 3.1);
        double r = Math.sin(t * 17.0) * Math.sin(t * 5.3);
        if (r > 0.85) f *= 0.25f;        // fallo electrico
        return f;
    }
}
