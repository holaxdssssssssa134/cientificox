package net.cientifico.client;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.cientifico.CientificoMod;
import net.cientifico.Constantes;
import net.cientifico.Dialogo;
import net.cientifico.client.modelo.Estado;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

/**
 * Lo que vive EN EL MUNDO (no en la pantalla):
 *  - ROMPERCIELO: una grieta en el cielo con el laboratorio y el cientifico detras; la abre tirando con las manos.
 *  - DESERTORA: la cupula de cristal alrededor de quien lanzo el evento y, dentro, un corazon que ella abre con las manos.
 */
public final class MundoRender {
    private static final int RW = 768, RH = 432;      // textura virtual de la grieta (16:9)
    private static final int CW = 576, CH = 480;      // textura virtual del corazon
    private static final ResourceLocation TEX_CUPULA = new ResourceLocation(CientificoMod.MOD_ID, "textures/environment/cupula.png");

    private MundoRender() {}

    // ------------------------------------------------------------------ etapas del render del mundo
    /** Justo despues del cielo: la grieta y las escenas offscreen. */
    public static void alCielo(PoseStack ps, Vec3 cam) {
        EventoCliente.Activo a = EventoCliente.actual();
        if (a == null) return;
        if (a.tipo == Dialogo.Tipo.ROMPECIELO) {
            grieta(ps, cam, a);
        } else if (a.tipo == Dialogo.Tipo.DESERTORA && a.dentro() && a.lente() > 0.02f) {
            CriaturaRender.escenaMundo(estadoCientifica(a), false, CW, CH);       // la escena se pega luego, en alParticulas
        }
    }

    /** Despues de las particulas (con profundidad): la cupula y el corazon. */
    public static void alParticulas(PoseStack ps, Vec3 cam) {
        EventoCliente.Activo a = EventoCliente.actual();
        if (a == null || a.tipo != Dialogo.Tipo.DESERTORA) return;
        float build = a.cupulaBuild();
        if (build > 0.002f) cupula(ps, cam, a, build, a.cupulaFade());
        if (a.dentro() && a.lente() > 0.02f && CriaturaRender.texturaMundo() != 0) corazon(ps, cam, a);
    }

    // ------------------------------------------------------------------ utilidades
    private static PoseStack preparar(boolean profundidad) {
        PoseStack mv = RenderSystem.getModelViewStack();
        mv.pushPose();
        mv.setIdentity();
        RenderSystem.applyModelViewMatrix();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableCull();
        if (profundidad) RenderSystem.enableDepthTest(); else RenderSystem.disableDepthTest();
        RenderSystem.depthMask(false);
        return mv;
    }

    private static void terminar(PoseStack mv) {
        Pincel.planoOff();
        RenderSystem.defaultBlendFunc();
        RenderSystem.depthMask(true);
        RenderSystem.enableCull();
        RenderSystem.enableDepthTest();
        mv.popPose();
        RenderSystem.applyModelViewMatrix();
    }

    /** Vectores derecha/arriba (de quien mira en la direccion dir) para un plano que lo encara. */
    private static float[][] ejes(float[] dir) {
        float rx = -dir[2], ry = 0f, rz = dir[0];            // dir x up(0,1,0) = (-dz, 0, dx), normalizado abajo
        float l = (float) Math.sqrt(rx * rx + rz * rz);
        rx /= l;
        rz /= l;
        // up = right x dir
        float ux = ry * dir[2] - rz * dir[1];
        float uy = rz * dir[0] - rx * dir[2];
        float uz = rx * dir[1] - ry * dir[0];
        float ul = (float) Math.sqrt(ux * ux + uy * uy + uz * uz);
        return new float[][]{{rx, ry, rz}, {ux / ul, uy / ul, uz / ul}};
    }

    private static float[] direccion(float yawGrados, double elevGrados) {
        double yaw = Math.toRadians(yawGrados), el = Math.toRadians(elevGrados);
        return new float[]{(float) (-Math.sin(yaw) * Math.cos(el)), (float) Math.sin(el), (float) (Math.cos(yaw) * Math.cos(el))};
    }

    // ------------------------------------------------------------------ la grieta del cielo (villano)
    private static Estado estadoVillano(EventoCliente.Activo a) {
        Estado e = new Estado();
        e.t = a.tiempo();
        e.aparicion = a.aparicion();
        e.voz = a.voz();
        e.enfasis = a.enfasis;
        e.flash = a.flash();
        e.controlAbrir = true;
        e.abrir = a.abrirPose();
        float tv = (float) (Math.sin(e.t * 2.7) * Math.sin(e.t * 1.3 + 1.0));
        e.tic = tv > 0.88f ? 1f : 0f;
        return e;
    }

