package net.ctd.ctdmod.formation.teleportation;

import java.util.ArrayList;
import java.util.List;

import javax.annotation.Nullable;

import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import net.minecraft.Util;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.SectionPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.DataLayer;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.lighting.LayerLightEventListener;

/** Copies the blocks around a rift, or a part of them, a few layers at a time to never slow down a tick. */
final class RiftViewCapture {
    private static final BlockState AIR = Blocks.AIR.defaultBlockState();

    private final ServerLevel level;
    private final BlockPos center;
    private final BlockPos origin;
    private final BoundingBox region;
    private final LayerLightEventListener sky;
    private final LayerLightEventListener lamps;

    private final BlockState[] blocks;
    private final byte[] light;
    private final Int2ObjectMap<CompoundTag> data;
    private final List<Holder<Biome>> biomes;
    /** The next layer to copy. */
    private int y;

    /**
     * @param region what to read, inside the zone of the view
     * @param base   what is around the region, or {@code null} to read everything
     */
    RiftViewCapture(ServerLevel level, BlockPos center, BoundingBox region, @Nullable RiftView base) {
        this.level = level;
        this.center = center;
        this.origin = RiftView.origin(center);
        this.region = region;
        this.sky = level.getLightEngine().getLayerListener(LightLayer.SKY);
        this.lamps = level.getLightEngine().getLayerListener(LightLayer.BLOCK);
        this.y = region.minY();
        if (base == null) {
            blocks = new BlockState[RiftView.SIZE];
            light = new byte[RiftView.SIZE];
            data = new Int2ObjectOpenHashMap<>();
            biomes = new ArrayList<>(RiftView.CELL_COUNT);
        } else {
            blocks = base.blocks().clone();
            light = base.light().clone();
            data = new Int2ObjectOpenHashMap<>(base.blockData());
            data.keySet().removeIf(place -> region.isInside(base.positionOf(place)));
            biomes = base.biomes();
        }
    }

    boolean covers(BoundingBox zone) {
        return region.equals(zone);
    }

    /** Copies some more, for about this number of nanoseconds. Returns whether it is over. */
    boolean step(long time) {
        long end = Util.getNanos() + time;
        while (y <= region.maxY() && Util.getNanos() < end) {
            copyLayer();
            y++;
        }
        return y > region.maxY();
    }

    /** The copy. Only call it once over. */
    RiftView result() {
        return new RiftView(center, level.dimension(), level.dimensionTypeRegistration(), blocks, light, biomes, data);
    }

    private void copyLayer() {
        for (int z = region.minZ(); z <= region.maxZ(); z++) {
            int x = region.minX();
            while (x <= region.maxX()) {
                int end = Math.min(region.maxX(), SectionPos.sectionToBlockCoord(SectionPos.blockToSectionCoord(x), 15));
                copyRow(x, end, z);
                x = end + 1;
            }
        }
        if (biomes.size() < RiftView.CELL_COUNT && (y - origin.getY()) % RiftView.CELL == 0) {
            copyBiomes();
        }
    }

    /** Copies blocks in a row inside one section, reading it directly as this is much faster. */
    private void copyRow(int from, int to, int z) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos(from, y, z);
        LevelChunk chunk = level.getChunkSource().getChunkNow(SectionPos.blockToSectionCoord(from),
                SectionPos.blockToSectionCoord(z));
        LevelChunkSection section = chunk == null || level.isOutsideBuildHeight(y) ? null
                : chunk.getSection(chunk.getSectionIndex(y));
        boolean empty = section == null || section.hasOnlyAir();
        SectionPos place = SectionPos.of(pos);
        DataLayer skyData = sky.getDataLayerData(place);
        DataLayer lampData = lamps.getDataLayerData(place);
        int index = RiftView.index(from - origin.getX(), y - origin.getY(), z - origin.getZ());
        for (int x = from; x <= to; x++, index++) {
            pos.setX(x);
            BlockState state = empty ? AIR : section.getBlockState(SectionPos.sectionRelative(x),
                    SectionPos.sectionRelative(y), SectionPos.sectionRelative(z));
            blocks[index] = state;
            light[index] = (byte) (lightAt(sky, skyData, pos) << 4 | lightAt(lamps, lampData, pos));
            if (state.hasBlockEntity()) {
                CompoundTag tag = dataOf(chunk.getBlockEntity(pos));
                if (tag != null) {
                    data.put(index, tag);
                }
            }
        }
    }

    private static int lightAt(LayerLightEventListener engine, @Nullable DataLayer data, BlockPos pos) {
        return data == null ? engine.getLightValue(pos) : data.get(SectionPos.sectionRelative(pos.getX()),
                SectionPos.sectionRelative(pos.getY()), SectionPos.sectionRelative(pos.getZ()));
    }

    private void copyBiomes() {
        for (int z = 0; z < RiftView.WIDTH; z += RiftView.CELL) {
            for (int x = 0; x < RiftView.WIDTH; x += RiftView.CELL) {
                biomes.add(level.getBiome(new BlockPos(origin.getX() + x, y, origin.getZ() + z)));
            }
        }
    }

    /** What the players near a block know of what it holds, or {@code null} if there is nothing to know. */
    @Nullable
    static CompoundTag dataOf(@Nullable BlockEntity entity) {
        CompoundTag tag = entity == null ? null : entity.getUpdateTag(entity.getLevel().registryAccess());
        return tag == null || tag.isEmpty() ? null : tag;
    }
}
