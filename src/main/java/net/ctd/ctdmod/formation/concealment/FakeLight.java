package net.ctd.ctdmod.formation.concealment;

import java.util.Arrays;
import java.util.Objects;

import org.jetbrains.annotations.Nullable;

import it.unimi.dsi.fastutil.ints.IntArrayFIFOQueue;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.DataLayer;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.lighting.LightEngine;
import net.minecraft.world.phys.shapes.Shapes;

/**
 * The light strangers see in a hidden zone and around it, where the lamps of the zone would betray it. Computed again
 * from the lamps outside, whose light also falls on the fake terrain.
 */
final class FakeLight {
    /** The light of the zone goes no farther than this. */
    static final int REACH = LightEngine.MAX_LEVEL;

    private final ServerLevel level;
    private final HiddenZone zone;
    private final FakeTerrain terrain;
    // The zone and what is around it
    private final int minX;
    private final int minZ;
    private final int side;
    private final int bottom;
    private final int height;
    private final byte[] light;
    /** The sections with some light. */
    private final LongSet litSections = new LongOpenHashSet();
    /** The chunks of the zone and around it, {@code null} if they are not loaded. */
    private final LevelChunk[] chunks;
    private final int firstChunkX;
    private final int firstChunkZ;
    private final int chunksWide;

    FakeLight(ServerLevel level, FakeTerrain terrain) {
        this.level = level;
        this.terrain = terrain;
        this.zone = terrain.zone();
        this.minX = zone.minX() - REACH;
        this.minZ = zone.minZ() - REACH;
        this.side = zone.side() + 2 * REACH;
        this.bottom = level.getMinBuildHeight();
        this.height = level.getHeight();
        this.light = new byte[side * side * height];
        this.firstChunkX = zone.firstChunk(REACH).x;
        this.firstChunkZ = zone.firstChunk(REACH).z;
        this.chunksWide = Math.max(zone.lastChunk(REACH).x - firstChunkX, zone.lastChunk(REACH).z - firstChunkZ) + 1;
        this.chunks = new LevelChunk[chunksWide * chunksWide];
        for (int i = 0; i < chunks.length; i++) {
            chunks[i] = level.getChunkSource().getChunkNow(firstChunkX + i % chunksWide, firstChunkZ + i / chunksWide);
        }
        spread();
    }

    /** Whether it knows all the lamps around. */
    boolean isComplete() {
        return Arrays.stream(chunks).allMatch(Objects::nonNull);
    }

    // WHAT STRANGERS SEE

    /** The light of a section for them, given the real one, which may be {@code null} like in the game. */
    @Nullable
    DataLayer seen(LightLayer layer, SectionPos section, @Nullable DataLayer real) {
        return layer == LightLayer.SKY ? seenSky(section, real) : seenLamps(section, real);
    }

    @Nullable
    private DataLayer seenLamps(SectionPos section, @Nullable DataLayer real) {
        boolean dark = real == null || real.isEmpty();
        if (!zone.reaches(section.x(), section.z(), REACH) || !isInHeight(section)
                || dark && !litSections.contains(section.asLong())) {
            return real;
        }
        DataLayer seen = real == null ? new DataLayer() : real.copy();
        for (int x = Math.max(section.minBlockX(), minX); x <= Math.min(section.maxBlockX(), minX + side - 1); x++) {
            for (int z = Math.max(section.minBlockZ(), minZ);
                    z <= Math.min(section.maxBlockZ(), minZ + side - 1); z++) {
                for (int y = section.minBlockY(); y <= section.maxBlockY(); y++) {
                    seen.set(x & 15, y & 15, z & 15, light[index(x, y, z)]);
                }
            }
        }
        return seen;
    }

