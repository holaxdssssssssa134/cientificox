package net.cientifico.client;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import java.util.List;
import java.util.Random;
import net.cientifico.Dialogo;
import net.cientifico.client.modelo.Estado;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.cientifico.Chat;
import net.cientifico.CientificoMod;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import org.joml.Matrix4f;

/**
 * Dibuja la parte "de pantalla" del evento (HUD): tinte verde, la grieta, la criatura 3D recortada por la grieta,
 * halos de los ojos, rayos, destellos, vineta y subtitulos. El cielo en espiral esta en {@link CieloRender}.
 */
public final class EventoRender {
    // grieta / lente
    private static final int COL = 48;
    private static final float[] CX = new float[COL + 1];
    private static final float[] TOP = new float[COL + 1];
    private static final float[] BOT = new float[COL + 1];
    private static final float[] R1 = ruido(11);
    private static final float[] R2 = ruido(23);
    private static final float[] R3 = ruido(37);

    // parametros del lente (para el sombreado por columna)
    private static float lensCx, lensHalf;

    static void fijarLente(float cx, float half) {
        lensCx = cx;
        lensHalf = Math.max(half, 1f);
    }

    private EventoRender() {}

    // ------------------------------------------------------------------ utilidades
    static float sin(double x) { return (float) Math.sin(x); }
    static float cos(double x) { return (float) Math.cos(x); }
    static float clamp(float v, float a, float b) { return v < a ? a : (v > b ? b : v); }
    static float ramp(float t, float a, float b) { return clamp((t - a) / (b - a), 0f, 1f); }
    static float ease(float x) { return x * x * (3f - 2f * x); }
    static float lerp(float a, float b, float f) { return a + (b - a) * f; }

    private static float[] ruido(long seed) {
        Random r = new Random(seed);
        float[] a = new float[COL + 1];
        for (int i = 0; i <= COL; i++) {
            a[i] = r.nextFloat() * 2f - 1f;
            if (i > 0) a[i] = 0.62f * a[i - 1] + 0.38f * a[i];
        }
        return a;
    }

    /** 1 en el cielo, baja a 0 al llegar al horizonte (el suelo no se tapa). */
    private static float horiz(float y, float yH, float h) {
        return clamp((yH - y) / (0.12f * h), 0f, 1f);
    }

    // ------------------------------------------------------------------ principal
    public static void render(GuiGraphics g, float tickDelta) {
        EventoCliente.Activo e = EventoCliente.actual();
        if (e == null) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;

        if (e.tipo != Dialogo.Tipo.HOLOGRAMA) {
            renderOtros(g, e, mc);
            return;
        }
        Dialogo d = e.dialogo;
        float t = e.tiempo();
        float C = d.inicioCierre();

        // lineas de tiempo (0..1)
        float sky = e.verde();
        float crack = ease(ramp(t, 2.0f, 4.4f)) * (1f - ease(ramp(t, C + 1.6f, C + 3.2f)));
        float open = ease(ramp(t, 4.0f, 6.4f)) * (1f - ease(ramp(t, C, C + 1.8f)));
        float flash = e.flash();

        int w = g.guiWidth();
        int h = g.guiHeight();

        // estado de la criatura
        Estado est = new Estado();
        est.t = t;
        est.aparicion = ease(ramp(t, 4.6f, 11.5f)) * (1f - ease(ramp(t, C, C + 2.0f)));
        est.enfasis = e.actualizarVoz();
        est.voz = e.voz();
        est.zarpazoI = e.zarpazo(0);
        est.zarpazoD = e.zarpazo(1);
        est.flash = flash;
        float ticv = (float) (Math.sin(t * 2.7) * Math.sin(t * 1.3 + 1.0));
        est.tic = ticv > 0.88f ? 1f : 0f;

        float cx = w * 0.5f + sin(t * 0.8f) * w * 0.004f;
        float cy = h * 0.5f;
        boolean hayCriatura = crack > 0.01f && open > 0.08f;

        // 1) cuerpo 3D en el framebuffer propio (antes de tocar el HUD)
        if (hayCriatura) {
            g.flush();
            CriaturaRender.dibujarCuerpo(est, mc.getWindow().getWidth(), mc.getWindow().getHeight());
        }

        Matrix4f m = g.pose().last().pose();
        RenderSystem.disableDepthTest();
        RenderSystem.disableCull();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();

        // 3) lente de la grieta + criatura recortada
        if (crack > 0.01f) {
            geometria(w, h, cx, cy, crack, open);
            Pincel.inicio(m);
            relleno(t, open);
            Pincel.fin();
            if (hayCriatura && CriaturaRender.texturaId() != 0) {
                lensCx = cx;
                lensHalf = Math.max(crack * w * 0.56f, 1f);
                float alfa = clamp(ramp(open, 0.08f, 0.35f), 0f, 1f);
                compuesto(m, w, h, alfa, flash, CriaturaRender.texturaId());
            }
        }

        // 4) brillos aditivos: contorno de la grieta + rayos + halos de los ojos
        RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
        Pincel.inicio(m);
        if (crack > 0.01f) contorno(t, w, h, crack);
        rayos(e, t, w, h, h * 0.7f);
        if (hayCriatura) halos(w, h, est, open);
        Pincel.fin();
        RenderSystem.defaultBlendFunc();

        // 5) destellos de rayo + vineta
        Pincel.inicio(m);
        destellos(e, t, w, h);
        vineta(w, h, sky);
        Pincel.fin();

        // 6) los brazos que salen de la grieta hacia el jugador (sin recorte)
        if (hayCriatura && open > 0.6f) {
            if (est.zarpazoI > 0.02f) CriaturaRender.dibujarBrazo(est, 0, mc.getWindow().getWidth(), mc.getWindow().getHeight());
            if (est.zarpazoD > 0.02f) CriaturaRender.dibujarBrazo(est, 1, mc.getWindow().getWidth(), mc.getWindow().getHeight());
        }

        RenderSystem.setShaderColor(1f, 1f, 1f, 1f);
        RenderSystem.enableCull();
        RenderSystem.enableDepthTest();

        // 7) subtitulos
        subtitulos(g, mc, d, t, w, h, "Científico", 0x55FF55, ChatFormatting.GREEN);
    }

