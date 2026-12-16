package net.cientifico.client;

import net.cientifico.CientificoMod;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.FogRenderer;
import net.minecraft.world.level.material.FogType;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Eventos del bus principal de Forge (solo cliente): reloj, cielo, camara y niebla. */
@Mod.EventBusSubscriber(modid = CientificoMod.MOD_ID, value = Dist.CLIENT)
public final class ClienteForgeBus {
    private ClienteForgeBus() {}

    @SubscribeEvent
    public static void alTick(TickEvent.ClientTickEvent evento) {
        if (evento.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        EventoCliente.tick(mc);
        CieloEstado.tick(mc);
        ClienteAcciones.tick(mc);
    }

    @SubscribeEvent
    public static void alDesconectar(ClientPlayerNetworkEvent.LoggingOut evento) {
        EventoCliente.detener();
    }

    /** Cielo en espiral: justo despues del cielo de vanilla. */
    @SubscribeEvent
    public static void alRenderizarMundo(RenderLevelStageEvent evento) {
        if (evento.getStage() == RenderLevelStageEvent.Stage.AFTER_SKY) {
            CieloRender.dibujar(evento.getPoseStack());
            MundoRender.alCielo(evento.getPoseStack(), evento.getCamera().getPosition());
        } else if (evento.getStage() == RenderLevelStageEvent.Stage.AFTER_PARTICLES) {
            MundoRender.alParticulas(evento.getPoseStack(), evento.getCamera().getPosition());
        }
    }

    /** Sacudida de camara: constante y suave, y fuerte con rayos, rugidos y zarpazos. */
    @SubscribeEvent
    public static void alCamara(ViewportEvent.ComputeCameraAngles evento) {
        EventoCliente.Activo a = EventoCliente.actual();
        if (a == null) return;
        float s = a.sacudida() * Math.min(1f, a.verde() * 1.5f);
        if (s <= 0.001f) return;
        float t = a.tiempo();
        evento.setPitch(evento.getPitch() + s * 1.1f * (float) (Math.sin(t * 37.0) + 0.5 * Math.sin(t * 91.0)));
        evento.setYaw(evento.getYaw() + s * 0.9f * (float) (Math.sin(t * 29.0 + 1.0) + 0.5 * Math.sin(t * 77.0)));
        evento.setRoll(evento.getRoll() + s * 1.6f * (float) Math.sin(t * 23.0 + 2.0));
    }

    /** El horizonte se tiñe de verde oscuro (tormenta) y/o de celeste (calma). */
    @SubscribeEvent
    public static void alColorNiebla(ViewportEvent.ComputeFogColor evento) {
        CieloEstado.actualizar();
        float div = CieloEstado.division();
        float kv = CieloEstado.verde() * 0.92f * (1f - 0.45f * div);
        float ka = CieloEstado.azul() * 0.85f * (1f - 0.45f * div);
        EventoCliente.Activo a = EventoCliente.actual();
        float f = a != null ? a.flash() : CieloEstado.flashGuerra();
        float r = evento.getRed(), g = evento.getGreen(), b = evento.getBlue();
        r = lerp(r, 0.03f + 0.25f * f, kv);
        g = lerp(g, 0.14f + 0.35f * f, kv);
        b = lerp(b, 0.05f + 0.25f * f, kv);
        r = lerp(r, 0.62f, ka);
        g = lerp(g, 0.80f, ka);
        b = lerp(b, 1.00f, ka);
        evento.setRed(r);
        evento.setGreen(g);
        evento.setBlue(b);
    }

    /** Niebla densa verde: la visibilidad se cierra. El cielo azul solo la aleja un poco (aire limpio). */
    @SubscribeEvent
    public static void alNiebla(ViewportEvent.RenderFog evento) {
        if (evento.getType() != FogType.NONE) return;
        if (evento.getMode() != FogRenderer.FogMode.FOG_TERRAIN) return;
        float kv = CieloEstado.verde() * (1f - 0.5f * CieloEstado.division());
        if (kv < 0.01f) return;
        evento.setNearPlaneDistance(lerp(evento.getNearPlaneDistance(), 0f, kv));
        evento.setFarPlaneDistance(lerp(evento.getFarPlaneDistance(), 70f, kv));
        evento.setCanceled(true);       // sin cancelar, Forge ignora los cambios
    }

    private static float lerp(float a, float b, float k) {
        return a + (b - a) * k;
    }
}
