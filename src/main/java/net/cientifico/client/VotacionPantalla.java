package net.cientifico.client;

import com.mojang.blaze3d.systems.RenderSystem;
import net.cientifico.CientificoMod;
import net.cientifico.MensajeVoto;
import net.cientifico.ModSonidos;
import net.cientifico.Red;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

/** Pantalla "Elige el futuro" con los dos botones: el cientifico malo (rojo/verde, jeringa) y la desertora (azul). */
public final class VotacionPantalla extends Screen {
    private static final ResourceLocation T_MALO = new ResourceLocation(CientificoMod.MOD_ID, "textures/gui/boton_malo.png");
    private static final ResourceLocation T_BUENO = new ResourceLocation(CientificoMod.MOD_ID, "textures/gui/boton_bueno.png");
    private static final float PROPORCION = 380f / 300f;

    private final long inicioNs = System.nanoTime();

    public VotacionPantalla() {
        super(Component.literal("Elige el futuro"));
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return true;
    }

    private int anchoBoton() {
        return (int) Math.min(170, Math.min(width * 0.30f, height * 0.50f / PROPORCION));
    }

    private int xBoton(int i) {
        int bw = anchoBoton();
        int sep = Math.max(24, bw / 3);
        int total = bw * 2 + sep;
        return (width - total) / 2 + i * (bw + sep);
    }

    private int yBoton() {
        return (int) (height * 0.30f);
    }

    private boolean dentro(double mx, double my, int i) {
        int bw = anchoBoton();
        int bh = (int) (bw * PROPORCION);
        int x = xBoton(i), y = yBoton();
        return mx >= x && mx <= x + bw && my >= y && my <= y + bh;
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        float t = (System.nanoTime() - inicioNs) / 1_000_000_000f;
        float entrada = Math.min(1f, t / 0.8f);
        g.fill(0, 0, width, height, ((int) (60 * entrada)) << 24);           // oscurece apenas: se sigue viendo el cielo

        // titulo
        g.pose().pushPose();
        g.pose().translate(width / 2f, height * 0.12f, 0f);
        float esc = 2.4f + 0.05f * (float) Math.sin(t * 2.0);
        g.pose().scale(esc, esc, 1f);
        g.drawCenteredString(font, Component.literal("Elige el futuro"), 0, 0, 0xFFFFFF | (Math.max(5, (int) (255 * entrada)) << 24));
        g.pose().popPose();

        int bw = anchoBoton();
        int bh = (int) (bw * PROPORCION);
        int alfa = Math.max(0, Math.min(255, (int) (255 * entrada)));
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        for (int i = 0; i < 2; i++) {
            boolean hover = dentro(mx, my, i);
            float k = (hover ? 1.07f : 1.0f) * (0.92f + 0.08f * entrada);
            float cx = xBoton(i) + bw / 2f, cy = yBoton() + bh / 2f;
            float br = hover ? 1f : 0.85f;
            int colorBorde = i == 0 ? 0xE62828 : 0xFFFFFF;
            int colorBase = i == 0 ? 0x3A0A10 : 0x2A6FD0;
            g.pose().pushPose();
            g.pose().translate(cx, cy, 0f);
            g.pose().scale(k, k, 1f);
            int x0 = -bw / 2, y0 = -bh / 2;
            // resplandor del color de cada bando (mas fuerte al pasar el mouse)
            int glow = (hover ? 90 : 45) * alfa / 255;
            g.fill(x0 - 7, y0 - 7, x0 + bw + 7, y0 + bh + 7, (glow << 24) | (i == 0 ? 0xFF3030 : 0x60B0FF));
            // tarjeta de respaldo: aunque la textura no cargue, el boton se ve
            g.fill(x0, y0, x0 + bw, y0 + bh, (alfa << 24) | colorBase);
            g.fill(x0, y0, x0 + bw, y0 + 3, (alfa << 24) | colorBorde);
            g.fill(x0, y0 + bh - 3, x0 + bw, y0 + bh, (alfa << 24) | colorBorde);
            g.fill(x0, y0, x0 + 3, y0 + bh, (alfa << 24) | colorBorde);
            g.fill(x0 + bw - 3, y0, x0 + bw, y0 + bh, (alfa << 24) | colorBorde);
            // la imagen del boton (caras 3D reales)
            RenderSystem.enableBlend();
            RenderSystem.setShaderColor(br, br, br, entrada);
            g.blit(i == 0 ? T_MALO : T_BUENO, x0, y0, bw, bh, 0f, 0f, 300, 380, 300, 380);
            RenderSystem.setShaderColor(1f, 1f, 1f, 1f);
            g.pose().popPose();
        }
        g.drawCenteredString(font, Component.literal("Científico"), xBoton(0) + bw / 2, yBoton() + bh + 8, 0xFF5555);
        g.drawCenteredString(font, Component.literal("Científica Desertora"), xBoton(1) + bw / 2, yBoton() + bh + 8, 0x55AAFF);
        super.render(g, mx, my, pt);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int boton) {
        for (int i = 0; i < 2; i++) {
            if (dentro(mx, my, i)) {
                elegir(i);
                return true;
            }
        }
        return super.mouseClicked(mx, my, boton);
    }

    private void elegir(int i) {
        Minecraft mc = Minecraft.getInstance();
        boolean malo = i == 0;
        mc.getSoundManager().play(SimpleSoundInstance.forUI(ModSonidos.CLIC.get(), 1.0f, 0.8f));
        mc.getSoundManager().play(SimpleSoundInstance.forUI((malo ? ModSonidos.VOTO_MALO : ModSonidos.VOTO_BUENO).get(), 1.0f, 1.0f));
        Red.CANAL.sendToServer(new MensajeVoto((byte) i));
        CieloEstado.resolver(malo);
        LineaVoto.mostrar(malo);
        mc.setScreen(null);
    }
}
