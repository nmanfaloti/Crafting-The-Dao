package net.ctd.ctdmod.formation;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Predicate;

import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;

/** Finds blocks in the zone of a formation, without looking at each place of it. */
public final class ZoneBlocks {
    private ZoneBlocks() {
    }

    /** The block entities of a kind in the chunks that are loaded, nearest to the centre first. */
    public static List<BlockEntity> find(ServerLevel level, FormationShape shape, Predicate<BlockEntity> filter) {
        BlockPos core = shape.core();
        int radius = shape.blockReach();
        List<BlockEntity> found = new ArrayList<>();
        for (int x = SectionPos.blockToSectionCoord(core.getX() - radius);
                x <= SectionPos.blockToSectionCoord(core.getX() + radius); x++) {
            for (int z = SectionPos.blockToSectionCoord(core.getZ() - radius);
                    z <= SectionPos.blockToSectionCoord(core.getZ() + radius); z++) {
                LevelChunk chunk = level.getChunkSource().getChunkNow(x, z);
                if (chunk != null) {
                    chunk.getBlockEntities().values().stream()
                            .filter(entity -> shape.contains(entity.getBlockPos().getCenter())
                                    && filter.test(entity))
                            .forEach(found::add);
                }
            }
        }
        found.sort(Comparator.<BlockEntity>comparingDouble(entity -> entity.getBlockPos().distSqr(core))
                .thenComparing(BlockEntity::getBlockPos));
        return found;
    }
}