    // ------------------------------------------------------------------ composicion de la criatura
    static float sombra(float x) {
        float dd = Math.abs(x - lensCx) / lensHalf;
        return clamp(1f - 0.55f * dd * dd, 0.30f, 1f);
    }

    /** Pega la textura del framebuffer recortada por la forma de la grieta (columna por columna). */
    static void compuesto(Matrix4f m, int w, int h, float alfa, float flash, int textura) {
        Pincel.inicioTexId(m, textura);
        for (int i = 0; i < COL; i++) {
            float xa = CX[i];
            float xb = CX[i + 1];
            float sa = sombra(xa);
            float sb = sombra(xb);
            float ua = xa / w;
            float ub = xb / w;
            float ta = TOP[i], tb = TOP[i + 1], ba = BOT[i], bb2 = BOT[i + 1];
            Pincel.vtxTex(xa, ta, ua, 1f - ta / h, sa, sa, sa, alfa);
            Pincel.vtxTex(xb, tb, ub, 1f - tb / h, sb, sb, sb, alfa);
            Pincel.vtxTex(xb, bb2, ub, 1f - bb2 / h, sb, sb, sb, alfa);
            Pincel.vtxTex(xa, ba, ua, 1f - ba / h, sa, sa, sa, alfa);
        }
        Pincel.fin();
    }

    /** Resplandor tipo "bloom" sobre los ojos de la criatura (aditivo). */
    private static void halos(int w, int h, Estado est, float open) {
        float pulso = 0.75f + 0.25f * sin(est.t * 5f) + 0.5f * est.voz + 0.4f * est.flash;
        float apar = clamp(ramp(open, 0.2f, 0.7f), 0f, 1f);
        for (int i = 0; i < 2; i++) {
            float px = CriaturaRender.HALO_OJOS[i][0] * w;
            float py = CriaturaRender.HALO_OJOS[i][1] * h;
            float esc = CriaturaRender.HALO_OJOS[i][2];
            if (esc <= 0f) continue;
            float r = h * (0.05f + 6.0f * esc);
            Pincel.halo(px, py, r * 2.2f, 0.35f, 1f, 0.15f, 0.18f * pulso * apar);
            Pincel.halo(px, py, r, 0.80f, 1f, 0.35f, 0.40f * pulso * apar);
        }
    }

