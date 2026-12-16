package net.cientifico.client;

import net.cientifico.Dialogo;
import net.cientifico.Dialogos;
import net.cientifico.MensajeCliente;
import net.cientifico.MensajeMision;
import net.minecraft.client.Minecraft;

/** Puente servidor -> cliente (solo se carga en el cliente). */
public final class ClienteAcciones {
    private ClienteAcciones() {}

    /** Momento (ns) en que debe abrirse la pantalla de votacion; 0 = no hay nada pendiente. */
    private static long aperturaNs;

    public static void recibir(MensajeCliente m) {
        Minecraft mc = Minecraft.getInstance();
        switch (m.accion) {
            case MensajeCliente.HOLOGRAMA:
            case MensajeCliente.ROMPERCIELO:
            case MensajeCliente.DESERTORA: {
                Dialogo d = Dialogos.get(m.texto);
                if (d != null) EventoCliente.iniciar(d, m.x, m.y, m.z, m.yaw);
                break;
            }
            case MensajeCliente.DETENER:
                EventoCliente.detener();
                break;
            case MensajeCliente.VOTACION_ABRIR:
                // el cielo se parte en azul/verde y, pasados unos segundos, aparecen los botones
                CieloEstado.ordenar("guerra", true);
                aperturaNs = System.nanoTime() + (m.a > 0.5f ? 0L : 9_000_000_000L);
                break;
            case MensajeCliente.VOTACION_CERRAR:
                aperturaNs = 0L;
                if (mc.screen instanceof VotacionPantalla) mc.setScreen(null);
                CieloEstado.ordenar("fin", false);
                break;
            case MensajeCliente.CIELO:
                CieloEstado.ordenar(m.texto, m.a > 0.5f);
                break;
            case MensajeCliente.LINEA_VOTO:
                LineaVoto.mostrar("malo".equals(m.texto));
                break;
            default:
                break;
        }
    }

    public static void mision(MensajeMision m) {
        MisionHud.actualizar(m);
    }

    /** Un tick de cliente. */
    public static void tick(Minecraft mc) {
        if (aperturaNs != 0L && System.nanoTime() >= aperturaNs && mc.player != null && mc.screen == null) {
            aperturaNs = 0L;
            mc.setScreen(new VotacionPantalla());
        }
    }
}
