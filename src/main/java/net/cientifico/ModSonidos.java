package net.cientifico;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * Sonidos propios del mod. Para agregar un dialogo nuevo:
 *  1) pon el .ogg (mono) en assets/cientifico/sounds/dialogo/<nombre>.ogg
 *  2) agregalo en assets/cientifico/sounds.json
 *  3) registra aqui el SoundEvent
 *  4) crea el Dialogo en Dialogos.java
 */
public final class ModSonidos {
    public static final DeferredRegister<SoundEvent> SONIDOS =
        DeferredRegister.create(ForgeRegistries.SOUND_EVENTS, CientificoMod.MOD_ID);

    public static final RegistryObject<SoundEvent> VOZ_BIENVENIDA = crear("dialogo.bienvenida");

    public static final RegistryObject<SoundEvent> VOZ_ROMPERCIELO = crear("dialogo.rompercielo");
    public static final RegistryObject<SoundEvent> VOZ_DESERTORA = crear("dialogo.desertora");

    public static final RegistryObject<SoundEvent> CIELO_AZUL = crear("efecto.cielo_azul");
    public static final RegistryObject<SoundEvent> CUPULA = crear("efecto.cupula");
    public static final RegistryObject<SoundEvent> CORAZON = crear("efecto.corazon");
    public static final RegistryObject<SoundEvent> AMBIENTE_BUENA = crear("efecto.ambiente_buena");
    public static final RegistryObject<SoundEvent> CAMPANILLAS = crear("efecto.campanillas");
    public static final RegistryObject<SoundEvent> FLASHBACK = crear("efecto.flashback");
    public static final RegistryObject<SoundEvent> LAB_MALO = crear("efecto.lab_malo");
    public static final RegistryObject<SoundEvent> LAB_BUENO = crear("efecto.lab_bueno");
    public static final RegistryObject<SoundEvent> CIELO_ROMPE = crear("efecto.cielo_rompe");
    public static final RegistryObject<SoundEvent> TRUENO_CIELO = crear("efecto.trueno_cielo");
    public static final RegistryObject<SoundEvent> GUERRA_RAYO = crear("efecto.guerra_rayo");
    public static final RegistryObject<SoundEvent> GUERRA_AMBIENTE = crear("efecto.guerra_ambiente");
    public static final RegistryObject<SoundEvent> VOTO_MALO = crear("efecto.voto_malo");
    public static final RegistryObject<SoundEvent> VOTO_BUENO = crear("efecto.voto_bueno");
    public static final RegistryObject<SoundEvent> CLIC = crear("efecto.clic");

    public static final RegistryObject<SoundEvent> LATIDO = crear("efecto.latido");
    public static final RegistryObject<SoundEvent> RUGIDO = crear("efecto.rugido");
    public static final RegistryObject<SoundEvent> RUGIDO2 = crear("efecto.rugido2");
    public static final RegistryObject<SoundEvent> GRIETA = crear("efecto.grieta");
    public static final RegistryObject<SoundEvent> ZARPAZO = crear("efecto.zarpazo");
    public static final RegistryObject<SoundEvent> DRONE = crear("efecto.drone");
    public static final RegistryObject<SoundEvent> SUSURROS = crear("efecto.susurros");
    public static final RegistryObject<SoundEvent> CIERRE = crear("efecto.cierre");

    private ModSonidos() {}

    private static RegistryObject<SoundEvent> crear(String nombre) {
        return SONIDOS.register(nombre, () ->
            SoundEvent.createVariableRangeEvent(new ResourceLocation(CientificoMod.MOD_ID, nombre)));
    }
}