    // ------------------------------------------------------------------ grieta
    static void geometria(int w, int h, float cx, float cy, float crack, float open) {
        float Lw = w * 0.56f * crack;
        float H = h * 0.43f * open;
        for (int i = 0; i <= COL; i++) {
            float u = i / (float) COL;
            CX[i] = cx - Lw + 2f * Lw * u;
            float base = cy + (R1[i] * 0.035f + sin(u * 6.2832f) * 0.02f) * h * crack;
            float shape = (float) Math.pow(Math.sin(Math.PI * u), 0.75);
            float hh = H * shape;
            TOP[i] = base - hh * (1f + 0.26f * R2[i]);
            BOT[i] = base + hh * (1f + 0.26f * R3[i]);
        }
    }

    static void relleno(float t, float open) {
        float p = 0.8f + 0.2f * sin(t * 6f);
        for (int i = 0; i < COL; i++) {
            float m0 = (TOP[i] + BOT[i]) * 0.5f;
            float m1 = (TOP[i + 1] + BOT[i + 1]) * 0.5f;
            // arriba -> centro
            Pincel.vtx(CX[i], TOP[i], 0.02f, 0.16f, 0.04f, 0.97f);
            Pincel.vtx(CX[i + 1], TOP[i + 1], 0.02f, 0.16f, 0.04f, 0.97f);
            Pincel.vtx(CX[i + 1], m1, 0.25f * p, 0.9f * p, 0.35f * p, 0.97f);
            Pincel.vtx(CX[i], m0, 0.25f * p, 0.9f * p, 0.35f * p, 0.97f);
            // centro -> abajo
            Pincel.vtx(CX[i], m0, 0.25f * p, 0.9f * p, 0.35f * p, 0.97f);
            Pincel.vtx(CX[i + 1], m1, 0.25f * p, 0.9f * p, 0.35f * p, 0.97f);
            Pincel.vtx(CX[i + 1], BOT[i + 1], 0.02f, 0.16f, 0.04f, 0.97f);
            Pincel.vtx(CX[i], BOT[i], 0.02f, 0.16f, 0.04f, 0.97f);
        }
    }

    static void contorno(float t, int w, int h, float crack) {
        float[] ancho = {13f, 6f, 2.4f};
        float[][] col = {
            {0.10f, 1.00f, 0.20f, 0.10f},
            {0.20f, 1.00f, 0.35f, 0.28f},
            {0.75f, 1.00f, 0.80f, 0.95f}
        };
        for (int p = 0; p < 3; p++) {
            float wd = ancho[p] * (1f + 0.18f * sin(t * 9f + p));
            float[] c = col[p];
            for (int i = 0; i < COL; i++) {
                Pincel.seg(CX[i], TOP[i], CX[i + 1], TOP[i + 1], wd, c[0], c[1], c[2], c[3]);
                Pincel.seg(CX[i], BOT[i], CX[i + 1], BOT[i + 1], wd, c[0], c[1], c[2], c[3]);
            }
        }
        // fracturas secundarias que salen de la grieta
        if (crack > 0.2f) {
            Random r = new Random(5L);
            for (int b = 0; b < 8; b++) {
                int i = 3 + r.nextInt(COL - 5);
                float y0 = (TOP[i] + BOT[i]) * 0.5f;
                float dir = (b % 2 == 0) ? -1f : 1f;
                float len = h * (0.10f + r.nextFloat() * 0.16f) * crack;
                float x1 = CX[i] + (r.nextFloat() * 2f - 1f) * len * 0.6f;
                float y1 = y0 + dir * len;
                bolt(CX[i], y0, x1, y1, len * 0.10f, 100L + b, 1, 1.0f, 0.8f * crack);
            }
        }
    }

    // ------------------------------------------------------------------ rayos
    private static void rayos(EventoCliente.Activo e, float t, int w, int h, float yH) {
        for (EventoCliente.Rayo r : e.rayos) {
            float dt = t - r.inicio;
            if (dt < 0f || dt > 0.55f) continue;
            float al = dt < 0.12f ? 1f : (0.6f + 0.4f * sin(dt * 80f)) * (1f - (dt - 0.12f) / 0.43f);
            if (al <= 0.02f) continue;
            Random rnd = new Random(r.semilla);
            float x0 = w * r.x;
            float x1 = x0 + (rnd.nextFloat() - 0.5f) * 0.25f * w;
            float yFin = clamp(yH, h * 0.35f, h * 0.85f);
            bolt(x0, -5f, x1, yFin, 0.10f * yFin, r.semilla + (long) (dt * 18f), 0, 1.6f, al);
        }
    }

