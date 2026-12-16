package net.cientifico;

import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

/**
 * Parte comun (servidor + cliente): registra sonidos, red y el comando
 * /evento cientifico <dialogo>   (NeoForge 1.20.1)
 */
@Mod(CientificoMod.MOD_ID)
public class CientificoMod {
    public static final String MOD_ID = "cientifico";

    public CientificoMod() {
        IEventBus bus = FMLJavaModLoadingContext.get().getModEventBus();
        ModSonidos.SONIDOS.register(bus);
        Dialogos.registrarTodos();
        Red.registrar();
    }
}
