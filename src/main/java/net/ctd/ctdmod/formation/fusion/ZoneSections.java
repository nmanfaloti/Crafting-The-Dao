package net.ctd.ctdmod.formation.fusion;

import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.phys.AABB;

import java.util.List;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.stream.Stream;

/**
 * Looks for blocks in two zones a little at a time, one section of a chunk after the other. The sections without any
 * such block cost almost nothing.
 */
final class ZoneSections {
    private final MergedZones zones;
    private final List<SectionPos> sections;
    private int next;

    ZoneSections(MergedZones zones) {
        this.zones = zones;
        sections = Stream.of(zones.first().bounds(), zones.second().bounds()).flatMap(ZoneSections::in).distinct()
                .toList();
    }

    private static Stream<SectionPos> in(AABB box) {
        return SectionPos.betweenClosedStream(section(box.minX), section(box.minY), section(box.minZ),
                last(box.maxX), last(box.maxY), last(box.maxZ));
    }

    private static int section(double place) {
        return SectionPos.blockToSectionCoord(place);
    }

    private static int last(double end) {
        return SectionPos.blockToSectionCoord(Mth.ceil(end) - 1);
    }

    /** How many sections are left. */
    int left() {
        return sections.size() - next;
    }

    /** Looks in the next section. */
    void search(ServerLevel level, Predicate<BlockState> wanted, Consumer<BlockPos> found) {
        SectionPos pos = sections.get(next++);
        LevelChunk chunk = level.getChunkSource().getChunkNow(pos.x(), pos.z());
        if (chunk == null || level.isOutsideBuildHeight(pos.minBlockY())) {
            return;
        }
        LevelChunkSection section = chunk.getSection(chunk.getSectionIndexFromSectionY(pos.y()));
        if (section.hasOnlyAir() || !section.maybeHas(wanted)) {
            return;
        }
        for (int y = 0; y < SectionPos.SECTION_SIZE; y++) {
            for (int z = 0; z < SectionPos.SECTION_SIZE; z++) {
                for (int x = 0; x < SectionPos.SECTION_SIZE; x++) {
                    if (wanted.test(section.getBlockState(x, y, z))) {
                        BlockPos block = pos.origin().offset(x, y, z);
                        if (zones.contains(block.getCenter())) {
                            found.accept(block);
                        }
                    }
                }
            }
        }
    }
}