    /** Rayo con desplazamiento del punto medio y ramas. Se dibuja aditivo (3 capas). */
    private static void bolt(float x0, float y0, float x1, float y1, float disp,
                             long semilla, int prof, float grosor, float alfa) {
        boltRec(x0, y0, x1, y1, disp, new Random(semilla), prof, grosor, alfa);
    }

    private static void boltRec(float x0, float y0, float x1, float y1, float disp,
                                Random r, int prof, float grosor, float alfa) {
        float dx = x1 - x0;
        float dy = y1 - y0;
        float len = (float) Math.sqrt(dx * dx + dy * dy);
        if (len < 6f) return;
        float nx = -dy / len;
        float ny = dx / len;
        int pts = 33;
        float[] xs = new float[pts];
        float[] ys = new float[pts];
        xs[0] = x0;
        ys[0] = y0;
        xs[pts - 1] = x1;
        ys[pts - 1] = y1;
        int nivel = 0;
        for (int paso = (pts - 1) / 2; paso >= 1; paso /= 2, nivel++) {
            float amp = disp / (1 << nivel);
            for (int i = paso; i < pts - 1; i += 2 * paso) {
                float off = (r.nextFloat() * 2f - 1f) * amp;
                xs[i] = (xs[i - paso] + xs[i + paso]) * 0.5f + nx * off;
                ys[i] = (ys[i - paso] + ys[i + paso]) * 0.5f + ny * off;
            }
        }
        for (int i = 0; i < pts - 1; i++) {
            Pincel.seg(xs[i], ys[i], xs[i + 1], ys[i + 1], grosor * 7f, 0.15f, 1f, 0.30f, alfa * 0.12f);
            Pincel.seg(xs[i], ys[i], xs[i + 1], ys[i + 1], grosor * 3f, 0.30f, 1f, 0.45f, alfa * 0.35f);
            Pincel.seg(xs[i], ys[i], xs[i + 1], ys[i + 1], grosor * 1.2f, 0.90f, 1f, 0.90f, alfa);
        }
        if (prof < 2) {
            for (int i = 4; i < pts - 4; i++) {
                if (r.nextFloat() < 0.07f) {
                    float bx = xs[i] + (r.nextFloat() * 2f - 1f) * 0.25f * len;
                    float by = ys[i] + (0.12f + 0.2f * r.nextFloat()) * len;
                    boltRec(xs[i], ys[i], bx, by, disp * 0.5f, r, prof + 1, grosor * 0.6f, alfa * 0.7f);
                }
            }
        }
    }

    // ------------------------------------------------------------------ destellos / vineta
    private static void destellos(EventoCliente.Activo e, float t, int w, int h) {
        for (EventoCliente.Rayo r : e.rayos) {
            float dt = t - r.inicio;
            if (dt < 0f || dt > 0.8f) continue;
            float a = 0.28f * (float) Math.exp(-dt * 9f);
            if (dt > 0.17f && dt < 0.30f) a += 0.12f;
            Pincel.rect(0, 0, w, h, 0.6f, 1f, 0.7f, a);
        }
    }

    private static void vineta(int w, int h, float sky) {
        float a = 0.65f * sky;
        float fh = 0.22f * h;
        float fw = 0.20f * w;
        // arriba
        Pincel.vtx(0, 0, 0f, 0.04f, 0f, a);
        Pincel.vtx(w, 0, 0f, 0.04f, 0f, a);
        Pincel.vtx(w, fh, 0f, 0.04f, 0f, 0f);
        Pincel.vtx(0, fh, 0f, 0.04f, 0f, 0f);
        // abajo
        Pincel.vtx(0, h - fh, 0f, 0.04f, 0f, 0f);
        Pincel.vtx(w, h - fh, 0f, 0.04f, 0f, 0f);
        Pincel.vtx(w, h, 0f, 0.04f, 0f, a);
        Pincel.vtx(0, h, 0f, 0.04f, 0f, a);
        // izquierda
        Pincel.vtx(0, 0, 0f, 0.04f, 0f, a);
        Pincel.vtx(fw, 0, 0f, 0.04f, 0f, 0f);
        Pincel.vtx(fw, h, 0f, 0.04f, 0f, 0f);
        Pincel.vtx(0, h, 0f, 0.04f, 0f, a);
        // derecha
        Pincel.vtx(w - fw, 0, 0f, 0.04f, 0f, 0f);
        Pincel.vtx(w, 0, 0f, 0.04f, 0f, a);
        Pincel.vtx(w, h, 0f, 0.04f, 0f, a);
        Pincel.vtx(w - fw, h, 0f, 0.04f, 0f, 0f);
    }

