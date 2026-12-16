package net.cientifico.client;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import net.cientifico.ModSonidos;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;

/**
 * Estado del cielo "global" (comandos /evento cielo ...): cuanto verde y cuanto azul hay, con transiciones suaves.
 * En modo guerra el cielo se parte en dos: azul (calmado) de un lado, verde (con rayos) del otro, y la frontera se mueve.
 */
public final class CieloEstado {
    private CieloEstado() {}

    private static float objV, objA;
    private static boolean guerra;
    private static float v, a, div;
    private static float yawOrden;
    private static float t0Guerra;
    private static long ultNs = System.nanoTime();
    private static float proxRayo;
    private static final Random R = new Random();

    /** Un rayo del cielo en guerra: punto de partida (azimut, elevacion) y semilla de su forma. */
    public static final class Rayo3D {
        public final float inicio, az, el;
        public final long semilla;

        Rayo3D(float inicio, float az, float el, long semilla) {
            this.inicio = inicio;
            this.az = az;
            this.el = el;
            this.semilla = semilla;
        }
    }

    public static final List<Rayo3D> RAYOS = new ArrayList<>();

    public static float reloj() {
        return System.nanoTime() / 1_000_000_000f % 100000f;
    }

    public static void ordenar(String modo, boolean iniciar) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null) yawOrden = mc.player.getYRot();
        if (!iniciar || modo.equals("fin")) {
            objV = 0f;
            objA = 0f;
            guerra = false;
            return;
        }
        switch (modo) {
            case "azul":
                objA = 1f;
                objV = 0f;
                guerra = false;
                break;
            case "guerra":
                objA = 1f;
                objV = 1f;
                if (!guerra) t0Guerra = reloj();
                guerra = true;
                break;
            default:
                objV = 1f;
                objA = 0f;
                guerra = false;
        }
    }

    /** Resuelve el cielo de una votacion personal: gana el verde (malo) o el azul (bueno). */
    public static void resolver(boolean malo) {
        guerra = false;
        objV = malo ? 1f : 0f;
        objA = malo ? 0f : 1f;
    }

    private static float acercar(float x, float obj, float dt, float subida, float bajada) {
        float vel = obj > x ? subida : bajada;
        float d = obj - x;
        float paso = vel * dt;
        return Math.abs(d) <= paso ? obj : x + Math.signum(d) * paso;
    }

    /** Se puede llamar varias veces por frame: solo avanza el tiempo transcurrido. */
    public static void actualizar() {
        long n = System.nanoTime();
        float dt = Math.min(0.1f, (n - ultNs) / 1_000_000_000f);
        ultNs = n;
        v = acercar(v, objV, dt, 0.33f, 0.22f);
        a = acercar(a, objA, dt, 0.33f, 0.22f);
        div = acercar(div, guerra ? 1f : 0f, dt, 0.25f, 0.25f);
    }

    public static float verde() {
        EventoCliente.Activo e = EventoCliente.actual();
        return Math.max(v, e != null ? e.verde() : 0f);
    }

    public static float azul() {
        EventoCliente.Activo e = EventoCliente.actual();
        return Math.max(a, e != null ? e.azul() : 0f);
    }

    public static float division() {
        return div;
    }

    /** Orientacion (grados) del vortice y de la frontera. */
    public static float yaw() {
        EventoCliente.Activo e = EventoCliente.actual();
        return e != null ? e.yaw0 : yawOrden;
    }

    /** Posicion de la frontera verde/azul (>1 = no hay verde; 0 = mitad y mitad). */
    public static float frente() {
        if (div < 0.01f) return 1.2f;
        float s = Math.min(1f, (reloj() - t0Guerra) / 12f);
        s = s * s * (3f - 2f * s);
        float r = reloj();
        float osc = 0.28f * (float) Math.sin(0.22 * r) + 0.10f * (float) Math.sin(0.71 * r + 1.0);
        float f = 1.15f + (osc - 1.15f) * s;
        return 1.2f + (f - 1.2f) * Math.min(1f, div * 1.4f);
    }

    public static float flashGuerra() {
        float t = reloj();
        float f = 0f;
        for (Rayo3D r : RAYOS) {
            float dt = t - r.inicio;
            if (dt >= 0f && dt < 0.5f) f = Math.max(f, 0.35f * (float) Math.exp(-dt * 9.0));
        }
        return f;
    }

    /** Un tick de cliente: genera rayos del lado verde y limpia los viejos. */
    public static void tick(Minecraft mc) {
        actualizar();
        float t = reloj();
        RAYOS.removeIf(r -> t - r.inicio > 0.8f);
        if (!guerra || div < 0.7f || v < 0.6f || mc.player == null) return;
        if (t < proxRayo) return;
        proxRayo = t + 0.9f + R.nextFloat() * 2.2f;
        double yaw = Math.toRadians(yawOrden);
        // azimut (sen/cos como en CieloRender) del lado DERECHO del jugador al empezar: -yaw - 90 grados
        double azBase = -yaw - Math.PI / 2.0;
        float az = (float) (azBase + (R.nextFloat() - 0.5f) * 1.8f);
        float el = (float) Math.toRadians(40 + R.nextInt(35));
        RAYOS.add(new Rayo3D(t, az, el, R.nextLong()));
        mc.getSoundManager().play(SimpleSoundInstance.forUI(ModSonidos.GUERRA_RAYO.get(), 0.8f + R.nextFloat() * 0.4f, 0.7f));
    }
}