    @Nullable
    private DataLayer seenSky(SectionPos section, @Nullable DataLayer real) {
        if (!zone.reaches(section.x(), section.z(), 0) || section.maxBlockY() < zone.bottom()
                || section.minBlockY() > zone.top()) {
            return real;
        }
        // Without data, the light is the same everywhere: full above the ground
        int everywhere = real != null ? 0
                : level.getLightEngine().getLayerListener(LightLayer.SKY).getLightValue(section.origin());
        DataLayer seen = real == null ? new DataLayer(everywhere) : real.copy();
        boolean changed = real != null;
        for (int x = Math.max(section.minBlockX(), zone.minX()); x <= Math.min(section.maxBlockX(), zone.maxX()); x++) {
            for (int z = Math.max(section.minBlockZ(), zone.minZ());
                    z <= Math.min(section.maxBlockZ(), zone.maxZ()); z++) {
                if (!zone.containsColumn(x, z)) {
                    continue;
                }
                for (int y = section.minBlockY(); y <= Math.min(section.maxBlockY(), zone.top()); y++) {
                    int value = terrain.skyAt(x, y, z);
                    if (changed || value != everywhere) {
                        changed = true;
                        seen.set(x & 15, y & 15, z & 15, value);
                    }
                }
            }
        }
        return changed ? seen : null;
    }

    /** Whether the light of a chunk is not the real one for strangers. */
    boolean changes(int chunkX, int chunkZ) {
        for (int y = level.getMinSection(); y < level.getMaxSection(); y++) {
            SectionPos section = SectionPos.of(chunkX, y, chunkZ);
            DataLayer real = level.getLightEngine().getLayerListener(LightLayer.BLOCK).getDataLayerData(section);
            DataLayer seen = seenLamps(section, real);
            if (seen != real && !isSame(seen, real)) {
                return true;
            }
        }
        return false;
    }

    private static boolean isSame(DataLayer seen, @Nullable DataLayer real) {
        return Arrays.equals(seen.getData(), real == null ? new DataLayer(0).getData()
                : real.copy().getData());
    }

    // COMPUTING

    private boolean isInHeight(SectionPos section) {
        return section.y() >= level.getMinSection() && section.y() < level.getMaxSection();
    }

    private int index(int x, int y, int z) {
        return ((x - minX) * side + z - minZ) * height + y - bottom;
    }

    private boolean contains(int x, int y, int z) {
        return x >= minX && x < minX + side && z >= minZ && z < minZ + side && y >= bottom && y < bottom + height;
    }

    @Nullable
    private LevelChunk chunkAt(int x, int z) {
        return chunks[(SectionPos.blockToSectionCoord(z) - firstChunkZ) * chunksWide
                + SectionPos.blockToSectionCoord(x) - firstChunkX];
    }

    private BlockState blockAt(BlockPos pos) {
        if (zone.contains(pos)) {
            return terrain.at(pos.getX(), pos.getY(), pos.getZ());
        }
        LevelChunk chunk = chunkAt(pos.getX(), pos.getZ());
        return chunk == null ? Blocks.BEDROCK.defaultBlockState() : chunk.getBlockState(pos);
    }

    private void spread() {
        IntArrayFIFOQueue[] waiting = new IntArrayFIFOQueue[LightEngine.MAX_LEVEL + 1];
        for (int i = 0; i < waiting.length; i++) {
            waiting[i] = new IntArrayFIFOQueue();
        }
        addLampsOutside(waiting);
        addLampsInside(waiting);
        addLightFromAfar(waiting);
        BlockPos.MutableBlockPos from = new BlockPos.MutableBlockPos();
        BlockPos.MutableBlockPos to = new BlockPos.MutableBlockPos();
        for (int value = LightEngine.MAX_LEVEL; value > 1; value--) {
            while (!waiting[value].isEmpty()) {
                int place = waiting[value].dequeueInt();
                if (light[place] != value) {
                    continue; // It got more light since
                }
                from.set(minX + place / height / side, bottom + place % height, minZ + place / height % side);
                BlockState source = blockAt(from);
                for (Direction direction : Direction.values()) {
                    to.setWithOffset(from, direction);
                    if (contains(to.getX(), to.getY(), to.getZ())) {
                        BlockState target = blockAt(to);
                        int left = value - Math.max(1, target.getLightBlock(level, to));
                        if (left > light[index(to.getX(), to.getY(), to.getZ())]
                                && !isClosed(source, from, target, to, direction)) {
                            add(waiting, to, left);
                        }
                    }
                }
            }
        }
    }

