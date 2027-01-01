package net.ctd.ctdmod.sect;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

/** Garde la secte dans le dossier du monde, pour la retrouver après l'avoir quitté. */
final class SectSave extends SavedData {
    SectTimelapse sect;

    static SectSave of(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(new Factory<>(SectSave::new, (tag, registries) -> {
            SectSave save = new SectSave();
            save.sect = SectTimelapse.load(server, tag);
            return save;
        }), "ctdmod_sect");
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        if (sect != null) sect.save(tag);
        return tag;
    }
}
