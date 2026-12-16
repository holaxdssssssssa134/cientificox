package net.cientifico.client;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.function.Supplier;
import net.cientifico.Constantes;
import net.cientifico.Dialogo;
import net.cientifico.ModSonidos;
import net.cientifico.client.modelo.Envolventes;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;

/**
 * Estado de la escena en curso en el cliente (holograma, rompercielo o desertora): reloj, lineas de tiempo,
 * rayos, voz y guion de sonidos. Todo se calcula con semillas fijas por dialogo.
 */
public final class EventoCliente {
    private EventoCliente() {}

    /** Un rayo: inicia en 'inicio' segundos, x relativa (0..1) en pantalla. */
    public static final class Rayo {
        public final float inicio;
        public final long semilla;
        public final float x;

        Rayo(float inicio, long semilla, float x) {
            this.inicio = inicio;
            this.semilla = semilla;
            this.x = x;
        }
    }

    private static final class Cue {
        final float t;
        final Supplier<SoundEvent> sonido;
        final float volumen, tono;
        final boolean soloDentro;
        boolean hecho;

        Cue(float t, Supplier<SoundEvent> sonido, float volumen, float tono, boolean soloDentro) {
            this.t = t;
            this.sonido = sonido;
            this.volumen = volumen;
            this.tono = tono;
            this.soloDentro = soloDentro;
        }
    }

    public static final class Activo {
        public final Dialogo dialogo;
        public final Dialogo.Tipo tipo;
        public final float yaw0;
        /** Origen del evento en el mundo: posicion del jugador (rompercielo) o de quien lanzo el comando (desertora). */
        public final double ox, oy, oz;
        public final List<Rayo> rayos = new ArrayList<>();
        private final List<Cue> cues = new ArrayList<>();
        private final List<SoundInstance> sonando = new ArrayList<>();
        private final long inicioNs = System.nanoTime();
        private final float[] env;
        private boolean vozIniciada;
        private float vozSuave, vozPrevia;
        /** Golpe de enfasis del ultimo frame (0..1). */
        public float enfasis;

        Activo(Dialogo dialogo, float yaw0, double ox, double oy, double oz) {
            this.dialogo = dialogo;
            this.tipo = dialogo.tipo();
            this.yaw0 = yaw0;
            this.ox = ox;
            this.oy = oy;
            this.oz = oz;
            this.env = Envolventes.por(dialogo.nombre());
        }

        public float tiempo() {
            return (System.nanoTime() - inicioNs) / 1_000_000_000f;
        }

        static float ramp(float t, float a, float b) {
            float x = (t - a) / (b - a);
            return x < 0f ? 0f : (x > 1f ? 1f : x);
        }

        static float ease(float x) { return x * x * (3f - 2f * x); }

        // ---------------------------------------------------------------- lineas de tiempo (0..1)
        public float verde() {
            if (tipo == Dialogo.Tipo.DESERTORA) return 0f;
            float t = tiempo();
            return ease(ramp(t, 0f, 3.2f)) * (1f - ramp(t, dialogo.inicioCierre() + 2.2f, dialogo.total()));
        }

        public float azul() {
            if (tipo != Dialogo.Tipo.DESERTORA) return 0f;
            float t = tiempo();
            return ease(ramp(t, 0f, 5f)) * (1f - ease(ramp(t, dialogo.inicioCierre() + 3.0f, dialogo.total())));
        }

        /** Cuanto se ha levantado la cupula (de abajo hacia arriba). */
        public float cupulaBuild() { return ease(ramp(tiempo(), 6f, 15f)); }

        public float cupulaFade() { return 1f - ease(ramp(tiempo(), dialogo.inicioCierre() + 1.0f, dialogo.inicioCierre() + 3.5f)); }

        /** Apertura de la grieta / corazon. */
        public float lente() {
            float t = tiempo();
            float C = dialogo.inicioCierre();
            if (tipo == Dialogo.Tipo.DESERTORA) return ease(ramp(t, 15.5f, 22f)) * (1f - ease(ramp(t, C, C + 2.5f)));
            return ease(ramp(t, 3.0f, 9.0f)) * (1f - ease(ramp(t, C, C + 2.0f)));
        }

        public float aparicion() {
            float t = tiempo();
            float C = dialogo.inicioCierre();
            if (tipo == Dialogo.Tipo.DESERTORA) return ease(ramp(t, 16.5f, 22.5f)) * (1f - ease(ramp(t, C, C + 2.5f)));
            return ease(ramp(t, 3.5f, 10f)) * (1f - ease(ramp(t, C, C + 1.8f)));
        }

