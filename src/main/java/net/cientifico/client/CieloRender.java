package net.cientifico.client;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.util.Random;
import net.cientifico.CientificoMod;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix4f;

/**
 * Cielo de verdad (en el mundo): esferas alrededor de la camara con el vortice VERDE (tormenta) y el vortice AZUL
 * (calmado). En modo guerra cada una ocupa una mitad y la frontera se mueve; el lado verde lanza rayos 3D.
 */
public final class CieloRender {
    private static final ResourceLocation TEX_VERDE = new ResourceLocation(CientificoMod.MOD_ID, "textures/environment/vortice.png");
    private static final ResourceLocation TEX_AZUL = new ResourceLocation(CientificoMod.MOD_ID, "textures/environment/vortice_azul.png");
    private static final int LONG = 64;
    private static final int LAT = 32;
    private static final float RADIO = 80f;
    private static final float GAMMA_MAX = 1.95f;

    private CieloRender() {}

    public static void dibujar(PoseStack ps) {
        CieloEstado.actualizar();
        float verde = CieloEstado.verde();
        float azul = CieloEstado.azul();
        if (verde < 0.01f && azul < 0.01f) return;
        float t = CieloEstado.reloj();
        float div = CieloEstado.division();
        float frente = CieloEstado.frente();
        double yaw = Math.toRadians(CieloEstado.yaw());
        double el = Math.toRadians(40.0);

        // centro del vortice: 40 grados sobre el horizonte, hacia donde miraba el jugador
        float cx = (float) (-Math.sin(yaw) * Math.cos(el));
        float cy = (float) Math.sin(el);
        float cz = (float) (Math.cos(yaw) * Math.cos(el));
        float ax = -cz, az = cx;
        float al = (float) Math.sqrt(ax * ax + az * az);
        ax /= al;
        az /= al;
        float bx = cy * az, by = cz * ax - cx * az, bz = -cy * ax;
        // eje de la frontera: la derecha del jugador
        float fx = (float) -Math.cos(yaw), fz = (float) -Math.sin(yaw);

        float flash = EventoCliente.actual() != null ? EventoCliente.actual().flash() : CieloEstado.flashGuerra();

        PoseStack mv = RenderSystem.getModelViewStack();
        mv.pushPose();
        mv.setIdentity();
        RenderSystem.applyModelViewMatrix();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableCull();
        RenderSystem.disableDepthTest();
        RenderSystem.depthMask(false);

        Matrix4f m = ps.last().pose();
        if (azul > 0.01f) {
            RenderSystem.setShader(GameRenderer::getPositionColorTexShader);
            RenderSystem.setShaderTexture(0, TEX_AZUL);
            esfera(m, azul, false, div, frente, fx, fz, cx, cy, cz, ax, az, bx, by, bz, -t * 0.07f, 1f);
        }
        if (verde > 0.01f) {
            RenderSystem.setShader(GameRenderer::getPositionColorTexShader);
            RenderSystem.setShaderTexture(0, TEX_VERDE);
            esfera(m, verde, true, div, frente, fx, fz, cx, cy, cz, ax, az, bx, by, bz, t * 0.30f, Math.min(1f, 0.80f + 0.35f * flash));
        }
        if (!CieloEstado.RAYOS.isEmpty() && verde > 0.3f) rayos3d(m, t, verde);

        RenderSystem.depthMask(true);
        RenderSystem.enableCull();
        RenderSystem.enableDepthTest();
        mv.popPose();
        RenderSystem.applyModelViewMatrix();
    }

    private static float suave(float e0, float e1, float x) {
        float k = (x - e0) / (e1 - e0);
        k = k < 0f ? 0f : (k > 1f ? 1f : k);
        return k * k * (3f - 2f * k);
    }

