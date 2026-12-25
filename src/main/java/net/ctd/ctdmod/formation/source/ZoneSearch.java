package net.ctd.ctdmod.formation.source;

import java.util.function.Predicate;

import net.ctd.ctdmod.formation.FormationShape;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.phys.AABB;

/** Looks for a kind of block in the zone of a formation, without looking at the sections that have none. */
final class ZoneSearch {
    private ZoneSearch() {
    }

    /** Only looks at the loaded chunks. */
    static boolean contains(ServerLevel level, FormationShape zone, Predicate<BlockState> wanted) {
        AABB box = zone.bounds();
        BlockPos from = BlockPos.containing(box.minX, box.minY, box.minZ);
        // The box ends at the far side of its last blocks
        BlockPos to = new BlockPos(Mth.ceil(box.maxX) - 1, Mth.ceil(box.maxY) - 1, Mth.ceil(box.maxZ) - 1);
        return SectionPos.betweenClosedStream(SectionPos.blockToSectionCoord(from.getX()),
                SectionPos.blockToSectionCoord(from.getY()), SectionPos.blockToSectionCoord(from.getZ()),
                SectionPos.blockToSectionCoord(to.getX()), SectionPos.blockToSectionCoord(to.getY()),
                SectionPos.blockToSectionCoord(to.getZ()))
                .anyMatch(section -> contains(level, zone, section, from, to, wanted));
    }

    private static boolean contains(ServerLevel level, FormationShape zone, SectionPos place, BlockPos from,
            BlockPos to, Predicate<BlockState> wanted) {
        LevelChunk chunk = level.getChunkSource().getChunkNow(place.x(), place.z());
        int index = level.getSectionIndexFromSectionY(place.y());
        if (chunk == null || index < 0 || index >= chunk.getSectionsCount()) {
            return false;
        }
        LevelChunkSection section = chunk.getSection(index);
        if (section.hasOnlyAir() || !section.maybeHas(wanted)) {
            return false;
        }
        for (BlockPos pos : BlockPos.betweenClosed(
                Math.max(from.getX(), place.minBlockX()), Math.max(from.getY(), place.minBlockY()),
                Math.max(from.getZ(), place.minBlockZ()), Math.min(to.getX(), place.maxBlockX()),
                Math.min(to.getY(), place.maxBlockY()), Math.min(to.getZ(), place.maxBlockZ()))) {
            if (wanted.test(section.getBlockState(SectionPos.sectionRelative(pos.getX()),
                    SectionPos.sectionRelative(pos.getY()), SectionPos.sectionRelative(pos.getZ())))
                    && zone.contains(pos.getCenter())) {
                return true;
            }
        }
        return false;
    }
}