    // ------------------------------------------------------------------ subtitulos
    static void subtitulos(GuiGraphics g, Minecraft mc, Dialogo d, float t, int w, int h, String quien, int rgb, ChatFormatting fmt) {
        float ts = t - d.inicioVoz();
        List<Dialogo.Subtitulo> lista = d.subtitulos();
        Dialogo.Subtitulo act = null;
        float lim = 0f;
        for (int i = 0; i < lista.size(); i++) {
            Dialogo.Subtitulo s = lista.get(i);
            float fin = s.fin() + (i == lista.size() - 1 ? 1.0f : 0.6f);
            if (i + 1 < lista.size()) fin = Math.min(fin, lista.get(i + 1).inicio());
            if (ts >= s.inicio() - 0.05f && ts < fin) {
                act = s;
                lim = fin;
                break;
            }
        }
        if (act == null) return;

        float aIn = clamp((ts - (act.inicio() - 0.05f)) / 0.15f, 0f, 1f);
        float aOut = clamp((lim - ts) / 0.20f, 0f, 1f);
        float al = Math.min(aIn, aOut);

        Font font = mc.font;
        int maxW = Math.min(w - 40, 330);
        List<FormattedCharSequence> lineas = font.split(Component.literal(act.texto()), maxW);
        Component etiqueta = Component.literal(quien).withStyle(fmt, ChatFormatting.BOLD);

        int anchoTexto = font.width(etiqueta);
        for (FormattedCharSequence l : lineas) anchoTexto = Math.max(anchoTexto, font.width(l));
        int boxW = anchoTexto + 16;
        int boxH = (lineas.size() + 1) * 10 + 10;
        int x0 = (w - boxW) / 2;
        int x1 = x0 + boxW;
        int y1 = h - 72;
        int y0 = y1 - boxH;

        int fondo = ((int) (al * 170f)) << 24;
        int borde = (((int) (al * 150f)) << 24) | (rgb & 0xFFFFFF);
        g.fill(x0, y0, x1, y1, fondo);
        g.fill(x0, y0, x1, y0 + 1, borde);
        g.fill(x0, y1 - 1, x1, y1, borde);
        g.fill(x0, y0, x0 + 1, y1, borde);
        g.fill(x1 - 1, y0, x1, y1, borde);

        int ca = Math.max(5, (int) (al * 255f)) << 24;
        g.drawString(font, etiqueta, x0 + 8, y0 + 5, (rgb & 0xFFFFFF) | ca, true);
        for (int i = 0; i < lineas.size(); i++) {
            FormattedCharSequence l = lineas.get(i);
            g.drawString(font, l, (w - font.width(l)) / 2, y0 + 15 + i * 10, 0xFFFFFF | ca, true);
        }
    }

    // ------------------------------------------------------------------ rompercielo / desertora: lo que va en la pantalla
    private static final ResourceLocation TEX_FLASHBACK = new ResourceLocation(CientificoMod.MOD_ID, "textures/gui/flashback.png");

    private static void renderOtros(GuiGraphics g, EventoCliente.Activo e, Minecraft mc) {
        Dialogo d = e.dialogo;
        float t = e.tiempo();
        int w = g.guiWidth();
        int h = g.guiHeight();
        boolean buena = e.tipo == Dialogo.Tipo.DESERTORA;
        boolean dentro = e.dentro();
        e.actualizarVoz();

        Matrix4f m = g.pose().last().pose();
        RenderSystem.disableDepthTest();
        RenderSystem.disableCull();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        Pincel.inicio(m);
        if (buena) {
            // viñeta azul muy suave (calma) solo dentro de la cupula
            if (dentro) vinetaColor(w, h, 0.25f * e.azul(), 0.35f, 0.65f, 1.0f);
        } else {
            destellos(e, t, w, h);
            vineta(w, h, e.verde());
        }
        Pincel.fin();

        // recuerdo (flashback)
        float fa = e.flashbackAlpha();
        if (fa > 0.003f) flashback(m, w, h, fa, e.flashbackProgreso(), t);

        RenderSystem.setShaderColor(1f, 1f, 1f, 1f);
        RenderSystem.enableCull();
        RenderSystem.enableDepthTest();

        if (!buena) subtitulos(g, mc, d, t, w, h, "Científico", Chat.ROJO, ChatFormatting.RED);
        else if (dentro) {
            // hasta que dice "me presento" es solo "la voz azul"
            boolean presentada = d.revelaNombre() >= 0f && (t - d.inicioVoz()) >= d.revelaNombre();
            subtitulos(g, mc, d, t, w, h, presentada ? "Científica Desertora" : "Voz azul", Chat.AZUL, ChatFormatting.AQUA);
        }
    }

