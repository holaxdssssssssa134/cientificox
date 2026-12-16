package net.cientifico;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

/** Datos que se guardan con el mundo: cielo activo (para quien entre despues) y si los zombies estan reforzados. */
public final class EstadoMundo extends SavedData {
    public boolean zombiesFuertes;
    /** "", "verde", "azul" o "guerra". */
    public String cielo = "";

    public static EstadoMundo get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(EstadoMundo::cargar, EstadoMundo::new, "cientifico_estado");
    }

    public static EstadoMundo cargar(CompoundTag t) {
        EstadoMundo e = new EstadoMundo();
        e.zombiesFuertes = t.getBoolean("zombiesFuertes");
        e.cielo = t.getString("cielo");
        return e;
    }

    @Override
    public CompoundTag save(CompoundTag t) {
        t.putBoolean("zombiesFuertes", zombiesFuertes);
        t.putString("cielo", cielo);
        return t;
    }

    public void poner(boolean fuertes) {
        zombiesFuertes = fuertes;
        setDirty();
    }

    public void ponerCielo(String c) {
        cielo = c;
        setDirty();
    }
}
