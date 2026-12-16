package net.cientifico;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

/** Paquete servidor -> cliente: ordenes de eventos (ver las constantes ACCION_*). */
public final class MensajeCliente {
    public static final byte HOLOGRAMA = 0, DETENER = 1, ROMPERCIELO = 2, DESERTORA = 3, VOTACION_ABRIR = 4,
        VOTACION_CERRAR = 5, CIELO = 6, LINEA_VOTO = 7;

    public final byte accion;
    public final String texto;
    public final double x, y, z;
    public final float yaw;
    public final float a;

    public MensajeCliente(byte accion, String texto, double x, double y, double z, float yaw, float a) {
        this.accion = accion;
        this.texto = texto;
        this.x = x;
        this.y = y;
        this.z = z;
        this.yaw = yaw;
        this.a = a;
    }

    public MensajeCliente(byte accion, String texto) {
        this(accion, texto, 0, 0, 0, 0f, 0f);
    }

    public static void codificar(MensajeCliente m, FriendlyByteBuf buf) {
        buf.writeByte(m.accion);
        buf.writeUtf(m.texto, 64);
        buf.writeDouble(m.x);
        buf.writeDouble(m.y);
        buf.writeDouble(m.z);
        buf.writeFloat(m.yaw);
        buf.writeFloat(m.a);
    }

    public static MensajeCliente decodificar(FriendlyByteBuf buf) {
        byte acc = buf.readByte();
        String t = buf.readUtf(64);
        double x = buf.readDouble();
        double y = buf.readDouble();
        double z = buf.readDouble();
        float yaw = buf.readFloat();
        float a = buf.readFloat();
        return new MensajeCliente(acc, t, x, y, z, yaw, a);
    }

    public static void manejar(MensajeCliente m, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() ->
            DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> net.cientifico.client.ClienteAcciones.recibir(m)));
        ctx.get().setPacketHandled(true);
    }
}
