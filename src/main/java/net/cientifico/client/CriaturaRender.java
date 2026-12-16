package net.cientifico.client;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexSorting;
import net.cientifico.CientificoMod;
import net.cientifico.client.modelo.CientificaRig;
import net.cientifico.client.modelo.CriaturaRig;
import net.cientifico.client.modelo.Estado;
import net.cientifico.client.modelo.LabRig;
import net.cientifico.client.modelo.Sumidero;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;
import org.lwjgl.opengl.GL11;

/**
 * Dibuja los personajes en 3D real en framebuffers fuera de pantalla:
 *  - dibujarCuerpo / dibujarBrazo: el holograma (el villano en una grieta de la pantalla, version original).
 *  - escenaMundo: villano o desertora + laboratorio de fondo, en una textura de tamano fijo que luego se pega
 *    en la grieta / el corazon que estan EN EL MUNDO (ver MundoRender).
 */
public final class CriaturaRender {
    private static ResourceLocation tex(String n) {
        return new ResourceLocation(CientificoMod.MOD_ID, "textures/entity/" + n + ".png");
    }

    private static final ResourceLocation TEX = tex("criatura"), TEX_GLOW = tex("criatura_glow");
    private static final ResourceLocation TEX_C = tex("cientifica"), TEX_C_GLOW = tex("cientifica_glow");
    private static final ResourceLocation TEX_LM = tex("lab_malo"), TEX_LM_GLOW = tex("lab_malo_glow");
    private static final ResourceLocation TEX_LB = tex("lab_bueno"), TEX_LB_GLOW = tex("lab_bueno_glow");

    private static final CriaturaRig RIG = new CriaturaRig();
    private static final CientificaRig CIENT = new CientificaRig();
    private static final LabRig LAB = new LabRig();
    private static final boolean[] SOLO_BRAZO_I = RIG.subarbol("hombro_i");
    private static final boolean[] SOLO_BRAZO_D = RIG.subarbol("hombro_d");

    private static TextureTarget fb;          // holograma (tamano de la ventana / 2)
    private static TextureTarget fbMundo;     // escenas del mundo (tamano fijo)

    /** Halos de los ojos del villano (0..1 de la pantalla, y hacia abajo) del ultimo cuerpo dibujado. */
    public static final float[][] HALO_OJOS = new float[2][3];
    /** Posicion de las manos (0..1 de la textura de la escena, y hacia abajo) de la ultima escena dibujada. */
    public static final float[][] MANOS = new float[2][2];

    private CriaturaRender() {}

    private interface Emisor {
        void emitir(Matrix4f vista, boolean brillo, Sumidero out);
    }

    private static final class Salida implements Sumidero {
        BufferBuilder bb;

        @Override
        public void vertice(float x, float y, float z, float u, float v, float r, float g, float b, float a) {
            bb.vertex(x, y, z).color(r, g, b, a).uv(u, v).endVertex();
        }
    }

    private static final Salida SALIDA = new Salida();

    // ------------------------------------------------------------------ framebuffers
    public static int texturaId() {
        return fb == null ? 0 : fb.getColorTextureId();
    }

    public static int texturaMundo() {
        return fbMundo == null ? 0 : fbMundo.getColorTextureId();
    }

    private static TextureTarget asegurar(TextureTarget t, int w, int h) {
        if (t == null) {
            t = new TextureTarget(w, h, true, Minecraft.ON_OSX);
            t.setClearColor(0f, 0f, 0f, 0f);
            t.setFilterMode(GL11.GL_LINEAR);
        } else if (t.width != w || t.height != h) {
            t.resize(w, h, Minecraft.ON_OSX);
        }
        return t;
    }

    public static void liberar() {
        if (fb != null) {
            fb.destroyBuffers();
            fb = null;
        }
        if (fbMundo != null) {
            fbMundo.destroyBuffers();
            fbMundo = null;
        }
    }

    // ------------------------------------------------------------------ camaras
    private static Matrix4f vistaVillano(Estado e) {
        float ap = e.aparicion < 0f ? 0f : (e.aparicion > 1f ? 1f : e.aparicion);
        ap = ap * ap * (3f - 2f * ap);
        float dist = 150f + (60f - 150f) * ap - 3f * e.voz - 4f * e.enfasis;
        Matrix4f m = new Matrix4f();
        m.translate(0f, -35f + (1f - ap) * 6f, -dist);
        m.rotateZ((float) Math.sin(e.t * 0.4) * 0.025f + e.tic * 0.05f * (float) Math.sin(e.t * 55.0));
        m.rotateY((float) Math.sin(e.t * 0.27) * 0.06f);
        return m;
    }

    private static Matrix4f vistaCientifica(Estado e) {
        float ap = e.aparicion < 0f ? 0f : (e.aparicion > 1f ? 1f : e.aparicion);
        ap = ap * ap * (3f - 2f * ap);
        float dist = 64f + (38f - 64f) * ap;
        Matrix4f m = new Matrix4f();
        m.translate(0f, -15f, -dist);
        m.rotateY((float) Math.sin(e.t * 0.2) * 0.04f);
        return m;
    }

    // ------------------------------------------------------------------ estado de GL
    private static void prepararGl(RenderTarget destino, Matrix4f proj) {
        if (destino != null) {
            destino.clear(Minecraft.ON_OSX);
            destino.bindWrite(true);
        } else {
            RenderSystem.clear(GL11.GL_DEPTH_BUFFER_BIT, Minecraft.ON_OSX);
        }
        RenderSystem.backupProjectionMatrix();
        RenderSystem.setProjectionMatrix(proj, VertexSorting.DISTANCE_TO_ORIGIN);
        PoseStack mv = RenderSystem.getModelViewStack();
        mv.pushPose();
        mv.setIdentity();
        RenderSystem.applyModelViewMatrix();
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(true);
        RenderSystem.depthFunc(GL11.GL_LEQUAL);
        RenderSystem.disableCull();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
    }

