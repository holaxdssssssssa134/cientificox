package net.cientifico.client;

import net.cientifico.Chat;
import net.cientifico.MensajeMision;
import net.cientifico.Misiones;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

/** Contador de la mision activa, arriba al centro: rojo (villano) o azul (desertora). */
public final class MisionHud {
    private MisionHud() {}

    private static boolean activa;
    private static String id = "";
    private static int progreso, meta, segundos;
    private static long recibidoNs;

    public static void actualizar(MensajeMision m) {
        activa = m.activa;
        id = m.id;
        progreso = m.progreso;
        meta = m.meta;
        segundos = m.segundos;
        recibidoNs = System.nanoTime();
    }

    public static void render(GuiGraphics g) {
        if (!activa) return;
        Misiones.Def d = Misiones.buscar(id);
        if (d == null) return;
        Minecraft mc = Minecraft.getInstance();
        int resto = Math.max(0, segundos - (int) ((System.nanoTime() - recibidoNs) / 1_000_000_000L));
        boolean malo = d.bando() == Misiones.Bando.MALO;
        int rgb = malo ? Chat.ROJO : Chat.AZUL;
        String l1 = (malo ? "PRUEBA: " : "MISION: ") + d.titulo();
        String l2 = Misiones.progresoTexto(d, progreso) + "   \u23F1 " + Misiones.formato(resto);
        int w = g.guiWidth();
        int ancho = Math.max(mc.font.width(l1), mc.font.width(l2)) + 16;
        int x0 = (w - ancho) / 2;
        g.fill(x0, 4, x0 + ancho, 30, 0x99000000);
        g.fill(x0, 4, x0 + ancho, 5, 0xFF000000 | rgb);
        g.drawString(mc.font, l1, x0 + 8, 8, 0xFF000000 | rgb, true);
        g.drawString(mc.font, l2, x0 + 8, 19, 0xFFFFFFFF, true);
    }
}
