package net.ctd.ctdmod.formation.storage;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

/** A far place whose chests are shown on the screen of a Storage, after those of its zone. Two equal ones are the same. */
public interface StorageAnnex {
    ServerLevel level();

    /** Where its chests are. */
    BoundingBox zone();

    /** The chests nearest to it are used first. */
    BlockPos entrance();

    /** Loads one of its chunks in the background, for a few seconds: must be called again at each second. */
    void keepLoaded(ChunkPos chunk);
}