    private static void restaurarGl() {
        PoseStack mv = RenderSystem.getModelViewStack();
        mv.popPose();
        RenderSystem.applyModelViewMatrix();
        RenderSystem.restoreProjectionMatrix();
        RenderSystem.depthMask(true);
        RenderSystem.defaultBlendFunc();
        Minecraft.getInstance().getMainRenderTarget().bindWrite(true);
    }

    /** Una pasada normal (con luz) + una aditiva (capa que brilla). */
    private static void pasada(ResourceLocation tex, ResourceLocation glow, Matrix4f vista, Emisor em) {
        BufferBuilder bb = Tesselator.getInstance().getBuilder();
        RenderSystem.depthMask(true);
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShader(GameRenderer::getPositionColorTexShader);
        RenderSystem.setShaderTexture(0, tex);
        bb.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR_TEX);
        SALIDA.bb = bb;
        em.emitir(vista, false, SALIDA);
        BufferUploader.drawWithShader(bb.end());

        RenderSystem.depthMask(false);
        RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
        RenderSystem.setShader(GameRenderer::getPositionColorTexShader);
        RenderSystem.setShaderTexture(0, glow);
        bb.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR_TEX);
        em.emitir(vista, true, SALIDA);
        BufferUploader.drawWithShader(bb.end());
        SALIDA.bb = null;
        RenderSystem.depthMask(true);
        RenderSystem.defaultBlendFunc();
    }

    // ------------------------------------------------------------------ holograma (version original, sin laboratorio)
    public static void dibujarCuerpo(Estado e, int pxW, int pxH) {
        int w = Math.max(64, pxW / 2);
        int h = Math.max(64, pxH / 2);
        fb = asegurar(fb, w, h);
        Matrix4f proj = new Matrix4f().setPerspective((float) Math.toRadians(55.0), w / (float) h, 0.3f, 500f);
        Matrix4f vista = vistaVillano(e);
        RIG.animar(e);
        prepararGl(fb, proj);
        pasada(TEX, TEX_GLOW, vista, (v, br, out) -> RIG.emitir(v, e, br, null, out));
        restaurarGl();

        Vector3f p = new Vector3f();
        String[] ojos = {"ojo_i", "ojo_d"};
        for (int i = 0; i < 2; i++) {
            RIG.centroEye(vista, ojos[i], 0f, 0f, 0.5f, p);
            Vector4f c = proj.transform(new Vector4f(p.x, p.y, p.z, 1f));
            float iw = c.w > 0.01f ? 1f / c.w : 0f;
            HALO_OJOS[i][0] = c.x * iw * 0.5f + 0.5f;
            HALO_OJOS[i][1] = 1f - (c.y * iw * 0.5f + 0.5f);
            HALO_OJOS[i][2] = iw;
        }
    }

    /** Un brazo del villano directo a la pantalla, sin recortar (zarpazo del holograma). */
    public static void dibujarBrazo(Estado e, int lado, int pxW, int pxH) {
        Matrix4f proj = new Matrix4f().setPerspective((float) Math.toRadians(55.0), pxW / (float) pxH, 0.3f, 500f);
        Matrix4f vista = vistaVillano(e);
        prepararGl(null, proj);
        boolean[] filtro = lado == 0 ? SOLO_BRAZO_I : SOLO_BRAZO_D;
        pasada(TEX, TEX_GLOW, vista, (v, br, out) -> RIG.emitir(v, e, br, filtro, out));
        restaurarGl();
    }

    // ------------------------------------------------------------------ escenas del mundo (personaje + laboratorio)
    /** Dibuja personaje + laboratorio en la textura fija w x h y mide donde estan las manos. */
    public static void escenaMundo(Estado e, boolean malo, int w, int h) {
        fbMundo = asegurar(fbMundo, w, h);
        Matrix4f proj = new Matrix4f().setPerspective((float) Math.toRadians(55.0), w / (float) h, 0.3f, 900f);
        Matrix4f vista = malo ? vistaVillano(e) : vistaCientifica(e);
        Matrix4f vistaLab = new Matrix4f(vista).translate(0f, malo ? 0f : 18f, 0f);
        if (malo) RIG.animar(e); else CIENT.animar(e);
        float luces = LabRig.titileo(e.t, malo);

        prepararGl(fbMundo, proj);
        pasada(malo ? TEX_LM : TEX_LB, malo ? TEX_LM_GLOW : TEX_LB_GLOW, vistaLab, (v, br, out) -> LAB.emitir(v, br, br ? luces : 0f, malo, out));
        if (malo) pasada(TEX, TEX_GLOW, vista, (v, br, out) -> RIG.emitir(v, e, br, null, out));
        else pasada(TEX_C, TEX_C_GLOW, vista, (v, br, out) -> CIENT.emitir(v, e, br, null, out));
        restaurarGl();

        Vector3f p = new Vector3f();
        String[] manos = {"mano_i", "mano_d"};
        for (int i = 0; i < 2; i++) {
            if (malo) RIG.centroEye(vista, manos[i], 0f, -2f, 0f, p);
            else CIENT.punto(vista, manos[i], 0f, -1.5f, 0f, p);
            Vector4f c = proj.transform(new Vector4f(p.x, p.y, p.z, 1f));
            float iw = c.w > 0.01f ? 1f / c.w : 0f;
            MANOS[i][0] = c.x * iw * 0.5f + 0.5f;
            MANOS[i][1] = 1f - (c.y * iw * 0.5f + 0.5f);
        }
    }
}