    private static void grieta(PoseStack ps, Vec3 cam, EventoCliente.Activo a) {
        float lente = a.lente();
        if (lente < 0.02f) return;
        Estado e = estadoVillano(a);
        CriaturaRender.escenaMundo(e, true, RW, RH);
        int tex = CriaturaRender.texturaMundo();
        if (tex == 0) return;

        float[] dir = direccion(a.yaw0, 30.0);
        double dist = 85.0;
        float[][] ej = ejes(dir);
        float ox = (float) (a.ox + dir[0] * dist - cam.x);
        float oy = (float) (a.oy + 1.6 + dir[1] * dist - cam.y);
        float oz = (float) (a.oz + dir[2] * dist - cam.z);
        float esc = 100f / RW;

        // la grieta tiene exactamente la forma que dejan las manos al separarse
        float uL = CriaturaRender.MANOS[0][0], uR = CriaturaRender.MANOS[1][0];
        float vL = CriaturaRender.MANOS[0][1], vR = CriaturaRender.MANOS[1][1];
        float cx = (uL + uR) * 0.5f * RW;
        float cy = (vL + vR) * 0.5f * RH;
        float mitad = Math.max(2f, Math.abs(uR - uL) * 0.5f * RW);
        float crack = Math.max(0.04f, Math.min(1.2f, mitad / (RW * 0.56f)));
        EventoRender.geometria(RW, RH, cx, cy, crack, lente);
        EventoRender.fijarLente(cx, mitad);

        float t = a.tiempo();
        PoseStack mv = preparar(false);
        Matrix4f m = ps.last().pose();
        Pincel.planoOn(ox, oy, oz, ej[0], ej[1], esc, RW / 2f, RH / 2f);
        Pincel.inicio(m);
        EventoRender.relleno(t, lente);
        Pincel.fin();
        EventoRender.compuesto(m, RW, RH, Math.min(1f, EventoRender.ramp(lente, 0.05f, 0.3f)), a.flash(), tex);
        RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
        Pincel.inicio(m);
        EventoRender.contorno(t, RW, RH, crack);
        Pincel.fin();
        terminar(mv);
    }

    // ------------------------------------------------------------------ el corazon de la desertora
    private static Estado estadoCientifica(EventoCliente.Activo a) {
        Estado e = new Estado();
        e.t = a.tiempo();
        e.aparicion = a.aparicion();
        e.voz = a.voz();
        e.enfasis = a.enfasis;
        e.abrir = a.abrirPose();
        e.gesto = a.gesto();
        e.zarpazoD = a.saludo();          // en la desertora este campo es el saludo con la mano
        e.flash = 0f;
        return e;
    }

    private static final int N_CORAZON = 72;

    private static float[] puntoCorazon(int i, float k, float cx, float cy) {
        double t = i * (2 * Math.PI / N_CORAZON);
        double x = 16 * Math.pow(Math.sin(t), 3);
        double y = 13 * Math.cos(t) - 5 * Math.cos(2 * t) - 2 * Math.cos(3 * t) - Math.cos(4 * t);
        return new float[]{cx + (float) x * k, cy - ((float) y + 2.5f) * k};
    }

