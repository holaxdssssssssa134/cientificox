package net.cientifico;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * /evento cielo [verde|azul|guerra] [iniciar|fin]     solo el cielo, sin animacion
 * /evento cientifico holograma <dialogo> | detener    el cientifico malo en una grieta de la pantalla
 * /evento cientifico rompercielo [iniciar|fin]        el cientifico malo abre el cielo con las manos
 * /evento cientifica desertora [iniciar|fin]          la cupula azul + corazon
 * /evento votacion [iniciar|fin]                      "Elige el futuro"
 * /evento zombies fuertes|normales                    +67% de dano de zombies
 * Requiere permiso de operador (nivel 2).
 */
@Mod.EventBusSubscriber(modid = CientificoMod.MOD_ID)
public final class ComandoEvento {
    private ComandoEvento() {}

    @SubscribeEvent
    public static void alRegistrar(RegisterCommandsEvent evento) {
        CommandDispatcher<CommandSourceStack> d = evento.getDispatcher();
        d.register(Commands.literal("evento")
            .requires(src -> src.hasPermission(2))
            .then(Commands.literal("cielo")
                .then(Commands.literal("iniciar").executes(c -> cielo(c, "verde", true)))
                .then(Commands.literal("fin").executes(c -> cielo(c, "fin", false)))
                .then(modoCielo("verde"))
                .then(modoCielo("azul"))
                .then(modoCielo("guerra")))
            .then(Commands.literal("cientifico")
                .then(Commands.literal("holograma")
                    .then(Commands.argument("dialogo", StringArgumentType.word())
                        .suggests((ctx, b) -> SharedSuggestionProvider.suggest(nombresHolograma(), b))
                        .executes(c -> holograma(c, StringArgumentType.getString(c, "dialogo")))))
                .then(Commands.literal("detener").executes(c -> detener(c)))
                .then(Commands.literal("rompercielo")
                    .executes(c -> rompercielo(c))
                    .then(Commands.literal("iniciar").executes(c -> rompercielo(c)))
                    .then(Commands.literal("fin").executes(c -> detener(c)))))
            .then(Commands.literal("cientifica")
                .then(Commands.literal("desertora")
                    .executes(c -> desertora(c))
                    .then(Commands.literal("iniciar").executes(c -> desertora(c)))
                    .then(Commands.literal("fin").executes(c -> detener(c)))))
            .then(Commands.literal("votacion")
                .executes(c -> votacion(c, true))
                .then(Commands.literal("iniciar").executes(c -> votacion(c, true)))
                .then(Commands.literal("fin").executes(c -> votacion(c, false))))
            .then(Commands.literal("zombies")
                .then(Commands.literal("fuertes").executes(c -> zombies(c, true)))
                .then(Commands.literal("normales").executes(c -> zombies(c, false)))));
    }

    private static LiteralArgumentBuilder<CommandSourceStack> modoCielo(String modo) {
        return Commands.literal(modo)
            .executes(c -> cielo(c, modo, true))
            .then(Commands.literal("iniciar").executes(c -> cielo(c, modo, true)))
            .then(Commands.literal("fin").executes(c -> cielo(c, modo, false)));
    }

    private static List<String> nombresHolograma() {
        List<String> r = new ArrayList<>();
        for (String n : Dialogos.nombres()) {
            if (Dialogos.get(n).tipo() == Dialogo.Tipo.HOLOGRAMA) r.add(n);
        }
        return r;
    }

    private static int ok(CommandContext<CommandSourceStack> c, String msg) {
        c.getSource().sendSuccess(() -> Component.literal(msg), true);
        return 1;
    }

    private static int cielo(CommandContext<CommandSourceStack> c, String modo, boolean iniciar) {
        MinecraftServer s = c.getSource().getServer();
        ServidorEventos.cielo(s, modo, iniciar);
        return ok(c, iniciar ? "Cielo '" + modo + "' iniciado." : "El cielo vuelve a la normalidad.");
    }

    private static int holograma(CommandContext<CommandSourceStack> c, String nombre) {
        Dialogo d = Dialogos.get(nombre);
        if (d == null || d.tipo() != Dialogo.Tipo.HOLOGRAMA) {
            c.getSource().sendFailure(Component.literal("No existe el holograma '" + nombre + "'. Disponibles: "
                + String.join(", ", nombresHolograma())));
            return 0;
        }
        ServidorEventos.terminarCupula(c.getSource().getServer());
        ServidorEventos.enviarATodos(new MensajeCliente(MensajeCliente.HOLOGRAMA, nombre));
        return ok(c, "Holograma '" + nombre + "' lanzado a " + c.getSource().getServer().getPlayerList().getPlayerCount() + " jugador(es).");
    }

    private static int rompercielo(CommandContext<CommandSourceStack> c) {
        ServidorEventos.rompercielo(c.getSource().getServer(), Dialogos.get("rompercielo"));
        return ok(c, "El cientifico esta rompiendo el cielo.");
    }

    private static int desertora(CommandContext<CommandSourceStack> c) {
        CommandSourceStack src = c.getSource();
        ServidorEventos.desertora(src.getServer(), src.getLevel(), src.getPosition(), src.getRotation().y, Dialogos.get("desertora"));
        return ok(c, "La Cientifica Desertora aparece en " + (int) src.getPosition().x + ", " + (int) src.getPosition().y + ", " + (int) src.getPosition().z + ".");
    }

    private static int detener(CommandContext<CommandSourceStack> c) {
        ServidorEventos.detenerTodo(c.getSource().getServer());
        return ok(c, "Evento detenido.");
    }

    private static int votacion(CommandContext<CommandSourceStack> c, boolean abrir) {
        ServidorEventos.votacion(c.getSource().getServer(), abrir);
        return ok(c, abrir ? "Votacion abierta: 'Elige el futuro'." : "Votacion cerrada.");
    }

    private static int zombies(CommandContext<CommandSourceStack> c, boolean fuertes) {
        EstadoMundo.get(c.getSource().getServer()).poner(fuertes);
        return ok(c, fuertes ? "Zombies reforzados (+67% de dano)." : "Zombies con dano normal.");
    }
}
