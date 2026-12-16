package net.cientifico;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.monster.ZombieVillager;
import net.minecraft.world.entity.player.Player;

/**
 * Misiones sin voz: el cientifico malo (ROJO) castiga con corazones permanentes; la desertora (AZUL) premia.
 * Todo se guarda en los datos persistentes del jugador, asi sobrevive a relogs y a la muerte.
 */
public final class Misiones {
    private Misiones() {}

    public enum Bando { MALO, BUENO }

    public enum Tipo { MATAR_ZOMBIES, MATAR_HOSTILES, MATAR_ZOMBI_ALDEANOS, CURAR_ZOMBIS, SOBREVIVIR_SIN_DORMIR,
        SOBREVIVIR_SIN_MATAR_ALDEANOS, VIAJAR }

    /**
     * @param medios  medios corazones (puntos de vida): negativo = penalizacion si fallas (malo),
     *                positivo = recompensa si cumples (bueno)
     */
    public record Def(String id, Bando bando, String titulo, String texto, Tipo tipo, int meta, int segundos, int medios) {}

    public static final List<Def> TODAS = List.of(
        // ---------------- el cientifico malo (rojo): si fallas, pierdes corazones PARA SIEMPRE
        new Def("malo_cosecha", Bando.MALO, "Cosecha", "Mata 100 zombies en 1 hora.", Tipo.MATAR_ZOMBIES, 100, 3600, -4),
        new Def("malo_sin_piedad", Bando.MALO, "Sin piedad", "Mata 40 monstruos hostiles en 45 minutos.", Tipo.MATAR_HOSTILES, 40, 2700, -2),
        new Def("malo_infeccion", Bando.MALO, "Infeccion", "Mata 20 aldeanos zombi en 50 minutos.", Tipo.MATAR_ZOMBI_ALDEANOS, 20, 3000, -4),
        new Def("malo_insomnio", Bando.MALO, "Sin descanso", "Sobrevive 40 minutos sin dormir ni morir.", Tipo.SOBREVIVIR_SIN_DORMIR, 0, 2400, -4),
        new Def("malo_marcha", Bando.MALO, "Marcha forzada", "Recorre 1500 bloques en 30 minutos.", Tipo.VIAJAR, 1500, 1800, -2),
        // ---------------- la desertora (azul): si cumples, ganas corazones PARA SIEMPRE
        new Def("buena_cura", Bando.BUENO, "Manos curativas", "Cura 15 aldeanos zombi en 2 horas. Te protegere la mente de el.", Tipo.CURAR_ZOMBIS, 15, 7200, 8),
        new Def("buena_refugio", Bando.BUENO, "Refugio", "Cura 5 aldeanos zombi en 45 minutos.", Tipo.CURAR_ZOMBIS, 5, 2700, 2),
        new Def("buena_guardian", Bando.BUENO, "Guardian", "Mata 60 zombies en 1 hora para proteger a los demas.", Tipo.MATAR_ZOMBIES, 60, 3600, 4),
        new Def("buena_paz", Bando.BUENO, "Paz interior", "Sobrevive 30 minutos sin matar a ningun aldeano.", Tipo.SOBREVIVIR_SIN_MATAR_ALDEANOS, 0, 1800, 2),
        new Def("buena_camino", Bando.BUENO, "Camino de luz", "Recorre 1000 bloques en 40 minutos.", Tipo.VIAJAR, 1000, 2400, 4)
    );

    private static final UUID MOD_CORAZONES = UUID.fromString("5b6f2c1e-7a3d-4c1f-9d55-0c1e70a7e001");
    private static final int MAX_MEDIOS = 20;
    private static final int MIN_MEDIOS = -16;

    public static Def buscar(String id) {
        for (Def d : TODAS) if (d.id().equals(id)) return d;
        return null;
    }

    public static List<String> ids() {
        List<String> r = new ArrayList<>();
        for (Def d : TODAS) r.add(d.id());
        return r;
    }

    // ------------------------------------------------------------------ datos persistentes
    private static CompoundTag datos(ServerPlayer p) {
        CompoundTag pd = p.getPersistentData();
        if (!pd.contains(Player.PERSISTED_NBT_TAG)) pd.put(Player.PERSISTED_NBT_TAG, new CompoundTag());
        return pd.getCompound(Player.PERSISTED_NBT_TAG);
    }

    private static long ahora(ServerPlayer p) {
        return p.server.overworld().getGameTime();
    }

    public static String bando(ServerPlayer p) {
        return datos(p).getString("ci_bando");
    }

    public static void ponerBando(ServerPlayer p, String b) {
        datos(p).putString("ci_bando", b);
    }

    public static Def activa(ServerPlayer p) {
        return buscar(datos(p).getString("ci_mid"));
    }

    // ------------------------------------------------------------------ corazones permanentes
    public static void sumarMedios(ServerPlayer p, int medios) {
        CompoundTag d = datos(p);
        int total = Math.max(MIN_MEDIOS, Math.min(MAX_MEDIOS, d.getInt("ci_medios") + medios));
        d.putInt("ci_medios", total);
        aplicarCorazones(p);
    }

