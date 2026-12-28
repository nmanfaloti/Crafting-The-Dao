package net.ctd.ctdmod.worldgen.landmark;

import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.WorldgenRandom;
import net.minecraft.world.level.levelgen.structure.Structure;

/**
 * The ground before it exists, to choose where to build. The search reads the height the terrain is drawn from, quick but a few blocks
 * off; what is chosen is then measured for good.
 */
final class Terrain {
    /** Lowest ground that is not a shore. */
    static final int DRY = 64;
    private static final int AROUND = 56;
    private static final int TRIES = 70;
    private static final int UNEVEN = 6;
    private static final int VOID = 22;
    private static final int CLIFF = 16;
    private static final int LONGEST = 58;
    private static final int SHORTEST = 22;
    private static final int STAIRS = 34;
    private static final int LOWEST_SKY = 190;
    private static final int HIGHEST_SKY = 262;

    record Spot(BlockPos at, Direction out) {
    }

    record Gap(BlockPos from, BlockPos to) {
    }

    /** @param heights where one walks, for each step from the foot */
    record Slope(BlockPos foot, Direction up, int[] heights) {
    }

    private final Structure.GenerationContext context;
    private final WorldgenRandom random;

    Terrain(Structure.GenerationContext context) {
        this.context = context;
        this.random = context.random();
    }

    private int rough(BlockPos at) {
        return rough(at.getX(), at.getZ());
    }

    private int rough(int x, int z) {
        return Mth.floor(128 + 128 * context.randomState().router().depth().compute(new DensityFunction.SinglePointContext(x, 128, z)));
    }

    /** The highest block of ground. */
    BlockPos surface(int x, int z) {
        return new BlockPos(x, context.chunkGenerator().getFirstOccupiedHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG, context.heightAccessor(), context.randomState()), z);
    }

    private BlockPos surface(BlockPos at) {
        return surface(at.getX(), at.getZ());
    }

    private BlockPos anywhere() {
        return context.chunkPos().getMiddleBlockPosition(0).offset(random.nextInt(2 * AROUND + 1) - AROUND, 0, random.nextInt(2 * AROUND + 1) - AROUND);
    }

    Optional<BlockPos> flat(int half) {
        BlockPos best = null;
        int least = UNEVEN + 1;
        for (int i = 0; i < TRIES; i++) {
            BlockPos at = anywhere();
            int low = Integer.MAX_VALUE;
            int high = Integer.MIN_VALUE;
            for (int x = -1; x <= 1; x++) {
                for (int z = -1; z <= 1; z++) {
                    int y = rough(at.offset(x * half, 0, z * half));
                    low = Math.min(low, y);
                    high = Math.max(high, y);
                }
            }
            if (low > DRY && high - low < least) {
                least = high - low;
                best = at;
            }
        }
        return Optional.ofNullable(best).map(this::surface).filter(at -> at.getY() >= DRY);
    }

    Optional<Spot> cliff() {
        for (int i = 0; i < TRIES * 3; i++) {
            BlockPos at = anywhere();
            int y = rough(at);
            for (Direction out : Direction.Plane.HORIZONTAL) {
                if (y < DRY + CLIFF || rough(at.relative(out, 14)) > y - CLIFF || Math.abs(rough(at.relative(out, -7)) - y) > 5) {
                    continue;
                }
                BlockPos edge = surface(at);
                for (int step = 1; step < 14; step++) {
                    BlockPos next = surface(at.relative(out, step));
                    if (next.getY() < edge.getY() - 2 && surface(at.relative(out, step + 2)).getY() < edge.getY() - 7) {
                        if (isWalled(edge, out)) {
                            break;
                        }
                        return Optional.of(new Spot(edge, out));
                    }
                    edge = next;
                }
            }
        }
        return Optional.empty();
    }

    /** Whether the mountain goes on up right behind, or beside: one would have to cut into it. */
    private boolean isWalled(BlockPos edge, Direction out) {
        Direction side = out.getClockWise();
        for (int across = -6; across <= 6; across += 6) {
            if (surface(edge.relative(out, -6).relative(side, across)).getY() > edge.getY() + 4) {
                return true;
            }
        }
        return false;
    }

    Optional<BlockPos> pillar() {
        for (int i = 0; i < TRIES; i++) {
            BlockPos top = anywhere();
            for (int climbed = 0; climbed < 12; climbed++) {
                BlockPos higher = top;
                for (Direction side : Direction.Plane.HORIZONTAL) {
                    if (rough(top.relative(side, 4)) > rough(higher)) {
                        higher = top.relative(side, 4);
                    }
                }
                if (higher == top) {
                    break;
                }
                top = higher;
            }
            int y = rough(top);
            BlockPos chosen = top;
            if (Direction.Plane.HORIZONTAL.stream().filter(side -> rough(chosen.relative(side, 20)) < y - VOID).count() >= 3) {
                return Optional.of(surface(top));
            }
        }
        return Optional.empty();
    }

    Optional<BlockPos> sky(int half) {
        BlockPos at = anywhere();
        int high = rough(at);
        for (Direction side : Direction.Plane.HORIZONTAL) {
            high = Math.max(high, Math.max(rough(at.relative(side, half)), rough(at.relative(side, half / 2))));
        }
        return Optional.of(at.atY(Mth.clamp(high + 34 + random.nextInt(12), LOWEST_SKY, HIGHEST_SKY)));
    }

    /** @param deep how far under the bridge the ground must be, at least */
    Optional<Gap> gap(int deep) {
        for (int i = 0; i < TRIES; i++) {
            BlockPos from = anywhere();
            Direction way = random.nextBoolean() ? Direction.EAST : Direction.SOUTH;
            int start = rough(from);
            if (start < DRY + 6) {
                continue;
            }
            int lowest = start;
            for (int step = 6; step <= LONGEST; step += 2) {
                int y = rough(from.relative(way, step));
                if (step >= SHORTEST && Math.abs(y - start) <= 4 && lowest <= Math.min(y, start) - deep) {
                    BlockPos a = surface(from);
                    BlockPos b = surface(from.relative(way, step));
                    BlockPos middle = surface(from.relative(way, step / 2));
                    if (Math.abs(a.getY() - b.getY()) <= 6 && middle.getY() < Math.min(a.getY(), b.getY()) - deep + 3) {
                        return Optional.of(new Gap(a, b));
                    }
                }
                lowest = Math.min(lowest, y);
            }
        }
        return Optional.empty();
    }

    Optional<Slope> slope() {
        for (int i = 0; i < TRIES * 2; i++) {
            BlockPos foot = anywhere();
            Direction up = Direction.Plane.HORIZONTAL.getRandomDirection(random);
            int last = rough(foot);
            int rise = rough(foot.relative(up, STAIRS)) - last;
            if (last < DRY + 2 || rise < 13 || rise > STAIRS - 6) {
                continue;
            }
            boolean even = true;
            for (int step = 2; step <= STAIRS && even; step += 2) {
                int y = rough(foot.relative(up, step));
                even = y >= last - 1 && y <= last + 4;
                last = y;
            }
            if (even) {
                return Optional.of(new Slope(surface(foot), up, steps(foot, up)));
            }
        }
        return Optional.empty();
    }

    /** Never down, and never more than one block at a time. */
    private int[] steps(BlockPos foot, Direction up) {
        int[] heights = new int[STAIRS];
        heights[0] = surface(foot).getY();
        for (int step = 1; step < STAIRS; step++) {
            heights[step] = Mth.clamp(surface(foot.relative(up, step)).getY(), heights[step - 1], heights[step - 1] + 1);
        }
        return heights;
    }
}
