package net.cientifico;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

/** Servidor -> cliente: estado de la mision activa (para el contador de la pantalla). activa=false la oculta. */
public final class MensajeMision {
    public final boolean activa;
    public final String id;
    public final int progreso, meta, segundos;

    public MensajeMision(boolean activa, String id, int progreso, int meta, int segundos) {
        this.activa = activa;
        this.id = id;
        this.progreso = progreso;
        this.meta = meta;
        this.segundos = segundos;
    }

    public static void codificar(MensajeMision m, FriendlyByteBuf buf) {
        buf.writeBoolean(m.activa);
        buf.writeUtf(m.id, 64);
        buf.writeInt(m.progreso);
        buf.writeInt(m.meta);
        buf.writeInt(m.segundos);
    }

    public static MensajeMision decodificar(FriendlyByteBuf buf) {
        boolean a = buf.readBoolean();
        String id = buf.readUtf(64);
        int p = buf.readInt();
        int m = buf.readInt();
        int s = buf.readInt();
        return new MensajeMision(a, id, p, m, s);
    }

    public static void manejar(MensajeMision m, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() ->
            DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> net.cientifico.client.ClienteAcciones.mision(m)));
        ctx.get().setPacketHandled(true);
    }
}