        /** Brazos abiertos (para el villano = tirar de la grieta; para ella = abrir el corazon). */
        public float abrirPose() {
            float t = tiempo();
            float V = dialogo.inicioVoz();
            if (tipo == Dialogo.Tipo.DESERTORA) return ease(ramp(t, 15.0f, 21.5f)) * (1f - ease(ramp(t, V - 3f, V - 0.5f)));
            return lente();
        }

        public float gesto() {
            float t = tiempo();
            float V = dialogo.inicioVoz();
            return ease(ramp(t, V - 1.5f, V + 0.5f)) * (1f - ease(ramp(t, dialogo.finVoz(), dialogo.finVoz() + 1.5f)));
        }

        /** Saludo con la mano derecha (inicio y despedida). */
        public float saludo() {
            float t = tiempo() - dialogo.inicioVoz();
            return Math.max(bump(t, 0.8f, 3.2f), bump(t, dialogo.duracionVoz() - 3.2f, dialogo.duracionVoz() - 1.0f));
        }

        private static float bump(float t, float a, float b) {
            if (t < a || t > b) return 0f;
            return ease(ramp(t, a, a + 0.5f)) * (1f - ease(ramp(t, b - 0.6f, b)));
        }

        // ---------------------------------------------------------------- jugador dentro de la cupula
        public boolean dentro() {
            if (tipo != Dialogo.Tipo.DESERTORA) return true;
            Minecraft mc = Minecraft.getInstance();
            if (mc.player == null) return false;
            double dx = mc.player.getX() - ox, dz = mc.player.getZ() - oz, dy = mc.player.getY() - oy;
            double r = Constantes.RADIO_CUPULA;
            return dx * dx + dz * dz <= r * r && dy > -4 && dy < r + 2;
        }

        // ---------------------------------------------------------------- voz
        public float vozCruda() {
            if (env == null) return 0f;
            float ts = tiempo() - dialogo.inicioVoz();
            if (ts < 0f) return 0f;
            int i = (int) (ts / Envolventes.PASO);
            return i >= 0 && i < env.length ? env[i] : 0f;
        }

        public float actualizarVoz() {
            float cruda = vozCruda();
            float enf = Math.max(0f, cruda - vozPrevia) * 3.5f;
            vozPrevia = cruda;
            vozSuave += (cruda - vozSuave) * 0.45f;
            enfasis = Math.min(1f, enf);
            return enfasis;
        }

        public float voz() { return vozSuave; }

        // ---------------------------------------------------------------- zarpazos (solo holograma)
        private static float curvaZarpazo(float x) {
            if (x < 0f) return 0f;
            if (x < 0.30f) return ease(x / 0.30f);
            if (x < 1.1f) return 1f;
            if (x < 2.1f) return 1f - ease((x - 1.1f) / 1.0f);
            return 0f;
        }

        public float zarpazo(int lado) {
            float t = tiempo();
            float v = 0f;
            for (float[] z : dialogo.zarpazos()) {
                int l = (int) z[1];
                if (l != 2 && l != lado) continue;
                v = Math.max(v, curvaZarpazo(t - (dialogo.inicioVoz() + z[0])));
            }
            return v;
        }

        public float flash() {
            float t = tiempo();
            float f = 0f;
            for (Rayo r : rayos) {
                float dt = t - r.inicio;
                if (dt < 0f || dt > 0.9f) continue;
                f = Math.max(f, (float) Math.exp(-dt * 7.0));
            }
            return f;
        }

        public float sacudida() {
            if (tipo == Dialogo.Tipo.DESERTORA) return 0f;
            float t = tiempo();
            float s = 0.05f + 0.10f * vozSuave * (t > dialogo.inicioVoz() ? 1f : 0f);
            for (Rayo r : rayos) {
                float dt = t - r.inicio;
                if (dt >= 0f && dt < 1.2f) s += 0.55f * (float) Math.exp(-dt * 4.5);
            }
            for (float[] z : dialogo.zarpazos()) {
                float x = t - (dialogo.inicioVoz() + z[0]) - 0.28f;
                if (x >= 0f && x < 1.5f) s += 0.9f * (float) Math.exp(-x * 3.5);
            }
            float x = t - (tipo == Dialogo.Tipo.ROMPECIELO ? 2.2f : 4.4f);       // el rugido / el desgarro de entrada
            if (x >= 0f && x < 3.0f) s += 0.6f * (float) Math.exp(-x * 1.3);
            return Math.min(1.4f, s);
        }

