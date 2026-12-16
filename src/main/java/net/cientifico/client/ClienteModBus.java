package net.cientifico.client;

import net.cientifico.CientificoMod;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Eventos del bus del mod (solo cliente). */
@Mod.EventBusSubscriber(modid = CientificoMod.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class ClienteModBus {
    private ClienteModBus() {}

    @SubscribeEvent
    public static void registrarOverlays(RegisterGuiOverlaysEvent evento) {
        // el cielo y la grieta cubren el mundo, pero tu HUD (barra de objetos, vida) se sigue viendo encima
        evento.registerBelow(VanillaGuiOverlay.HOTBAR.id(), "cielo_tinte", (gui, g, pt, w, h) -> CieloHud.render(g));
        evento.registerBelow(VanillaGuiOverlay.HOTBAR.id(), "evento_cientifico", (gui, g, pt, w, h) -> EventoRender.render(g, pt));
        evento.registerAboveAll("mision_hud", (gui, g, pt, w, h) -> MisionHud.render(g));
        evento.registerAboveAll("linea_voto", (gui, g, pt, w, h) -> LineaVoto.render(g));
    }
}
