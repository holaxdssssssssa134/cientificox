package net.cientifico;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.monster.ZombieVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingConversionEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerSleepInBedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.server.ServerLifecycleHooks;

/** Logica del lado servidor: cupula de la desertora, votacion, cielo, zombies reforzados y misiones. */
@Mod.EventBusSubscriber(modid = CientificoMod.MOD_ID)
public final class ServidorEventos {
    private ServidorEventos() {}

    // ------------------------------------------------------------------ tareas programadas
    private static final class Tarea {
        final long tick;
        final Runnable r;

        Tarea(long tick, Runnable r) {
            this.tick = tick;
            this.r = r;
        }
    }

    private static final List<Tarea> TAREAS = new ArrayList<>();

    public static void despues(MinecraftServer s, float segundos, Runnable r) {
        TAREAS.add(new Tarea(s.getTickCount() + (long) (segundos * 20), r));
    }

    // ------------------------------------------------------------------ cupula de la desertora
    private static final class Cupula {
        final ResourceKey<Level> dim;
        final Vec3 centro;
        final long inicio, fin;
        final Set<UUID> congelados = new HashSet<>();

        Cupula(ResourceKey<Level> dim, Vec3 centro, long inicio, long fin) {
            this.dim = dim;
            this.centro = centro;
            this.inicio = inicio;
            this.fin = fin;
        }
    }

    private static Cupula cupula;
    private static boolean votacionActiva;

    public static void enviarATodos(MensajeCliente m) {
        Red.CANAL.send(PacketDistributor.ALL.noArg(), m);
    }

    public static void detenerTodo(MinecraftServer s) {
        terminarCupula(s);
        enviarATodos(new MensajeCliente(MensajeCliente.DETENER, ""));
    }

    public static void rompercielo(MinecraftServer s, Dialogo d) {
        terminarCupula(s);
        enviarATodos(new MensajeCliente(MensajeCliente.ROMPERCIELO, d.nombre()));
        // "a partir de ahora los zombies quitan un 67% mas de daño": se aplica cuando lo dice
        despues(s, d.inicioVoz() + 17.0f, () -> {
            EstadoMundo.get(s).poner(true);
            s.getPlayerList().broadcastSystemMessage(Chat.malo("A partir de ahora los zombies hacen un 67% mas de dano."), false);
        });
    }

    public static void desertora(MinecraftServer s, ServerLevel nivel, Vec3 centro, float yaw, Dialogo d) {
        terminarCupula(s);
        long t = s.getTickCount();
        cupula = new Cupula(nivel.dimension(), centro, t, t + (long) (d.total() * 20));
        enviarATodos(new MensajeCliente(MensajeCliente.DESERTORA, d.nombre(), centro.x, centro.y, centro.z, yaw, 0f));
    }