    /** Whether the shapes of two blocks, like slabs, stop the light between them. */
    private boolean isClosed(BlockState source, BlockPos from, BlockState target, BlockPos to, Direction direction) {
        boolean sourceMatters = source.canOcclude() && source.useShapeForLightOcclusion();
        boolean targetMatters = target.canOcclude() && target.useShapeForLightOcclusion();
        return (sourceMatters || targetMatters) && Shapes.faceShapeOccludes(
                sourceMatters ? source.getFaceOcclusionShape(level, from, direction) : Shapes.empty(),
                targetMatters ? target.getFaceOcclusionShape(level, to, direction.getOpposite()) : Shapes.empty());
    }

    private void add(IntArrayFIFOQueue[] waiting, BlockPos pos, int value) {
        int place = index(pos.getX(), pos.getY(), pos.getZ());
        if (value > light[place]) {
            light[place] = (byte) value;
            waiting[value].enqueue(place);
            litSections.add(SectionPos.asLong(pos));
        }
    }

    private void addLampsOutside(IntArrayFIFOQueue[] waiting) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (LevelChunk chunk : chunks) {
            for (int i = 0; chunk != null && i < chunk.getSectionsCount(); i++) {
                LevelChunkSection section = chunk.getSection(i);
                if (section.hasOnlyAir() || !section.maybeHas(state ->
                        state.hasDynamicLightEmission() || state.getLightEmission() > 0)) {
                    continue;
                }
                SectionPos place = SectionPos.of(chunk.getPos(), chunk.getSectionYFromSectionIndex(i));
                for (int j = 0; j < LevelChunkSection.SECTION_SIZE; j++) {
                    pos.set(place.minBlockX() + (j & 15), place.minBlockY() + (j >> 8),
                            place.minBlockZ() + (j >> 4 & 15));
                    if (contains(pos.getX(), pos.getY(), pos.getZ()) && !zone.contains(pos)) {
                        add(waiting, pos, section.getBlockState(j & 15, j >> 8, j >> 4 & 15)
                                .getLightEmission(level, pos));
                    }
                }
            }
        }
    }

    /** The fake terrain may have lava. */
    private void addLampsInside(IntArrayFIFOQueue[] waiting) {
        if (terrain.kinds().stream().allMatch(state -> state.getLightEmission() == 0)) {
            return;
        }
        for (BlockPos pos : BlockPos.betweenClosed(zone.minX(), zone.bottom(), zone.minZ(), zone.maxX(), zone.top(),
                zone.maxZ())) {
            if (zone.contains(pos)) {
                add(waiting, pos, terrain.at(pos.getX(), pos.getY(), pos.getZ()).getLightEmission());
            }
        }
    }

    /** At the edge, the light of the zone is gone: the real one is right. */
    private void addLightFromAfar(IntArrayFIFOQueue[] waiting) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int x = minX; x < minX + side; x++) {
            boolean end = x == minX || x == minX + side - 1;
            for (int z = minZ; z < minZ + side; z += end ? 1 : side - 1) {
                for (int y = level.getMinSection(); y < level.getMaxSection(); y++) {
                    DataLayer real = level.getLightEngine().getLayerListener(LightLayer.BLOCK).getDataLayerData(
                            SectionPos.of(SectionPos.blockToSectionCoord(x), y, SectionPos.blockToSectionCoord(z)));
                    for (int i = 0; real != null && !real.isEmpty() && i < SectionPos.SECTION_SIZE; i++) {
                        add(waiting, pos.set(x, SectionPos.sectionToBlockCoord(y, i), z), real.get(x & 15, i, z & 15));
                    }
                }
            }
        }
    }
}
