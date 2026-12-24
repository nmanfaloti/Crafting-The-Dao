package net.ctd.ctdmod.formation.concealment;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.IntStream;

import org.jetbrains.annotations.Nullable;

import net.ctd.ctdmod.CTDMod;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;

/** The real ground just around a zone, which the fake one continues. */
final class NearbyGround {
    private static final TagKey<Block> NATURAL = TagKey.create(Registries.BLOCK,
            ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "natural_ground"));

    /** The surface is chosen by the columns up to this far on each side, and further inside the zone. */
    private static final int VOTERS = 3;

    /**
     * What covers the ground.
     *
     * @param top   the highest block
     * @param under the one below
     * @param cover snow lying on it, if any
     */
    record Surface(BlockState top, BlockState under, @Nullable BlockState cover) {
    }

    /**
     * The ground of a column.
     *
     * @param wet  whether it is under water
     * @param deep its natural blocks by height from the bottom of the zone, {@code null} for the others
     */
    record Column(Surface surface, boolean wet, BlockState[] deep) {
    }

    private final ServerLevel level;
    private final HiddenZone zone;
    /** The columns just out of the zone, turning around it from the east. */
    private final List<Column> ring = new ArrayList<>();
    private final Column unknown;

    NearbyGround(ServerLevel level, HiddenZone zone) {
        this.level = level;
        this.zone = zone;
        BlockState stone = Blocks.STONE.defaultBlockState();
        unknown = new Column(new Surface(stone, stone, null), false, new BlockState[zone.height()]);
        int count = Mth.ceil(Mth.TWO_PI * (zone.reach() + 1));
        for (int i = 0; i < count; i++) {
            ring.add(readAtEdge(Mth.TWO_PI * i / count));
        }
        if (ring.stream().allMatch(Objects::isNull)) {
            ring.replaceAll(column -> unknown);
        }
        // A place without ground takes the one next to it
        for (int turn = 0; turn < 2; turn++) {
            for (int i = 0; i < ring.size(); i++) {
                if (ring.get(i) == null) {
                    ring.set(i, ring.get((i + ring.size() - 1) % ring.size()));
                }
            }
        }
    }

    /** The real column the closest to one of the zone. */
    Column closestTo(int x, int z) {
        return ring.get(indexOfClosest(x, z));
    }

    /** The most common surface near a column of the zone, among those that are under water like it or not. */
    Surface surfaceAt(int x, int z, boolean wet) {
        int closest = indexOfClosest(x, z);
        int reach = Math.min(VOTERS + zone.depthOf(x, z), (ring.size() - 1) / 2);
        List<Column> near = IntStream.rangeClosed(closest - reach, closest + reach)
                .mapToObj(i -> ring.get(Math.floorMod(i, ring.size()))).toList();
        return mostCommon(near, wet).or(() -> mostCommon(ring, wet)).orElse(ring.get(closest).surface());
    }

    private static Optional<Surface> mostCommon(List<Column> columns, boolean wet) {
        Map<Surface, Integer> counts = new LinkedHashMap<>();
        for (Column column : columns) {
            if (column.wet() == wet) {
                counts.merge(column.surface(), 1, Integer::sum);
            }
        }
        return counts.entrySet().stream().max(Map.Entry.comparingByValue()).map(Map.Entry::getKey);
    }

    private int indexOfClosest(int x, int z) {
        double turn = Mth.atan2(z - zone.core().getZ(), x - zone.core().getX()) / Mth.TWO_PI;
        return Math.floorMod(Math.round(turn * ring.size()), ring.size());
    }

    /** The ground of the first column out of the zone in a direction, see {@link #read}. */
    @Nullable
    private Column readAtEdge(float angle) {
        double x = Mth.cos(angle);
        double z = Mth.sin(angle);
        double distance = zone.reach() / zone.form().distance(x, z);
        BlockPos column = zone.core();
        while (zone.containsColumn(column.getX(), column.getZ())) {
            column = zone.core().offset(Mth.floor(x * distance + 0.5), 0, Mth.floor(z * distance + 0.5));
            distance += 0.5;
        }
        return read(column.getX(), column.getZ());
    }

    /** The ground of a column, or {@code null} if it has none. */
    @Nullable
    private Column read(int x, int z) {
        LevelChunk chunk = level.getChunk(SectionPos.blockToSectionCoord(x), SectionPos.blockToSectionCoord(z));
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos(x, 0, z);
        int y = chunk.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
        while (y >= zone.bottom() && !isNatural(chunk.getBlockState(pos.setY(y)))) {
            y--;
        }
        if (y < zone.bottom()) {
            return null;
        }
        BlockState top = chunk.getBlockState(pos.setY(y));
        BlockState above = chunk.getBlockState(pos.setY(y + 1));
        BlockState under = chunk.getBlockState(pos.setY(y - 1));
        BlockState[] deep = new BlockState[zone.height()];
        for (int i = 0; i < deep.length; i++) {
            BlockState state = chunk.getBlockState(pos.setY(zone.bottom() + i));
            deep[i] = isNatural(state) ? state : null;
        }
        Surface surface = new Surface(top, isNatural(under) ? under : top,
                above.getBlock() instanceof SnowLayerBlock ? above : null);
        return new Column(surface, !above.getFluidState().isEmpty(), deep);
    }

    private static boolean isNatural(BlockState state) {
        return state.is(NATURAL) && state.getFluidState().isEmpty();
    }
}
