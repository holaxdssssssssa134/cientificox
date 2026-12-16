package net.cientifico;

import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;

/** Canal de red del mod. */
public final class Red {
    private static final String PROTOCOLO = "2";

    public static final SimpleChannel CANAL = NetworkRegistry.newSimpleChannel(
        new ResourceLocation(CientificoMod.MOD_ID, "evento"),
        () -> PROTOCOLO, PROTOCOLO::equals, PROTOCOLO::equals);

    private Red() {}

    public static void registrar() {
        CANAL.registerMessage(0, MensajeCliente.class,
            MensajeCliente::codificar, MensajeCliente::decodificar, MensajeCliente::manejar);
        CANAL.registerMessage(1, MensajeMision.class,
            MensajeMision::codificar, MensajeMision::decodificar, MensajeMision::manejar);
        CANAL.registerMessage(2, MensajeVoto.class,
            MensajeVoto::codificar, MensajeVoto::decodificar, MensajeVoto::manejar);
    }
}
