package net.ctd.ctdmod.formation;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import it.unimi.dsi.fastutil.longs.LongList;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.phys.Vec3;

/** The running formations of one dimension, sorted by chunk to quickly find those near a place. */
final class FormationIndex {
    /** Room left around the dome, which covers the zone, against rounding. */
    private static final double MARGIN = 1;
    /** A move of a usual speed crosses at most this many chunks. */
    private static final int FEW_CHUNKS = 4;

    /** Each formation with its chunks when it was added, as its shape may be gone once it stops. */
    private final Map<ActiveFormation, LongList> chunksOf = new LinkedHashMap<>();
    private final Long2ObjectMap<Set<ActiveFormation>> byChunk = new Long2ObjectOpenHashMap<>();

    void add(ActiveFormation formation) {
        remove(formation);
        LongList chunks = chunksUnder(formation.shape());
        chunksOf.put(formation, chunks);
        for (long chunk : chunks) {
            byChunk.computeIfAbsent(chunk, key -> new LinkedHashSet<>()).add(formation);
        }
    }

    void remove(ActiveFormation formation) {
        LongList chunks = chunksOf.remove(formation);
        if (chunks == null) {
            return;
        }
        for (long chunk : chunks) {
            Set<ActiveFormation> formations = byChunk.get(chunk);
            formations.remove(formation);
            if (formations.isEmpty()) {
                byChunk.remove(chunk);
            }
        }
    }

    Collection<ActiveFormation> all() {
        return chunksOf.keySet();
    }

    /** Those whose dome or zone may be met on the way, and maybe some others close to it. */
    Collection<ActiveFormation> onTheWay(Vec3 from, Vec3 to) {
        if (chunksOf.isEmpty()) {
            return Set.of();
        }
        int minX = SectionPos.blockToSectionCoord(Math.min(from.x, to.x));
        int maxX = SectionPos.blockToSectionCoord(Math.max(from.x, to.x));
        int minZ = SectionPos.blockToSectionCoord(Math.min(from.z, to.z));
        int maxZ = SectionPos.blockToSectionCoord(Math.max(from.z, to.z));
        if (minX == maxX && minZ == maxZ) {
            return byChunk.getOrDefault(ChunkPos.asLong(minX, minZ), Set.of());
        }
        if ((maxX - minX + 1L) * (maxZ - minZ + 1L) > Math.max(FEW_CHUNKS, chunksOf.size())) {
            return all(); // Very fast: looking at each formation is shorter than looking at each chunk
        }
        Set<ActiveFormation> found = new LinkedHashSet<>();
        for (int x = minX; x <= maxX; x++) {
            for (int z = minZ; z <= maxZ; z++) {
                found.addAll(byChunk.getOrDefault(ChunkPos.asLong(x, z), Set.of()));
            }
        }
        return found;
    }

    private static LongList chunksUnder(FormationShape shape) {
        Vec3 center = shape.core().getCenter();
        double reach = DomeShape.of(shape.radius()).reach() + MARGIN;
        LongList chunks = new LongArrayList();
        for (int x = SectionPos.blockToSectionCoord(center.x - reach);
                x <= SectionPos.blockToSectionCoord(center.x + reach); x++) {
            for (int z = SectionPos.blockToSectionCoord(center.z - reach);
                    z <= SectionPos.blockToSectionCoord(center.z + reach); z++) {
                chunks.add(ChunkPos.asLong(x, z));
            }
        }
        return chunks;
    }
}