    /** Vuelve a aplicar el modificador de vida maxima (al entrar, respawnear, etc.). */
    public static void aplicarCorazones(ServerPlayer p) {
        AttributeInstance a = p.getAttribute(Attributes.MAX_HEALTH);
        if (a == null) return;
        a.removeModifier(MOD_CORAZONES);
        int medios = datos(p).getInt("ci_medios");
        if (medios != 0) a.addPermanentModifier(new AttributeModifier(MOD_CORAZONES, "cientifico_corazones", medios, AttributeModifier.Operation.ADDITION));
        if (p.getHealth() > p.getMaxHealth()) p.setHealth(p.getMaxHealth());
    }

    // ------------------------------------------------------------------ flujo
    /** Muestra en el chat las misiones del bando (con botones clicables). */
    public static void ofrecer(ServerPlayer p, Bando bando) {
        boolean malo = bando == Bando.MALO;
        int rgb = malo ? Chat.ROJO : Chat.AZUL;
        p.sendSystemMessage(malo ? Chat.malo("Elegiste mi camino. Estas son mis pruebas:")
                                 : Chat.bueno("Gracias por confiar en mi. Estas son mis misiones:"));
        for (Def d : TODAS) {
            if (d.bando() != bando) continue;
            String premio = d.medios() < 0 ? "  Si fallas: pierdes " + (-d.medios() / 2.0) + " corazon(es) PARA SIEMPRE."
                                           : "  Recompensa: +" + (d.medios() / 2.0) + " corazon(es) permanentes.";
            p.sendSystemMessage(Chat.color(" - " + d.titulo() + ": " + d.texto() + premio + " ", rgb)
                .append(Chat.boton("[ACEPTAR]", "/mision aceptar " + d.id(), rgb)));
        }
    }

    public static void aceptar(ServerPlayer p, String id) {
        Def d = buscar(id);
        if (d == null) {
            p.sendSystemMessage(Component.literal("No existe esa mision."));
            return;
        }
        if (activa(p) != null) {
            p.sendSystemMessage(Component.literal("Ya tienes una mision activa. Usa /mision estado o /mision abandonar."));
            return;
        }
        CompoundTag c = datos(p);
        c.putString("ci_mid", d.id());
        c.putInt("ci_prog", 0);
        c.putLong("ci_fin", ahora(p) + d.segundos() * 20L);
        c.putDouble("ci_dist", 0);
        c.putDouble("ci_lx", p.getX());
        c.putDouble("ci_lz", p.getZ());
        boolean malo = d.bando() == Bando.MALO;
        p.sendSystemMessage(malo ? Chat.malo("Prueba aceptada: " + d.titulo() + ". Tienes " + d.segundos() / 60 + " minutos. No me falles.")
                                 : Chat.bueno("Mision aceptada: " + d.titulo() + ". Tienes " + d.segundos() / 60 + " minutos. Tu puedes."));
        enviar(p);
    }

    public static void abandonar(ServerPlayer p) {
        Def d = activa(p);
        if (d == null) {
            p.sendSystemMessage(Component.literal("No tienes ninguna mision activa."));
            return;
        }
        fallar(p, d, "Abandonaste la mision.");
    }

    public static void estado(ServerPlayer p) {
        Def d = activa(p);
        if (d == null) {
            p.sendSystemMessage(Component.literal("No tienes mision activa. Usa /mision lista."));
            return;
        }
        CompoundTag c = datos(p);
        int rest = (int) Math.max(0, (c.getLong("ci_fin") - ahora(p)) / 20);
        int rgb = d.bando() == Bando.MALO ? Chat.ROJO : Chat.AZUL;
        p.sendSystemMessage(Chat.color(d.titulo() + ": " + progresoTexto(d, c.getInt("ci_prog")) + " - quedan " + formato(rest), rgb));
        int medios = c.getInt("ci_medios");
        p.sendSystemMessage(Component.literal("Corazones permanentes ganados/perdidos: " + (medios / 2.0)));
    }

    public static String progresoTexto(Def d, int prog) {
        switch (d.tipo()) {
            case SOBREVIVIR_SIN_DORMIR:
            case SOBREVIVIR_SIN_MATAR_ALDEANOS:
                return "sobrevive";
            case VIAJAR:
                return prog + "/" + d.meta() + " bloques";
            case CURAR_ZOMBIS:
                return prog + "/" + d.meta() + " curados";
            default:
                return prog + "/" + d.meta() + " bajas";
        }
    }

    public static String formato(int seg) {
        return String.format("%d:%02d:%02d", seg / 3600, (seg / 60) % 60, seg % 60);
    }

    public static void enviar(ServerPlayer p) {
        Def d = activa(p);
        if (d == null) {
            Red.CANAL.send(net.minecraftforge.network.PacketDistributor.PLAYER.with(() -> p), new MensajeMision(false, "", 0, 0, 0));
            return;
        }
        CompoundTag c = datos(p);
        int rest = (int) Math.max(0, (c.getLong("ci_fin") - ahora(p)) / 20);
        Red.CANAL.send(net.minecraftforge.network.PacketDistributor.PLAYER.with(() -> p),
            new MensajeMision(true, d.id(), c.getInt("ci_prog"), d.meta(), rest));
    }