    private static void esfera(Matrix4f m, float peso, boolean esVerde, float div, float frente, float fx, float fz,
                               float cx, float cy, float cz, float ax, float az, float bx, float by, float bz,
                               float rot, float luz) {
        BufferBuilder bb = Tesselator.getInstance().getBuilder();
        bb.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR_TEX);
        for (int i = 0; i < LAT; i++) {
            float e0 = (float) (-Math.PI / 2 + Math.PI * i / LAT);
            float e1 = (float) (-Math.PI / 2 + Math.PI * (i + 1) / LAT);
            for (int j = 0; j < LONG; j++) {
                float a0 = (float) (2 * Math.PI * j / LONG);
                float a1 = (float) (2 * Math.PI * (j + 1) / LONG);
                punto(bb, m, e0, a0, peso, esVerde, div, frente, fx, fz, cx, cy, cz, ax, az, bx, by, bz, rot, luz);
                punto(bb, m, e0, a1, peso, esVerde, div, frente, fx, fz, cx, cy, cz, ax, az, bx, by, bz, rot, luz);
                punto(bb, m, e1, a1, peso, esVerde, div, frente, fx, fz, cx, cy, cz, ax, az, bx, by, bz, rot, luz);
                punto(bb, m, e1, a0, peso, esVerde, div, frente, fx, fz, cx, cy, cz, ax, az, bx, by, bz, rot, luz);
            }
        }
        BufferUploader.drawWithShader(bb.end());
    }

    private static void punto(BufferBuilder bb, Matrix4f m, float el, float az0, float peso, boolean esVerde, float div,
                              float frente, float fx, float fz, float cx, float cy, float cz, float ax, float az,
                              float bx, float by, float bz, float rot, float luz) {
        float ce = (float) Math.cos(el);
        float dx = ce * (float) Math.sin(az0);
        float dy = (float) Math.sin(el);
        float dz = ce * (float) Math.cos(az0);
        float cosg = dx * cx + dy * cy + dz * cz;
        cosg = cosg < -1f ? -1f : (cosg > 1f ? 1f : cosg);
        float gamma = (float) Math.acos(cosg);
        float phi = (float) Math.atan2(dx * bx + dy * by + dz * bz, dx * ax + dz * az) + rot;
        float rr = gamma / GAMMA_MAX;
        if (rr > 1f) rr = 1f;
        float u = 0.5f + 0.5f * rr * (float) Math.cos(phi);
        float v = 0.5f + 0.5f * rr * (float) Math.sin(phi);
        // peso de este color en este punto del cielo (modo guerra: cada color ocupa su mitad)
        float lado = suave(frente - 0.16f, frente + 0.16f, dx * fx + dz * fz);     // 1 = lado verde
        float w = esVerde ? 1f - div + div * lado : 1f - div + div * (1f - lado);
        float alfa = Math.min(1f, peso * w * 0.97f);
        bb.vertex(m, dx * RADIO, dy * RADIO, dz * RADIO).color(luz, luz, luz, alfa).uv(u, v).endVertex();
    }

    // ------------------------------------------------------------------ rayos 3D del lado verde
    private static void rayos3d(Matrix4f m, float t, float peso) {
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
        BufferBuilder bb = Tesselator.getInstance().getBuilder();
        bb.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        for (CieloEstado.Rayo3D r : CieloEstado.RAYOS) {
            float dt = t - r.inicio;
            if (dt < 0f || dt > 0.7f) continue;
            float vida = (float) Math.exp(-dt * 4.0) * (0.55f + 0.45f * (float) Math.sin(dt * 90.0));
            Random rnd = new Random(r.semilla);
            float az = r.az, el = r.el;
            float[] prev = dir(az, el);
            for (int s = 0; s < 11; s++) {
                az += (rnd.nextFloat() - 0.5f) * 0.14f;
                el -= 0.075f + rnd.nextFloat() * 0.03f;
                float[] cur = dir(az, el);
                segmento(bb, m, prev, cur, 1.7f * (1f - s * 0.04f), 0.65f, 1f, 0.7f, vida * peso);
                segmento(bb, m, prev, cur, 5.5f, 0.15f, 0.9f, 0.3f, vida * peso * 0.30f);      // resplandor
                prev = cur;
            }
        }
        BufferUploader.drawWithShader(bb.end());
        RenderSystem.defaultBlendFunc();
    }

    private static float[] dir(float az, float el) {
        float ce = (float) Math.cos(el);
        return new float[]{ce * (float) Math.sin(az) * (RADIO - 2f), (float) Math.sin(el) * (RADIO - 2f), ce * (float) Math.cos(az) * (RADIO - 2f)};
    }

    private static void segmento(BufferBuilder bb, Matrix4f m, float[] p, float[] q, float ancho, float r, float g, float b, float a) {
        float sx = q[0] - p[0], sy = q[1] - p[1], sz = q[2] - p[2];
        // perpendicular = radial x segmento
        float nx = p[1] * sz - p[2] * sy, ny = p[2] * sx - p[0] * sz, nz = p[0] * sy - p[1] * sx;
        float l = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
        if (l < 1e-4f) return;
        float k = ancho * 0.5f / l;
        nx *= k;
        ny *= k;
        nz *= k;
        bb.vertex(m, p[0] + nx, p[1] + ny, p[2] + nz).color(r, g, b, a).endVertex();
        bb.vertex(m, q[0] + nx, q[1] + ny, q[2] + nz).color(r, g, b, a).endVertex();
        bb.vertex(m, q[0] - nx, q[1] - ny, q[2] - nz).color(r, g, b, a).endVertex();
        bb.vertex(m, p[0] - nx, p[1] - ny, p[2] - nz).color(r, g, b, a).endVertex();
    }
}
