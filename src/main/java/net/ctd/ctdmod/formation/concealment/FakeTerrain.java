package net.ctd.ctdmod.formation.concealment;

import java.util.ArrayList;
import java.util.List;

import it.unimi.dsi.fastutil.objects.Reference2IntMap;
import it.unimi.dsi.fastutil.objects.Reference2IntOpenHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.lighting.LightEngine;

/** The blocks strangers see in a hidden zone, and the light the sky gives them. */
final class FakeTerrain {
    /** The surface is this thick over the stone. */
    private static final int SURFACE_DEPTH = 4;

    private final HiddenZone zone;
    // Each kind of block is only kept once
    private final List<BlockState> kinds = new ArrayList<>();
    private final Reference2IntMap<BlockState> numbers = new Reference2IntOpenHashMap<>();
    /** By place in the box around the zone. Those out of the zone are not used. */
    private final short[] blocks;
    private final byte[] sky;

    FakeTerrain(ServerLevel level, HiddenZone zone, NaturalRelief relief, FakePlants plants) {
        this.zone = zone;
        this.blocks = new short[zone.side() * zone.side() * zone.height()];
        this.sky = new byte[blocks.length];
        // The first kind is what is left where nothing is put
        kinds.add(Blocks.AIR.defaultBlockState());
        numbers.put(Blocks.AIR.defaultBlockState(), 0);
        NearbyGround nearby = new NearbyGround(level, zone);
        for (int x = zone.minX(); x <= zone.maxX(); x++) {
            for (int z = zone.minZ(); z <= zone.maxZ(); z++) {
                if (zone.containsColumn(x, z)) {
                    fill(level, x, z, relief.chunkAt(x, z), nearby);
                }
            }
        }
        plants.grow(level, this);
        if (level.dimensionType().hasSkyLight()) {
            for (int x = zone.minX(); x <= zone.maxX(); x++) {
                for (int z = zone.minZ(); z <= zone.maxZ(); z++) {
                    if (zone.containsColumn(x, z)) {
                        light(level, x, z, relief.chunkAt(x, z));
                    }
                }
            }
        }
    }

    /** The real blocks, except those a disguise replaces. */
    FakeTerrain(ServerLevel level, HiddenZone zone, Disguise disguise) {
        this.zone = zone;
        this.blocks = new short[zone.side() * zone.side() * zone.height()];
        this.sky = new byte[blocks.length];
        kinds.add(Blocks.AIR.defaultBlockState());
        numbers.put(Blocks.AIR.defaultBlockState(), 0);
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int x = zone.minX(); x <= zone.maxX(); x++) {
            for (int z = zone.minZ(); z <= zone.maxZ(); z++) {
                if (!zone.containsColumn(x, z)) {
                    continue;
                }
                for (int y = zone.bottom(); y <= zone.top(); y++) {
                    BlockState shown = disguise.at(pos.set(x, y, z));
                    BlockState state = shown == null ? level.getBlockState(pos) : shown;
                    set(x, y, z, state);
                    // The light that enters by the hidden opening must not show in the closed one
                    sky[index(x, y, z)] = (byte) (shown != null && shown.canOcclude() ? 0
                            : level.getBrightness(LightLayer.SKY, pos));
                }
            }
        }
    }

    HiddenZone zone() {
        return zone;
    }

    private int index(int x, int y, int z) {
        return ((x - zone.minX()) * zone.side() + z - zone.minZ()) * zone.height() + y - zone.bottom();
    }

    /** The block at a place of the zone. */
    BlockState at(int x, int y, int z) {
        return kinds.get(blocks[index(x, y, z)]);
    }

    void set(int x, int y, int z, BlockState state) {
        int number = numbers.computeIfAbsent(state, added -> {
            kinds.add(state);
            return kinds.size() - 1;
        });
        blocks[index(x, y, z)] = (short) number;
    }

    /** The light of the sky at a place of the zone. */
    int skyAt(int x, int y, int z) {
        return sky[index(x, y, z)];
    }

    /** The kinds of blocks it has. */
    List<BlockState> kinds() {
        return kinds;
    }

    /** Makes a column of the zone: the old relief, without its caves, covered like the ground nearby. */
    private void fill(ServerLevel level, int x, int z, ChunkAccess relief, NearbyGround nearby) {
        // Under a ceiling, the caves are the landscape
        boolean closed = !level.dimensionType().hasCeiling();
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos(x, 0, z);
        int top = NaturalRelief.topOf(relief);
        int surface = top;
        while (surface > zone.bottom() && !isSolid(relief.getBlockState(pos.setY(surface)))) {
            surface--;
        }
        BlockState stone = relief.getBlockState(pos.setY(surface));
        int lowest = zone.bottom();
        while (lowest < surface && !isSolid(relief.getBlockState(pos.setY(lowest)))) {
            lowest++;
        }
        NearbyGround.Column closest = nearby.closestTo(x, z);
        NearbyGround.Surface ground = nearby.surfaceAt(x, z, false);
        int depth = 0;
        boolean wet = false;
        for (int y = Math.min(top + 1, level.getMaxBuildHeight() - 1); y >= zone.bottom(); y--) {
            BlockState natural = relief.getBlockState(pos.setY(y));
            if (!isSolid(natural) && !(closed && y > lowest && y < surface)) {
                depth = 0;
                wet = !natural.getFluidState().isEmpty();
                boolean covered = y == surface + 1 && !wet && ground.cover() != null;
                put(x, y, z, covered ? ground.cover() : natural);
                continue;
            }
            if (depth == 0 && wet) {
                ground = nearby.surfaceAt(x, z, true);
            }
            put(x, y, z, depth == 0 ? ground.top()
                    : depth < SURFACE_DEPTH ? ground.under()
                    : deepBlock(closest, y, isSolid(natural) ? natural : stone));
            depth++;
        }
    }

    private BlockState deepBlock(NearbyGround.Column nearby, int y, BlockState stone) {
        BlockState there = y <= zone.top() ? nearby.deep()[y - zone.bottom()] : null;
        return there == null ? stone : there;
    }

    private void put(int x, int y, int z, BlockState state) {
        if (y <= zone.top()) {
            set(x, y, z, state);
        }
    }

    static boolean isSolid(BlockState state) {
        return !state.isAir() && state.getFluidState().isEmpty();
    }

    private void light(ServerLevel level, int x, int z, ChunkAccess relief) {
        int light = LightEngine.MAX_LEVEL;
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos(x, 0, z);
        int top = Math.max(NaturalRelief.topOf(relief), zone.top());
        for (int y = top; y >= zone.bottom() && light > 0; y--) {
            BlockState state = y > zone.top() ? relief.getBlockState(pos.setY(y)) : at(x, y, z);
            int stopped = state.isAir() ? 0 : state.getLightBlock(level, pos.setY(y));
            if (stopped > 0 || light < LightEngine.MAX_LEVEL) {
                light = Math.max(0, light - Math.max(1, stopped));
            }
            if (y <= zone.top()) {
                sky[index(x, y, z)] = (byte) light;
            }
        }
    }
}