        // ---------------------------------------------------------------- recuerdo
        /** 0..1: opacidad del flashback; progreso en {@link #flashbackProgreso()}. */
        public float flashbackAlpha() {
            if (dialogo.flashback() < 0f || !dentro()) return 0f;
            float x = tiempo() - (dialogo.inicioVoz() + dialogo.flashback());
            if (x < 0f || x > 3.0f) return 0f;
            return ease(ramp(x, 0f, 0.45f)) * (1f - ease(ramp(x, 2.4f, 3.0f)));
        }

        public float flashbackProgreso() {
            float x = tiempo() - (dialogo.inicioVoz() + dialogo.flashback());
            return ramp(x, 0f, 3.0f);
        }
    }

    private static Activo actual;

    public static Activo actual() {
        return actual;
    }

    public static void iniciar(Dialogo d, double ox, double oy, double oz, float yaw) {
        detener();
        Minecraft mc = Minecraft.getInstance();
        float y = d.tipo() == Dialogo.Tipo.DESERTORA ? yaw : (mc.player != null ? mc.player.getYRot() : 0f);
        if (d.tipo() != Dialogo.Tipo.DESERTORA && mc.player != null) {
            ox = mc.player.getX();
            oy = mc.player.getY();
            oz = mc.player.getZ();
        }
        actual = new Activo(d, y, ox, oy, oz);
        programar(actual);
    }

    public static void detener() {
        if (actual == null) return;
        Minecraft mc = Minecraft.getInstance();
        for (SoundInstance s : actual.sonando) mc.getSoundManager().stop(s);
        actual = null;
        CriaturaRender.liberar();
    }

    private static void tocar(Activo e, Minecraft mc, Supplier<SoundEvent> s, float volumen, float tono) {
        SoundInstance si = SimpleSoundInstance.forUI(s.get(), tono, volumen);
        e.sonando.add(si);
        mc.getSoundManager().play(si);
    }

    public static void tick(Minecraft mc) {
        Activo e = actual;
        if (e == null) return;
        if (mc.level == null || mc.player == null) {
            detener();
            return;
        }
        float t = e.tiempo();
        boolean dentro = e.dentro();

        if (!e.vozIniciada && t >= e.dialogo.inicioVoz()) {
            e.vozIniciada = true;
            if (dentro) tocar(e, mc, e.dialogo.voz(), 1.0f, 1.0f);
        }
        for (Cue c : e.cues) {
            if (!c.hecho && t >= c.t) {
                c.hecho = true;
                if (!c.soloDentro || dentro) tocar(e, mc, c.sonido, c.volumen, c.tono);
            }
        }
        if (t >= e.dialogo.total()) {
            actual = null;
            CriaturaRender.liberar();
        }
    }

    // ------------------------------------------------------------------ guion de sonidos y rayos
    /** Volumen general de la musica/efectos de fondo (la voz siempre va al 100 %). */
    private static final float FONDO = 0.50f;
    /** Cuanto se baja ademas el fondo mientras habla el personaje. */
    private static final float BAJAR_EN_DIALOGO = 0.55f;

    private static float volFondo(Activo e, float t, float vol) {
        float v = vol * FONDO;
        if (t > e.dialogo.inicioVoz() - 0.8f && t < e.dialogo.finVoz() + 0.5f) v *= BAJAR_EN_DIALOGO;
        return v;
    }

    private static void cue(Activo e, float t, Supplier<SoundEvent> s, float vol, float tono) {
        e.cues.add(new Cue(t, s, volFondo(e, t, vol), tono, false));
    }

    private static void cueDentro(Activo e, float t, Supplier<SoundEvent> s, float vol, float tono) {
        e.cues.add(new Cue(t, s, volFondo(e, t, vol), tono, true));
    }

    private static void programar(Activo e) {
        if (e.tipo == Dialogo.Tipo.DESERTORA) programarBuena(e);
        else programarMalo(e);
    }