    private static void limpiar(ServerPlayer p) {
        CompoundTag c = datos(p);
        c.remove("ci_mid");
        c.remove("ci_prog");
        c.remove("ci_fin");
        enviar(p);
    }

    private static void fallar(ServerPlayer p, Def d, String motivo) {
        limpiar(p);
        if (d.bando() == Bando.MALO) {
            p.sendSystemMessage(Chat.malo(motivo + " Fracasaste. Te quito parte del control de tu cuerpo."));
            if (d.medios() < 0) {
                sumarMedios(p, d.medios());
                p.sendSystemMessage(Chat.color("Pierdes " + (-d.medios() / 2.0) + " corazon(es) PERMANENTEMENTE.", Chat.ROJO));
            }
        } else {
            p.sendSystemMessage(Chat.bueno(motivo + " No pasa nada, puedes intentarlo otra vez."));
        }
    }

    private static void cumplir(ServerPlayer p, Def d) {
        limpiar(p);
        if (d.bando() == Bando.BUENO) {
            p.sendSystemMessage(Chat.bueno("Lo lograste: " + d.titulo() + ". Tu mente esta mas protegida de el."));
            sumarMedios(p, d.medios());
            p.sendSystemMessage(Chat.color("Ganas " + (d.medios() / 2.0) + " corazon(es) PERMANENTES.", Chat.AZUL));
            p.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 400, 1));
        } else {
            p.sendSystemMessage(Chat.malo("Cumpliste mi prueba (" + d.titulo() + "). Por ahora, sigues siendo util."));
            p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 12000, 0));
        }
    }

    // ------------------------------------------------------------------ eventos del juego
    private static void avanzar(ServerPlayer p, Def d, int cant) {
        CompoundTag c = datos(p);
        int prog = c.getInt("ci_prog") + cant;
        c.putInt("ci_prog", prog);
        if (prog >= d.meta()) cumplir(p, d);
        else enviar(p);
    }

    public static void alMatar(ServerPlayer p, LivingEntity victima) {
        Def d = activa(p);
        if (d == null) return;
        switch (d.tipo()) {
            case MATAR_ZOMBIES:
                if (victima instanceof Zombie) avanzar(p, d, 1);
                break;
            case MATAR_HOSTILES:
                if (victima instanceof Enemy) avanzar(p, d, 1);
                break;
            case MATAR_ZOMBI_ALDEANOS:
                if (victima instanceof ZombieVillager) avanzar(p, d, 1);
                break;
            case SOBREVIVIR_SIN_MATAR_ALDEANOS:
                if (victima instanceof net.minecraft.world.entity.npc.Villager) fallar(p, d, "Mataste a un aldeano.");
                break;
            default:
                break;
        }
    }

    public static void alCurar(ServerPlayer p) {
        Def d = activa(p);
        if (d != null && d.tipo() == Tipo.CURAR_ZOMBIS) avanzar(p, d, 1);
    }

    public static void alDormir(ServerPlayer p) {
        Def d = activa(p);
        if (d != null && d.tipo() == Tipo.SOBREVIVIR_SIN_DORMIR) fallar(p, d, "Dormiste.");
    }

    public static void alMorir(ServerPlayer p) {
        Def d = activa(p);
        if (d != null && d.tipo() == Tipo.SOBREVIVIR_SIN_DORMIR) fallar(p, d, "Moriste.");
    }

    /** Se llama una vez por segundo para cada jugador. */
    public static void cadaSegundo(ServerPlayer p) {
        Def d = activa(p);
        if (d == null) return;
        CompoundTag c = datos(p);
        if (d.tipo() == Tipo.VIAJAR) {
            double dx = p.getX() - c.getDouble("ci_lx");
            double dz = p.getZ() - c.getDouble("ci_lz");
            double dist = Math.sqrt(dx * dx + dz * dz);
            c.putDouble("ci_lx", p.getX());
            c.putDouble("ci_lz", p.getZ());
            if (dist > 0.5 && dist < 40) {                      // ignora teletransportes
                double total = c.getDouble("ci_dist") + dist;
                c.putDouble("ci_dist", total);
                int antes = c.getInt("ci_prog");
                int ahora = (int) total;
                if (ahora != antes) {
                    c.putInt("ci_prog", ahora);
                    if (ahora >= d.meta()) {
                        cumplir(p, d);
                        return;
                    }
                }
            }
        }
        long fin = c.getLong("ci_fin");
        if (ahora(p) >= fin) {
            boolean sobrevivir = d.tipo() == Tipo.SOBREVIVIR_SIN_DORMIR || d.tipo() == Tipo.SOBREVIVIR_SIN_MATAR_ALDEANOS;
            if (sobrevivir) cumplir(p, d);
            else fallar(p, d, "Se acabo el tiempo.");
        } else if (p.server.getTickCount() % 600 == 0) {
            enviar(p);                                          // re-sincroniza el reloj cada 30 s
        }
    }
}
