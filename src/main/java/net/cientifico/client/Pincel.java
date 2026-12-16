package net.cientifico.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix4f;

/**
 * Mini-ayudante para dibujar quads de colores / texturizados en el HUD.
 * Uso:  Pincel.inicio(m); ...vtx()...; Pincel.fin();
 */
final class Pincel {
    private static BufferBuilder bb;
    private static Matrix4f m;

    // ---- modo "plano en el mundo": las coordenadas (x, y) del HUD se proyectan sobre un plano 3D
    private static boolean plano;
    private static float ox, oy, oz, rx, ry, rz, ux, uy, uz, pesc, pcx, pcy;

    /** Activa el modo plano: (x,y) en "pixeles virtuales" -> origen + right*(x-cx)*esc + up*(cy-y)*esc (ya relativo a la camara). */
    static void planoOn(float ox_, float oy_, float oz_, float[] right, float[] up, float esc, float cx, float cy) {
        plano = true;
        ox = ox_; oy = oy_; oz = oz_;
        rx = right[0]; ry = right[1]; rz = right[2];
        ux = up[0]; uy = up[1]; uz = up[2];
        pesc = esc; pcx = cx; pcy = cy;
    }

    static void planoOff() {
        plano = false;
    }

    private Pincel() {}

    /** Quads de color (POSITION_COLOR). */
    static void inicio(Matrix4f matriz) {
        m = matriz;
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        bb = Tesselator.getInstance().getBuilder();
        bb.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
    }

    /** Quads texturizados con textura de recurso (POSITION_TEX_COLOR). */
    static void inicioTex(Matrix4f matriz, ResourceLocation textura) {
        m = matriz;
        RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
        RenderSystem.setShaderTexture(0, textura);
        bb = Tesselator.getInstance().getBuilder();
        bb.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
    }

    /** Quads texturizados con una textura de OpenGL (p. ej. el render offscreen). */
    static void inicioTexId(Matrix4f matriz, int texturaGl) {
        m = matriz;
        RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
        RenderSystem.setShaderTexture(0, texturaGl);
        bb = Tesselator.getInstance().getBuilder();
        bb.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
    }

    static void fin() {
        BufferUploader.drawWithShader(bb.end());
        bb = null;
    }

    static void vtx(float x, float y, float r, float g, float b, float a) {
        if (plano) {
            float px = (x - pcx) * pesc, py = (pcy - y) * pesc;
            bb.vertex(m, ox + rx * px + ux * py, oy + ry * px + uy * py, oz + rz * px + uz * py).color(r, g, b, a).endVertex();
        } else {
            bb.vertex(m, x, y, 0f).color(r, g, b, a).endVertex();
        }
    }

    static void vtxTex(float x, float y, float u, float v, float r, float g, float b, float a) {
        if (plano) {
            float px = (x - pcx) * pesc, py = (pcy - y) * pesc;
            bb.vertex(m, ox + rx * px + ux * py, oy + ry * px + uy * py, oz + rz * px + uz * py).uv(u, v).color(r, g, b, a).endVertex();
        } else {
            bb.vertex(m, x, y, 0f).uv(u, v).color(r, g, b, a).endVertex();
        }
    }

    /** Vertice 3D directo (espacio de camara, para bolt3d). */
    static void vtx3(float x, float y, float z, float r, float g, float b, float a) {
        bb.vertex(m, x, y, z).color(r, g, b, a).endVertex();
    }

    /** Rectangulo de color plano. */
    static void rect(float x0, float y0, float x1, float y1, float r, float g, float b, float a) {
        vtx(x0, y0, r, g, b, a);
        vtx(x1, y0, r, g, b, a);
        vtx(x1, y1, r, g, b, a);
        vtx(x0, y1, r, g, b, a);
    }

    /** Segmento de linea con grosor w. */
    static void seg(float x0, float y0, float x1, float y1, float w,
                    float r, float g, float b, float a) {
        float dx = x1 - x0;
        float dy = y1 - y0;
        float len = (float) Math.sqrt(dx * dx + dy * dy);
        if (len < 0.001f) return;
        float nx = -dy / len * w * 0.5f;
        float ny = dx / len * w * 0.5f;
        vtx(x0 + nx, y0 + ny, r, g, b, a);
        vtx(x1 + nx, y1 + ny, r, g, b, a);
        vtx(x1 - nx, y1 - ny, r, g, b, a);
        vtx(x0 - nx, y0 - ny, r, g, b, a);
    }

    /** Disco con degradado radial (centro opaco -> borde transparente). Se usa para los halos. */
    static void halo(float cx, float cy, float radio, float r, float g, float b, float a) {
        final int n = 22;
        for (int i = 0; i < n; i++) {
            double a0 = i * (Math.PI * 2 / n);
            double a1 = (i + 1) * (Math.PI * 2 / n);
            vtx(cx, cy, r, g, b, a);
            vtx(cx + (float) Math.cos(a0) * radio, cy + (float) Math.sin(a0) * radio, r, g, b, 0f);
            vtx(cx + (float) Math.cos(a1) * radio, cy + (float) Math.sin(a1) * radio, r, g, b, 0f);
            vtx(cx, cy, r, g, b, a);
        }
    }
}
