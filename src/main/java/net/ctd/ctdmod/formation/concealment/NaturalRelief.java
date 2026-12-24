package net.ctd.ctdmod.formation.concealment;

import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.function.Predicate;

import net.minecraft.Util;
import net.minecraft.core.SectionPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ProtoChunk;
import net.minecraft.world.level.chunk.UpgradeData;
import net.minecraft.world.level.levelgen.blending.Blender;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;

/**
 * The relief the world had in a zone when it was made, without its surface, its caves dug later and its plants. The
 * generator of the world makes it again, in the background and away from the real world.
 */
final class NaturalRelief {
    private final ChunkPos first;
    private final int chunksWide;
    private final List<CompletableFuture<ChunkAccess>> chunks;

    NaturalRelief(ServerLevel level, HiddenZone zone) {
        first = zone.firstChunk(0);
        chunksWide = zone.lastChunk(0).x - first.x + 1;
        StructureManager structures = new NoStructures(level);
        chunks = ChunkPos.rangeClosed(first, zone.lastChunk(0))
                .map(pos -> CompletableFuture.supplyAsync(() -> new ProtoChunk(pos, UpgradeData.EMPTY, level,
                                level.registryAccess().registryOrThrow(Registries.BIOME), null),
                                Util.backgroundExecutor())
                        .thenCompose(chunk -> level.getChunkSource().getGenerator().fillFromNoise(Blender.empty(),
                                level.getChunkSource().randomState(), structures, chunk)))
                .toList();
    }

    /** What the world was made of around a column. The first call may wait for the end of the work. */
    ChunkAccess chunkAt(int x, int z) {
        int chunkX = SectionPos.blockToSectionCoord(x) - first.x;
        int chunkZ = SectionPos.blockToSectionCoord(z) - first.z;
        return chunks.get(chunkZ * chunksWide + chunkX).join();
    }

    /** The highest place of a chunk of the relief that may not be air. */
    static int topOf(ChunkAccess chunk) {
        int section = chunk.getHighestFilledSectionIndex();
        return section < 0 ? chunk.getMinBuildHeight() : SectionPos.sectionToBlockCoord(
                chunk.getSectionYFromSectionIndex(section), SectionPos.SECTION_MAX_INDEX);
    }

    /** The relief is made without the changes structures bring, as the real chunks cannot be read in the background. */
    private static final class NoStructures extends StructureManager {
        NoStructures(ServerLevel level) {
            super(level, level.getServer().getWorldData().worldGenOptions(), null);
        }

        @Override
        public List<StructureStart> startsForStructure(ChunkPos chunk, Predicate<Structure> filter) {
            return List.of();
        }
    }
}
