package net.ctd.ctdmod.formation.fusion.room;

import net.ctd.ctdmod.formation.storage.StorageAnnex;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

/** The chests of a secret room, used from outside. */
record RoomStorage(ServerLevel level, SecretRoom room) implements StorageAnnex {
    @Override
    public BoundingBox zone() {
        return room.inside();
    }

    @Override
    public BlockPos entrance() {
        return room.entrance().center();
    }

    @Override
    public void keepLoaded(ChunkPos chunk) {
        RoomTickets.keepChunk(level, chunk);
    }
}
