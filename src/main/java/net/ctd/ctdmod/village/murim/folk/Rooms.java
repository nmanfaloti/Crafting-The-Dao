package net.ctd.ctdmod.village.murim.folk;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.village.murim.furniture.Seat;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

/**
 * What there is to use in a house, as it is now.
 *
 * @param counters where things are sold
 * @param court    where people can stand in rows under the sky, from the back
 */
public record Rooms(List<BlockPos> seats, List<BlockPos> beds, List<BlockPos> court, List<BlockPos> counters) {
    static final Rooms NONE = new Rooms(List.of(), List.of(), List.of(), List.of());
    private static final TagKey<Block> COUNTERS = TagKey.create(Registries.BLOCK, ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "murim_counters"));
    /** Between two people in a row, and between two rows. */
    private static final int APART = 3;
    /** Half of the widest row, in people. */
    private static final int WIDE = 1;
    private static final int ROWS = 4;
    /** How far around someone it must be open for the middle of the court to be there. */
    private static final int OPEN = 4;
    /** How much higher or lower than the ground a court may be. */
    private static final int STEP = 2;
    /** How high a dirt path is: one stands on it too. */
    private static final double PATH = 15 / 16.0;

    static Rooms of(Level level, House house) {
        BoundingBox box = house.box();
        List<BlockPos> seats = new ArrayList<>();
        List<BlockPos> beds = new ArrayList<>();
        List<BlockPos> counters = new ArrayList<>();
        for (BlockPos pos : BlockPos.betweenClosed(box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ())) {
            BlockState state = level.getBlockState(pos);
            if (state.getBlock() instanceof BedBlock) {
                if (state.getValue(BedBlock.PART) == BedPart.HEAD) {
                    beds.add(pos.immutable());
                }
            } else if (state.is(COUNTERS)) {
                counters.add(pos.immutable());
            } else if (Seat.isSeat(level, pos)) {
                seats.add(pos.immutable());
            }
        }
        return new Rooms(seats, beds, court(level, house), counters);
    }

    private static List<BlockPos> court(Level level, House house) {
        BoundingBox box = house.box();
        Map<Long, BlockPos> open = new HashMap<>();
        for (int x = box.minX() + 1; x < box.maxX(); x++) {
            for (int z = box.minZ() + 1; z < box.maxZ(); z++) {
                BlockPos top = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, new BlockPos(x, 0, z));
                if (Math.abs(top.getY() - house.ground() - 1) <= STEP && isRoom(level, top)) {
                    open.put(BlockPos.asLong(x, 0, z), top);
                }
            }
        }
        Optional<BlockPos> middle = open.values().stream().max(Comparator.<BlockPos>comparingInt(pos -> around(open, pos)).thenComparing(Comparator.naturalOrder()));
        if (middle.isEmpty()) {
            return List.of();
        }
        Direction back = house.front().getOpposite();
        List<BlockPos> rows = new ArrayList<>();
        for (int row = ROWS / 2; row >= -ROWS / 2; row--) {
            for (int side = -WIDE; side <= WIDE; side++) {
                BlockPos at = middle.get().relative(back, row * APART).relative(back.getClockWise(), side * APART);
                Optional.ofNullable(open.get(BlockPos.asLong(at.getX(), 0, at.getZ()))).filter(pos -> pos.getY() == middle.get().getY()).ifPresent(rows::add);
            }
        }
        return rows;
    }

    private static int around(Map<Long, BlockPos> open, BlockPos pos) {
        int count = 0;
        for (int x = -OPEN; x <= OPEN; x++) {
            for (int z = -OPEN; z <= OPEN; z++) {
                BlockPos other = open.get(BlockPos.asLong(pos.getX() + x, 0, pos.getZ() + z));
                count += other != null && other.getY() == pos.getY() ? 1 : 0;
            }
        }
        return count;
    }

    /** Whether someone can stand there. */
    public static boolean isRoom(Level level, BlockPos pos) {
        double floor = level.getBlockState(pos.below()).getCollisionShape(level, pos.below()).max(Direction.Axis.Y);
        return floor >= PATH && floor <= 1 && level.getFluidState(pos).isEmpty() && level.getBlockState(pos).getCollisionShape(level, pos).isEmpty()
                && level.getBlockState(pos.above()).getCollisionShape(level, pos.above()).isEmpty();
    }

    /** The nearest place over or under this one where someone can stand. */
    public static Optional<BlockPos> stand(Level level, BlockPos pos) {
        for (int i = 0; i <= 2 * STEP; i++) {
            BlockPos at = pos.above(i % 2 == 0 ? i / 2 : -(i / 2 + 1));
            if (isRoom(level, at)) {
                return Optional.of(at);
            }
        }
        return Optional.empty();
    }
}
