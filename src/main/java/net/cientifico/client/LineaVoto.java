package net.cientifico.client;

import net.cientifico.Chat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

/** La frase que dice el personaje elegido en la votacion, en grande y con fundido. */
public final class LineaVoto {
    private LineaVoto() {}

    private static String texto = "";
    private static int rgb;
    private static long inicioNs;
    private static final float DURACION = 8.5f;

    public static void mostrar(boolean malo) {
        texto = malo ? "Después de tanto al fin eliges el camino correcto."
                     : "Ayúdame a acabar con el bucle de los servidores y los infectados. Nos sacrificaremos, pero valdrá la pena por los demás.";
        rgb = malo ? Chat.ROJO : Chat.AZUL;
        inicioNs = System.nanoTime();
    }

    public static void render(GuiGraphics g) {
        if (texto.isEmpty()) return;
        float t = (System.nanoTime() - inicioNs) / 1_000_000_000f;
        if (t > DURACION) {
            texto = "";
            return;
        }
        float a = Math.min(1f, Math.min(t / 0.6f, (DURACION - t) / 1.2f));
        Minecraft mc = Minecraft.getInstance();
        var lineas = mc.font.split(net.minecraft.network.chat.Component.literal(texto), Math.min(g.guiWidth() - 60, 360));
        int h = lineas.size() * 11 + 12;
        int y = g.guiHeight() / 2 + 20;
        int fondo = ((int) (a * 140f)) << 24;
        g.fill(g.guiWidth() / 2 - 190, y - 6, g.guiWidth() / 2 + 190, y + h - 6, fondo);
        int col = (Math.max(5, (int) (a * 255f)) << 24) | (rgb & 0xFFFFFF);
        for (int i = 0; i < lineas.size(); i++) {
            int lw = mc.font.width(lineas.get(i));
            g.drawString(mc.font, lineas.get(i), (g.guiWidth() - lw) / 2, y + i * 11, col, true);
        }
    }
}