    private static void corazon(PoseStack ps, Vec3 cam, EventoCliente.Activo a) {
        float lente = a.lente();
        float t = a.tiempo();
        float[] dh = direccion(a.yaw0, 0.0);
        float[][] ej = ejes(dh);
        float dist = 9f;
        float ox = (float) (a.ox + dh[0] * dist - cam.x);
        float oy = (float) (a.oy + 8.0 - cam.y);
        float oz = (float) (a.oz + dh[2] * dist - cam.z);
        float esc = 15f / CW;

        float hw = CW * 0.385f * lente * (1f + 0.012f * (float) Math.sin(t * 1.4));      // el corazon "late" suavemente
        float k = hw / 16f;
        float cx = CW / 2f, cy = CH * 0.47f;
        float fcx = cx, fcy = cy - 3.5f * k;                                            // centro del abanico

        PoseStack mv = preparar(true);
        Matrix4f m = ps.last().pose();
        Pincel.planoOn(ox, oy, oz, ej[0], ej[1], esc, CW / 2f, CH / 2f);

        // 1) brillo suave detras
        Pincel.inicio(m);
        for (int i = 0; i < N_CORAZON; i++) {
            float[] p0 = puntoCorazon(i, k * 1.05f, cx, cy);
            float[] p1 = puntoCorazon(i + 1, k * 1.05f, cx, cy);
            Pincel.vtx(fcx, fcy, 0.75f, 0.92f, 1f, 0.95f);
            Pincel.vtx(p0[0], p0[1], 0.75f, 0.92f, 1f, 0.95f);
            Pincel.vtx(p1[0], p1[1], 0.75f, 0.92f, 1f, 0.95f);
            Pincel.vtx(fcx, fcy, 0.75f, 0.92f, 1f, 0.95f);
        }
        Pincel.fin();

        // 2) la escena (laboratorio + desertora) recortada con forma de corazon
        float alfa = Math.min(1f, EventoRender.ramp(lente, 0.08f, 0.35f));
        Pincel.inicioTexId(m, CriaturaRender.texturaMundo());
        for (int i = 0; i < N_CORAZON; i++) {
            float[] p0 = puntoCorazon(i, k, cx, cy);
            float[] p1 = puntoCorazon(i + 1, k, cx, cy);
            Pincel.vtxTex(fcx, fcy, fcx / CW, 1f - fcy / CH, 1f, 1f, 1f, alfa);
            Pincel.vtxTex(p0[0], p0[1], p0[0] / CW, 1f - p0[1] / CH, 1f, 1f, 1f, alfa);
            Pincel.vtxTex(p1[0], p1[1], p1[0] / CW, 1f - p1[1] / CH, 1f, 1f, 1f, alfa);
            Pincel.vtxTex(fcx, fcy, fcx / CW, 1f - fcy / CH, 1f, 1f, 1f, alfa);
        }
        Pincel.fin();

        // 3) contorno luminoso rosa/blanco/celeste + chispas (aditivo)
        RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
        Pincel.inicio(m);
        float la = lente * (0.85f + 0.15f * (float) Math.sin(t * 2.2));
        for (int i = 0; i < N_CORAZON; i++) {
            float[] p0 = puntoCorazon(i, k, cx, cy);
            float[] p1 = puntoCorazon(i + 1, k, cx, cy);
            Pincel.seg(p0[0], p0[1], p1[0], p1[1], 38f * lente, 0.55f, 0.85f, 1.0f, 0.18f * la);
            Pincel.seg(p0[0], p0[1], p1[0], p1[1], 16f * lente, 1.0f, 0.65f, 0.85f, 0.45f * la);
            Pincel.seg(p0[0], p0[1], p1[0], p1[1], 5f * lente, 1.0f, 1.0f, 1.0f, 0.95f * la);
        }
        for (int s = 0; s < 26; s++) {
            double ang = s * 0.2417 + t * 0.35;
            int idx = (int) ((ang / (2 * Math.PI) % 1.0) * N_CORAZON);
            float[] p = puntoCorazon(idx, k * (1.04f + 0.10f * ((s * 37) % 10) / 10f), cx, cy);
            float tw = 0.5f + 0.5f * (float) Math.sin(t * 3.0 + s * 1.7);
            float z = 5f + 7f * tw;
            Pincel.rect(p[0] - z, p[1] - 1.2f, p[0] + z, p[1] + 1.2f, 1f, 1f, 1f, 0.8f * tw * la);
            Pincel.rect(p[0] - 1.2f, p[1] - z, p[0] + 1.2f, p[1] + z, 1f, 1f, 1f, 0.8f * tw * la);
        }
        Pincel.fin();
        terminar(mv);
    }

    // ------------------------------------------------------------------ la cupula
    private static final int C_LONG = 56, C_LAT = 20;

    private static float suave(float e0, float e1, float x) {
        float k = (x - e0) / (e1 - e0);
        k = k < 0f ? 0f : (k > 1f ? 1f : k);
        return k * k * (3f - 2f * k);
    }

