package net.cientifico;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

/** Cliente -> servidor: el jugador eligio un camino (0 = el cientifico malo, 1 = la desertora). */
public final class MensajeVoto {
    public final byte opcion;

    public MensajeVoto(byte opcion) {
        this.opcion = opcion;
    }

    public static void codificar(MensajeVoto m, FriendlyByteBuf buf) {
        buf.writeByte(m.opcion);
    }

    public static MensajeVoto decodificar(FriendlyByteBuf buf) {
        return new MensajeVoto(buf.readByte());
    }

    public static void manejar(MensajeVoto m, Supplier<NetworkEvent.Context> ctx) {
        ServerPlayer p = ctx.get().getSender();
        ctx.get().enqueueWork(() -> {
            if (p != null) ServidorEventos.votar(p, m.opcion);
        });
        ctx.get().setPacketHandled(true);
    }
}