    private static void congelar(ServerPlayer p, int ticks) {
        p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, ticks, 255, false, false, false));
        p.addEffect(new MobEffectInstance(MobEffects.JUMP, ticks, 128, false, false, false));
        p.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, ticks, 255, false, false, false));
        p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, ticks, 5, false, false, false));
    }

    private static void descongelar(ServerPlayer p) {
        p.removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
        p.removeEffect(MobEffects.JUMP);
        p.removeEffect(MobEffects.DIG_SLOWDOWN);
        p.removeEffect(MobEffects.DAMAGE_RESISTANCE);
    }

    public static void terminarCupula(MinecraftServer s) {
        if (cupula == null) return;
        for (UUID id : cupula.congelados) {
            ServerPlayer p = s.getPlayerList().getPlayer(id);
            if (p != null) descongelar(p);
        }
        cupula = null;
    }

    private static void tickCupula(MinecraftServer s) {
        Cupula c = cupula;
        if (c == null) return;
        long ahora = s.getTickCount();
        if (ahora >= c.fin) {
            terminarCupula(s);
            return;
        }
        if (ahora - c.inicio < 6 * 20 || ahora % 10 != 0) return;      // a los 6 s el cielo ya es azul: se congela
        ServerLevel nivel = s.getLevel(c.dim);
        if (nivel == null) return;
        double r = Constantes.RADIO_CUPULA;
        int resto = (int) (c.fin - ahora) + 20;
        for (ServerPlayer p : nivel.players()) {
            double dx = p.getX() - c.centro.x, dz = p.getZ() - c.centro.z, dy = p.getY() - c.centro.y;
            boolean dentro = dx * dx + dz * dz <= r * r && dy > -4 && dy < r + 2;
            if (dentro) {
                if (c.congelados.add(p.getUUID()) || ahora % 40 == 0) congelar(p, resto);
            }
        }
        // fuera todo lo peligroso dentro de la cupula (y un poco mas alla)
        AABB caja = new AABB(c.centro.x - r - 4, c.centro.y - 6, c.centro.z - r - 4, c.centro.x + r + 4, c.centro.y + r + 6, c.centro.z + r + 4);
        for (Mob m : nivel.getEntitiesOfClass(Mob.class, caja, e -> e instanceof Enemy)) {
            nivel.sendParticles(ParticleTypes.END_ROD, m.getX(), m.getY() + 1.0, m.getZ(), 12, 0.3, 0.5, 0.3, 0.05);
            m.discard();
        }
    }

    // ------------------------------------------------------------------ cielo
    public static void cielo(MinecraftServer s, String modo, boolean iniciar) {
        EstadoMundo e = EstadoMundo.get(s);
        e.ponerCielo(iniciar ? modo : "");
        enviarATodos(new MensajeCliente(MensajeCliente.CIELO, modo, 0, 0, 0, 0f, iniciar ? 1f : 0f));
    }

    // ------------------------------------------------------------------ votacion
    public static void votacion(MinecraftServer s, boolean abrir) {
        votacionActiva = abrir;
        enviarATodos(new MensajeCliente(abrir ? MensajeCliente.VOTACION_ABRIR : MensajeCliente.VOTACION_CERRAR, ""));
    }

    public static boolean votacionActiva() {
        return votacionActiva;
    }

    /** Un jugador pulso un boton: 0 = el cientifico malo, 1 = la desertora. */
    public static void votar(ServerPlayer p, byte opcion) {
        boolean malo = opcion == 0;
        Misiones.ponerBando(p, malo ? "malo" : "bueno");
        Red.CANAL.send(PacketDistributor.PLAYER.with(() -> p),
            new MensajeCliente(MensajeCliente.LINEA_VOTO, malo ? "malo" : "bueno"));
        if (malo) p.sendSystemMessage(Chat.malo("Despues de tanto, al fin eliges el camino correcto."));
        else p.sendSystemMessage(Chat.bueno("Ayudame a acabar con el bucle de los servidores y los infectados. Nos sacrificaremos, pero valdra la pena por los demas."));
        MinecraftServer s = p.server;
        despues(s, 4.0f, () -> Misiones.ofrecer(p, malo ? Misiones.Bando.MALO : Misiones.Bando.BUENO));
    }

    // ------------------------------------------------------------------ eventos de Forge
    @SubscribeEvent
    public static void alTick(TickEvent.ServerTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        MinecraftServer s = e.getServer();
        long t = s.getTickCount();
        if (!TAREAS.isEmpty()) {
            List<Runnable> listas = new ArrayList<>();
            for (Iterator<Tarea> it = TAREAS.iterator(); it.hasNext();) {
                Tarea x = it.next();
                if (x.tick <= t) {
                    listas.add(x.r);
                    it.remove();
                }
            }
            for (Runnable r : listas) r.run();
        }
        tickCupula(s);
        if (t % 20 == 0) {
            for (ServerPlayer p : s.getPlayerList().getPlayers()) Misiones.cadaSegundo(p);
        }
    }

    @SubscribeEvent
    public static void alMorir(LivingDeathEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) Misiones.alMorir(p);
        Entity causa = e.getSource().getEntity();
        if (causa instanceof ServerPlayer asesino) Misiones.alMatar(asesino, e.getEntity());
    }

    @SubscribeEvent
    public static void alConvertir(LivingConversionEvent.Post e) {
        if (!(e.getEntity() instanceof ZombieVillager zv)) return;
        CompoundTag t = new CompoundTag();
        zv.saveWithoutId(t);
        if (t.hasUUID("ConversionPlayer") && zv.level() instanceof ServerLevel nivel) {
            ServerPlayer p = nivel.getServer().getPlayerList().getPlayer(t.getUUID("ConversionPlayer"));
            if (p != null) Misiones.alCurar(p);
        }
    }

    @SubscribeEvent
    public static void alHerir(LivingHurtEvent e) {
        if (!(e.getEntity() instanceof Player) || !(e.getSource().getEntity() instanceof Zombie)) return;
        MinecraftServer s = ServerLifecycleHooks.getCurrentServer();
        if (s != null && EstadoMundo.get(s).zombiesFuertes) e.setAmount(e.getAmount() * 1.67f);
    }

    @SubscribeEvent
    public static void alDormir(PlayerSleepInBedEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) Misiones.alDormir(p);
    }

    @SubscribeEvent
    public static void alEntrar(PlayerEvent.PlayerLoggedInEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer p)) return;
        Misiones.aplicarCorazones(p);
        Misiones.enviar(p);
        String c = EstadoMundo.get(p.server).cielo;
        if (!c.isEmpty()) {
            Red.CANAL.send(PacketDistributor.PLAYER.with(() -> p), new MensajeCliente(MensajeCliente.CIELO, c, 0, 0, 0, 0f, 1f));
        }
    }

    @SubscribeEvent
    public static void alReaparecer(PlayerEvent.PlayerRespawnEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) {
            Misiones.aplicarCorazones(p);
            Misiones.enviar(p);
        }
    }

    @SubscribeEvent
    public static void alClonar(PlayerEvent.Clone e) {
        if (e.getEntity() instanceof ServerPlayer p) Misiones.aplicarCorazones(p);
    }
}
