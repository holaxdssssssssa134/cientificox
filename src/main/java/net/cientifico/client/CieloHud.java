package net.cientifico.client;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.gui.GuiGraphics;
import org.joml.Matrix4f;

/** Tinte de color sobre toda la pantalla segun el cielo (verde enfermo / azul sereno). */
public final class CieloHud {
    private CieloHud() {}

    public static void render(GuiGraphics g) {
        CieloEstado.actualizar();
        float v = CieloEstado.verde(), a = CieloEstado.azul();
        if (v < 0.01f && a < 0.01f) return;
        float div = CieloEstado.division();
        v *= 1f - 0.4f * div;
        a *= 1f - 0.4f * div;
        int w = g.guiWidth(), h = g.guiHeight();
        Matrix4f m = g.pose().last().pose();
        RenderSystem.disableDepthTest();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        Pincel.inicio(m);
        if (v > 0.01f) Pincel.rect(0, 0, w, h, 0f, 0.20f, 0.02f, 0.16f * v);
        if (a > 0.01f) Pincel.rect(0, 0, w, h, 0.55f, 0.80f, 1.0f, 0.07f * a);
        Pincel.fin();
        RenderSystem.enableDepthTest();
    }
}