    private static void programarMalo(Activo e) {
        Dialogo d = e.dialogo;
        boolean rompe = e.tipo == Dialogo.Tipo.ROMPECIELO;
        Random r = new Random(0xC1E7L + d.nombre().hashCode());
        float V = d.inicioVoz(), End = d.finVoz(), C = d.inicioCierre();

        for (float x = 0f; x < C + 2f; x += 22f) cue(e, x, ModSonidos.DRONE, 0.55f, 1.0f);
        float t = 0.3f, iv = 1.4f;
        while (t < V) {
            cue(e, t, ModSonidos.LATIDO, 1.0f, 0.9f);
            t += iv;
            iv = Math.max(0.8f, iv - 0.07f);
        }
        for (float x = V; x < C; x += 1.25f) cue(e, x, ModSonidos.LATIDO, 0.55f, 0.8f);

        if (rompe) {
            cue(e, 2.0f, ModSonidos.CIELO_ROMPE, 1.0f, 1.0f);           // el cielo se desgarra
            cue(e, 3.2f, ModSonidos.TRUENO_CIELO, 1.0f, 0.8f);
            cue(e, V - 1.2f, ModSonidos.RUGIDO, 0.95f, 0.85f);
            for (float x = 4f; x < C + 1; x += 20f) cue(e, x, ModSonidos.LAB_MALO, 0.55f, 1.0f);
        } else {
            cue(e, 1.8f, ModSonidos.GRIETA, 1.0f, 1.0f);
            cue(e, 2.0f, () -> SoundEvents.GLASS_BREAK, 0.8f, 0.45f);
            cue(e, 4.4f, ModSonidos.RUGIDO, 0.95f, 1.0f);
            cue(e, V - 0.5f, ModSonidos.RUGIDO2, 0.85f, 0.8f);
        }
        for (float x = 1.0f; x < End; x += 12f) cue(e, x, ModSonidos.SUSURROS, x < V ? 0.5f : 0.30f, 1.0f);
        for (float[] z : d.zarpazos()) {
            float t0 = V + z[0];
            cue(e, t0 + 0.05f, ModSonidos.ZARPAZO, 1.0f, 0.9f + r.nextFloat() * 0.2f);
            cue(e, t0 + 0.30f, ModSonidos.RUGIDO2, 0.7f, 0.7f + r.nextFloat() * 0.3f);
        }
        for (float z = V + 3f; z < End - 2f; z += 5f + r.nextFloat() * 6f) {
            Supplier<SoundEvent> s = r.nextBoolean() ? () -> SoundEvents.ZOMBIE_VILLAGER_AMBIENT : () -> SoundEvents.ZOMBIE_AMBIENT;
            cue(e, z, s, 0.4f, 0.5f + r.nextFloat() * 0.3f);
        }
        cue(e, C - 1.0f, ModSonidos.CIERRE, 1.0f, 1.0f);
        cue(e, C, ModSonidos.RUGIDO, 0.8f, 0.7f);
        cue(e, C + 0.2f, ModSonidos.TRUENO_CIELO, 1.0f, 0.7f);

        float rt = 0.6f;
        while (rt < C + 1.5f) {
            e.rayos.add(new Rayo(rt, r.nextLong(), 0.08f + r.nextFloat() * 0.84f));
            Supplier<SoundEvent> tr = r.nextBoolean() ? ModSonidos.TRUENO_CIELO : () -> SoundEvents.LIGHTNING_BOLT_THUNDER;
            cue(e, rt, tr, 0.7f + r.nextFloat() * 0.3f, 0.6f + r.nextFloat() * 0.35f);
            cue(e, rt + 0.05f, () -> SoundEvents.LIGHTNING_BOLT_IMPACT, 0.4f, 0.8f + r.nextFloat() * 0.3f);
            rt += (rt > V) ? 2.2f + r.nextFloat() * 2.8f : 1.0f + r.nextFloat() * 1.6f;
        }
    }

    /** Ambiente de la desertora: calmado, sin truenos ni rayos. */
    private static void programarBuena(Activo e) {
        Dialogo d = e.dialogo;
        float V = d.inicioVoz(), End = d.finVoz(), C = d.inicioCierre();
        cue(e, 0.2f, ModSonidos.CIELO_AZUL, 0.9f, 1.0f);
        for (float x = 1.5f; x < C + 3f; x += 26f) cue(e, x, ModSonidos.AMBIENTE_BUENA, 0.55f, 1.0f);
        cue(e, 6.0f, ModSonidos.CUPULA, 1.0f, 1.0f);
        for (float x = 10f; x < End; x += 14f) cue(e, x, ModSonidos.CAMPANILLAS, 0.35f, 1.0f);
        cueDentro(e, 15.3f, ModSonidos.CORAZON, 1.0f, 1.0f);
        for (float x = 17f; x < C + 2; x += 20f) cueDentro(e, x, ModSonidos.LAB_BUENO, 0.45f, 1.0f);
        if (d.flashback() >= 0f) cueDentro(e, V + d.flashback() - 0.2f, ModSonidos.FLASHBACK, 1.0f, 1.0f);
        cueDentro(e, C, ModSonidos.CAMPANILLAS, 0.8f, 1.2f);
        cue(e, C + 2.0f, ModSonidos.CAMPANILLAS, 0.6f, 1.4f);
    }
}
