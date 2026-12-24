package net.ctd.ctdmod.formation.concealment;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.chunk.UpgradeData;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.ticks.LevelChunkTicks;

/** Copies of the chunks of a dimension as strangers see them, kept until a real block changes there. */
final class SeenChunks {
    private static final Set<Heightmap.Types> HEIGHTS =
            Set.of(Heightmap.Types.WORLD_SURFACE, Heightmap.Types.MOTION_BLOCKING);

    private final ServerLevel level;
    private final Long2ObjectMap<Map<List<Concealment>, LevelChunk>> copies = new Long2ObjectOpenHashMap<>();

    SeenChunks(ServerLevel level) {
        this.level = level;
    }

    void forget(int chunkX, int chunkZ) {
        copies.remove(ChunkPos.asLong(chunkX, chunkZ));
    }

    void clear() {
        copies.clear();
    }

    /** A chunk as someone sees it when these concealments hide something from them. */
    LevelChunk get(LevelChunk real, List<Concealment> hiding) {
        ChunkPos pos = real.getPos();
        List<Concealment> here = hiding.stream().filter(one -> one.zone().reaches(pos.x, pos.z, 0)).toList();
        return here.isEmpty() ? real : copies.computeIfAbsent(pos.toLong(), key -> new HashMap<>())
                .computeIfAbsent(here, key -> copy(real, here));
    }

    private LevelChunk copy(LevelChunk real, List<Concealment> hiding) {
        LevelChunkSection[] sections = real.getSections().clone();
        for (int i = 0; i < sections.length; i++) {
            int bottom = SectionPos.sectionToBlockCoord(real.getSectionYFromSectionIndex(i));
            if (hiding.stream().anyMatch(one -> bottom <= one.zone().top())) {
                sections[i] = new LevelChunkSection(sections[i].getStates().copy(), sections[i].getBiomes());
                for (Concealment concealment : hiding) {
                    cover(sections[i], real.getPos(), bottom, concealment.terrain());
                }
            }
        }
        LevelChunk copy = new LevelChunk(level, real.getPos(), UpgradeData.EMPTY, new LevelChunkTicks<Block>(),
                new LevelChunkTicks<Fluid>(), 0, sections, null, null);
        Heightmap.primeHeightmaps(copy, HEIGHTS);
        real.getBlockEntities().forEach((pos, entity) -> {
            if (hiding.stream().noneMatch(one -> one.zone().contains(pos))) {
                copy.getBlockEntities().put(pos, entity);
            }
        });
        return copy;
    }

    private static void cover(LevelChunkSection section, ChunkPos chunk, int bottom, FakeTerrain terrain) {
        HiddenZone zone = terrain.zone();
        for (int x = Math.max(chunk.getMinBlockX(), zone.minX()); x <= Math.min(chunk.getMaxBlockX(), zone.maxX());
                x++) {
            for (int z = Math.max(chunk.getMinBlockZ(), zone.minZ());
                    z <= Math.min(chunk.getMaxBlockZ(), zone.maxZ()); z++) {
                if (!zone.containsColumn(x, z)) {
                    continue;
                }
                for (int y = bottom; y <= Math.min(bottom + SectionPos.SECTION_MAX_INDEX, zone.top()); y++) {
                    BlockState seen = terrain.at(x, y, z);
                    if (section.getBlockState(x & 15, y & 15, z & 15) != seen) {
                        section.setBlockState(x & 15, y & 15, z & 15, seen, false);
                    }
                }
            }
        }
    }
}