    private static void cupula(PoseStack ps, Vec3 cam, EventoCliente.Activo a, float build, float fade) {
        float R = Constantes.RADIO_CUPULA;
        float cx = (float) (a.ox - cam.x), cy = (float) (a.oy - cam.y), cz = (float) (a.oz - cam.z);
        float t = a.tiempo();
        float frente = build * (float) (Math.PI / 2 + 0.12);       // elevacion hasta donde ha crecido
        PoseStack mv = preparar(true);
        Matrix4f m = ps.last().pose();
        RenderSystem.setShader(GameRenderer::getPositionColorTexShader);
        RenderSystem.setShaderTexture(0, TEX_CUPULA);
        BufferBuilder bb = Tesselator.getInstance().getBuilder();
        bb.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR_TEX);
        for (int i = 0; i < C_LAT; i++) {
            float e0 = (float) (Math.PI / 2 * i / C_LAT), e1 = (float) (Math.PI / 2 * (i + 1) / C_LAT);
            for (int j = 0; j < C_LONG; j++) {
                float a0 = (float) (2 * Math.PI * j / C_LONG), a1 = (float) (2 * Math.PI * (j + 1) / C_LONG);
                vCupula(bb, m, cx, cy, cz, R, e0, a0, frente, fade, t);
                vCupula(bb, m, cx, cy, cz, R, e0, a1, frente, fade, t);
                vCupula(bb, m, cx, cy, cz, R, e1, a1, frente, fade, t);
                vCupula(bb, m, cx, cy, cz, R, e1, a0, frente, fade, t);
            }
        }
        BufferUploader.drawWithShader(bb.end());

        // aro luminoso en el suelo
        RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        bb.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        float aro = Math.min(1f, build * 3f) * fade * (0.7f + 0.3f * (float) Math.sin(t * 2.0));
        for (int j = 0; j < 96; j++) {
            double a0 = 2 * Math.PI * j / 96, a1 = 2 * Math.PI * (j + 1) / 96;
            float x0 = cx + R * (float) Math.sin(a0), z0 = cz + R * (float) Math.cos(a0);
            float x1 = cx + R * (float) Math.sin(a1), z1 = cz + R * (float) Math.cos(a1);
            float yy = cy + 0.06f;
            float ri = R - 0.8f, ro = R + 0.5f;
            bb.vertex(m, cx + ri * (float) Math.sin(a0), yy, cz + ri * (float) Math.cos(a0)).color(0.5f, 0.85f, 1f, 0f).endVertex();
            bb.vertex(m, x0, yy, z0).color(0.6f, 0.9f, 1f, 0.9f * aro).endVertex();
            bb.vertex(m, x1, yy, z1).color(0.6f, 0.9f, 1f, 0.9f * aro).endVertex();
            bb.vertex(m, cx + ri * (float) Math.sin(a1), yy, cz + ri * (float) Math.cos(a1)).color(0.5f, 0.85f, 1f, 0f).endVertex();
            bb.vertex(m, x0, yy, z0).color(0.6f, 0.9f, 1f, 0.9f * aro).endVertex();
            bb.vertex(m, cx + ro * (float) Math.sin(a0), yy, cz + ro * (float) Math.cos(a0)).color(0.5f, 0.85f, 1f, 0f).endVertex();
            bb.vertex(m, cx + ro * (float) Math.sin(a1), yy, cz + ro * (float) Math.cos(a1)).color(0.5f, 0.85f, 1f, 0f).endVertex();
            bb.vertex(m, x1, yy, z1).color(0.6f, 0.9f, 1f, 0.9f * aro).endVertex();
        }
        BufferUploader.drawWithShader(bb.end());
        terminar(mv);
    }

    private static void vCupula(BufferBuilder bb, Matrix4f m, float cx, float cy, float cz, float R, float el, float az,
                                float frente, float fade, float t) {
        float ce = (float) Math.cos(el);
        float x = cx + R * ce * (float) Math.sin(az);
        float y = cy + R * (float) Math.sin(el);
        float z = cz + R * ce * (float) Math.cos(az);
        float visible = 1f - suave(frente - 0.04f, frente, el);                          // solo hasta donde ha crecido
        float banda = (float) Math.exp(-Math.pow((el - frente) / 0.09, 2.0));            // borde brillante del crecimiento
        float brillo = 0.75f + 0.25f * (float) Math.sin(t * 1.3 + az * 3.0 + el * 5.0);
        float alfa = Math.min(1f, (0.62f * brillo * visible + 0.9f * banda) * fade);
        float r = 0.62f + 0.38f * banda, g = 0.86f + 0.14f * banda, b = 1f;
        bb.vertex(m, x, y, z).color(r, g, b, alfa).uv(az / (float) (2 * Math.PI) * 10f, el / (float) (Math.PI / 2) * 3.5f).endVertex();
    }
}
