package net.ctd.ctdmod.formation;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Predicate;

import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

/** Finds blocks in the zone of a formation, without looking at each place of it. */
public final class ZoneBlocks {
    private ZoneBlocks() {
    }

    /** The block entities of a kind in the chunks that are loaded, nearest to the centre first. */
    public static List<BlockEntity> find(Level level, FormationShape shape, Predicate<BlockEntity> filter) {
        BlockPos core = shape.core();
        return find(level, new BoundingBox(core).inflatedBy(shape.blockReach()), core,
                entity -> shape.contains(entity.getBlockPos().getCenter()) && filter.test(entity));
    }

    /** Those of a box, nearest to a place first. */
    public static List<BlockEntity> findIn(Level level, BoundingBox box, BlockPos near,
            Predicate<BlockEntity> filter) {
        return find(level, box, near, entity -> box.isInside(entity.getBlockPos()) && filter.test(entity));
    }

    /** In all the chunks that a box touches, at any height. */
    private static List<BlockEntity> find(Level level, BoundingBox around, BlockPos center,
            Predicate<BlockEntity> filter) {
        List<BlockEntity> found = new ArrayList<>();
        for (int x = SectionPos.blockToSectionCoord(around.minX());
                x <= SectionPos.blockToSectionCoord(around.maxX()); x++) {
            for (int z = SectionPos.blockToSectionCoord(around.minZ());
                    z <= SectionPos.blockToSectionCoord(around.maxZ()); z++) {
                LevelChunk chunk = level.getChunkSource().getChunkNow(x, z);
                if (chunk != null) {
                    chunk.getBlockEntities().values().stream().filter(filter).forEach(found::add);
                }
            }
        }
        found.sort(Comparator.<BlockEntity>comparingDouble(entity -> entity.getBlockPos().distSqr(center))
                .thenComparing(BlockEntity::getBlockPos));
        return found;
    }
}