    /** Viñeta de un color (4 bordes con degradado). */
    static void vinetaColor(int w, int h, float a, float r, float g, float b) {
        float gx = w * 0.22f, gy = h * 0.22f;
        Pincel.vtx(0, 0, r, g, b, a);
        Pincel.vtx(w, 0, r, g, b, a);
        Pincel.vtx(w - gx, gy, r, g, b, 0f);
        Pincel.vtx(gx, gy, r, g, b, 0f);
        Pincel.vtx(gx, h - gy, r, g, b, 0f);
        Pincel.vtx(w - gx, h - gy, r, g, b, 0f);
        Pincel.vtx(w, h, r, g, b, a);
        Pincel.vtx(0, h, r, g, b, a);
        Pincel.vtx(0, 0, r, g, b, a);
        Pincel.vtx(gx, gy, r, g, b, 0f);
        Pincel.vtx(gx, h - gy, r, g, b, 0f);
        Pincel.vtx(0, h, r, g, b, a);
        Pincel.vtx(w, 0, r, g, b, a);
        Pincel.vtx(w, h, r, g, b, a);
        Pincel.vtx(w - gx, h - gy, r, g, b, 0f);
        Pincel.vtx(w - gx, gy, r, g, b, 0f);
    }

    /** La imagen del recuerdo: sepia, con zoom lento, parpadeo de proyector, destello blanco al entrar y viñeta. */
    private static void flashback(Matrix4f m, int w, int h, float alfa, float prog, float t) {
        float zoom = 1.0f + 0.07f * prog;                     // lento acercamiento
        float jx = (float) Math.sin(t * 31.0) * 0.8f, jy = (float) Math.sin(t * 23.0 + 1.0) * 0.6f;     // temblor de proyector
        float parp = 0.92f + 0.08f * (float) Math.sin(t * 47.0);
        float iw = w * zoom, ih = h * zoom;
        float x0 = (w - iw) / 2f + jx, y0 = (h - ih) / 2f + jy;
        Pincel.inicio(m);
        Pincel.rect(0, 0, w, h, 0.03f, 0.02f, 0.01f, 0.88f * alfa);          // fondo oscuro tras la imagen
        Pincel.fin();
        Pincel.inicioTex(m, TEX_FLASHBACK);
        Pincel.vtxTex(x0, y0, 0f, 0f, 1f, 1f, 1f, alfa * parp);
        Pincel.vtxTex(x0 + iw, y0, 1f, 0f, 1f, 1f, 1f, alfa * parp);
        Pincel.vtxTex(x0 + iw, y0 + ih, 1f, 1f, 1f, 1f, 1f, alfa * parp);
        Pincel.vtxTex(x0, y0 + ih, 0f, 1f, 1f, 1f, 1f, alfa * parp);
        Pincel.fin();
        Pincel.inicio(m);
        vinetaColor(w, h, 0.85f * alfa, 0.05f, 0.03f, 0.01f);
        // destello calido al aparecer
        float flash = (1f - ramp(prog, 0f, 0.12f)) * alfa;
        if (flash > 0.01f) Pincel.rect(0, 0, w, h, 1f, 0.93f, 0.8f, 0.6f * flash);
        // barras de "pelicula" arriba y abajo
        Pincel.rect(0, 0, w, h * 0.07f, 0f, 0f, 0f, 0.85f * alfa);
        Pincel.rect(0, h * 0.93f, w, h, 0f, 0f, 0f, 0.85f * alfa);
        Pincel.fin();
    }
}
