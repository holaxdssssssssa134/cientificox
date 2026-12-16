package net.cientifico;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.PacketDistributor;

/** Comandos para jugadores (sin OP): /mision ... y /votar. */
@Mod.EventBusSubscriber(modid = CientificoMod.MOD_ID)
public final class ComandoMision {
    private ComandoMision() {}

    @SubscribeEvent
    public static void alRegistrar(RegisterCommandsEvent evento) {
        CommandDispatcher<CommandSourceStack> d = evento.getDispatcher();
        d.register(Commands.literal("mision")
            .then(Commands.literal("lista").executes(c -> jugador(c, ComandoMision::lista)))
            .then(Commands.literal("estado").executes(c -> jugador(c, Misiones::estado)))
            .then(Commands.literal("abandonar").executes(c -> jugador(c, Misiones::abandonar)))
            .then(Commands.literal("aceptar")
                .then(Commands.argument("id", StringArgumentType.word())
                    .suggests((ctx, b) -> SharedSuggestionProvider.suggest(Misiones.ids(), b))
                    .executes(c -> {
                        String id = StringArgumentType.getString(c, "id");
                        return jugador(c, p -> Misiones.aceptar(p, id));
                    })))
            .then(Commands.literal("dar")
                .requires(s -> s.hasPermission(2))
                .then(Commands.argument("jugadores", EntityArgument.players())
                    .then(Commands.argument("id", StringArgumentType.word())
                        .suggests((ctx, b) -> SharedSuggestionProvider.suggest(Misiones.ids(), b))
                        .executes(c -> {
                            String id = StringArgumentType.getString(c, "id");
                            int n = 0;
                            for (ServerPlayer p : EntityArgument.getPlayers(c, "jugadores")) {
                                Misiones.aceptar(p, id);
                                n++;
                            }
                            return n;
                        })))));
        d.register(Commands.literal("votar").executes(c -> jugador(c, p -> {
            if (!ServidorEventos.votacionActiva()) {
                p.sendSystemMessage(Component.literal("No hay ninguna votacion abierta."));
            } else {
                Red.CANAL.send(PacketDistributor.PLAYER.with(() -> p), new MensajeCliente(MensajeCliente.VOTACION_ABRIR, "", 0, 0, 0, 0f, 1f));
            }
        })));
    }

    private interface Accion {
        void hacer(ServerPlayer p);
    }

    private static int jugador(com.mojang.brigadier.context.CommandContext<CommandSourceStack> c, Accion a) throws CommandSyntaxException {
        ServerPlayer p = c.getSource().getPlayerOrException();
        a.hacer(p);
        return 1;
    }

    private static void lista(ServerPlayer p) {
        String b = Misiones.bando(p);
        if (b.isEmpty()) p.sendSystemMessage(Component.literal("Aun no elegiste tu camino. Espera a la votacion (o usa /votar)."));
        else Misiones.ofrecer(p, b.equals("malo") ? Misiones.Bando.MALO : Misiones.Bando.BUENO);
    }
}
