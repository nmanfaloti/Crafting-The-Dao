package net.ctd.ctdmod.combat.foe.boss.world;

import net.ctd.ctdmod.skill.art.score.Halves;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.Set;

/**
 * The world of the master of the two inks: a lake without shore, black on one half and white on the other, and rocks that come straight out of it with
 * bent pines on their tops. The water itself is drawn by the client over the ground that is laid here.
 */
final class InkLake implements Places.Place {
    static final String KEY = "ink_lake";
    private static final int QUIET = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS;

    /** Where one can stand, and how far the ground goes, in blocks. */
    private static final int ARENA = 25;
    private static final int EDGE = 30;
    private static final int CEILING = 18;
    private static final int THICK = 2;
    /** How far under the water the rocks begin. */
    private static final int DEEP = 6;
    /** The rocks: where in degrees, how far, how high, and how wide at their foot. */
    private static final int[][] ROCKS = {{-8, 58, 46, 9}, {-34, 47, 26, 6}, {24, 50, 32, 7}, {62, 62, 40, 9}, {98, 44, 18, 5}, {128, 60, 34, 8}, {166, 52, 24, 7}, {-158, 64, 44, 9}, {-124, 45, 20, 5}, {-88, 60, 36, 8}, {-62, 70, 50, 10}};
    /** Low stones between them, close to the shore of the fight. */
    private static final int STONES = 22;
    /** The one that carries a pavilion. */
    private static final int PAVILION = 2;

    private static final BlockState BLACK = Blocks.BLACK_CONCRETE.defaultBlockState();
    private static final BlockState WHITE = Blocks.WHITE_CONCRETE.defaultBlockState();
    private static final BlockState[] ROCK = {Blocks.BLACKSTONE.defaultBlockState(), Blocks.BASALT.defaultBlockState(), Blocks.SMOOTH_BASALT.defaultBlockState(), Blocks.DEEPSLATE.defaultBlockState(), Blocks.TUFF.defaultBlockState(), Blocks.ANDESITE.defaultBlockState()};
    private static final BlockState SNOW = Blocks.CALCITE.defaultBlockState();
    private static final BlockState BARK = Blocks.POLISHED_BLACKSTONE.defaultBlockState();
    private static final BlockState NEEDLES = Blocks.BLACK_WOOL.defaultBlockState();
    private static final BlockState PALE_NEEDLES = Blocks.GRAY_WOOL.defaultBlockState();
    private static final BlockState PILLAR = Blocks.QUARTZ_PILLAR.defaultBlockState();
    private static final BlockState TILE = Blocks.DEEPSLATE_TILES.defaultBlockState();
    /** All that belongs over the ground, where one stands. */
    private static final Set<Block> OWN = Set.of(Blocks.BARRIER);

    @Override
    public void build(ServerLevel level, BlockPos middle) {
        for (int x = -96; x <= 96; x += 16) {
            for (int z = -96; z <= 96; z += 16) {
                level.getChunkAt(middle.offset(x, 0, z));
            }
        }
        floor(level, middle);
        for (int i = 0; i < ROCKS.length; i++) {
            rock(level, on(middle, ROCKS[i][0], ROCKS[i][1]), ROCKS[i][2], ROCKS[i][3], i);
        }
        for (int i = 0; i < STONES; i++) {
            BlockPos at = on(middle, (int) (i * 137.5), 30 + 9 * noise(i, 3, 7));
            rock(level, at, 1 + (int) (4 * noise(i, 5, 1)), 1.4 + 1.6 * noise(i, 9, 2), 100 + i);
        }
        Enclosure.raise(level, middle, ARENA, CEILING, there -> false);
    }

    /** Someone may have left something there. */
    @Override
    public void tidy(ServerLevel level, BlockPos middle) {
        for (BlockPos pos : BlockPos.betweenClosed(middle.offset(-ARENA, 0, -ARENA), middle.offset(ARENA, CEILING - 1, ARENA))) {
            BlockState there = level.getBlockState(pos);
            if (!there.isAir() && !OWN.contains(there.getBlock())) {
                put(level, pos.immutable(), Blocks.AIR.defaultBlockState());
            }
        }
    }

    private static void put(ServerLevel level, BlockPos pos, BlockState state) {
        level.setBlock(pos, state, QUIET);
    }

    /** @param degrees from the north, to the right */
    private static BlockPos on(BlockPos middle, int degrees, double far) {
        double angle = Math.toRadians(degrees);
        return middle.offset(Mth.floor(Math.sin(angle) * far), 0, Mth.floor(-Math.cos(angle) * far));
    }

    /** The same place always looks the same. 0 to 1. */
    private static double noise(int a, int b, int c) {
        return Mth.frac(Math.sin(a * 127.1 + b * 311.7 + c * 74.7) * 43758.5453);
    }

    /** Under the water: the two halves again, for who does not see it. */
    private static void floor(ServerLevel level, BlockPos middle) {
        Vec3 centre = middle.below().getCenter();
        for (int x = -EDGE; x <= EDGE; x++) {
            for (int z = -EDGE; z <= EDGE; z++) {
                if (x * x + z * z > EDGE * EDGE) {
                    continue;
                }
                boolean white = x * x + z * z <= ARENA * ARENA && Halves.isWhite(centre, ARENA, 0, centre.add(x, 0, z));
                for (int y = 1; y <= THICK; y++) {
                    put(level, middle.offset(x, -y, z), white ? WHITE : BLACK);
                }
            }
        }
    }

    // ------------------------------------------------------------------ the rocks

    /** Steep, narrower in places, darker towards its foot; what is flat on it is white. */
    private static void rock(ServerLevel level, BlockPos foot, int high, double wide, int seed) {
        int reach = Mth.ceil(wide * 1.5) + 1;
        for (int x = -reach; x <= reach; x++) {
            for (int z = -reach; z <= reach; z++) {
                int top = Integer.MIN_VALUE;
                for (int y = -DEEP; y <= high; y++) {
                    if (isRock(x, y, z, high, wide, seed)) {
                        put(level, foot.offset(x, y, z), stone(x, y, z, high, seed));
                        top = y;
                    } else if (top == y - 1 && y > 3 && noise(Math.floorDiv(x, 2) + seed, Math.floorDiv(z, 2), 5) < 0.4) {
                        put(level, foot.offset(x, top, z), SNOW);
                    }
                }
                if (top == high && high > 6) {
                    put(level, foot.offset(x, top, z), SNOW);
                }
            }
        }
        if (seed == PAVILION) {
            pavilion(level, foot.above(high + 1));
        } else if (high > 10) {
            pine(level, foot.above(high + 1), 6 + (int) (4 * noise(seed, 2, 2)), seed);
            BlockPos ledge = foot.offset((int) (wide * (noise(seed, 1, 4) > 0.5 ? 0.9 : -0.9)), 0, 0);
            for (int y = high; y > high / 3; y--) {
                if (!level.getBlockState(ledge.above(y)).isAir()) {
                    pine(level, ledge.above(y + 1), 5, seed + 40);
                    break;
                }
            }
        }
    }

    private static boolean isRock(int x, int y, int z, int high, double wide, int seed) {
        double up = Mth.clamp((double) y / high, 0, 1);
        double angle = Math.atan2(z, x);
        // it leans, and its sides go in and out in long folds
        double lean = 1.6 * Math.sin(up * 2.6 + seed);
        double far = Mth.length(x - lean * Math.cos(seed), z - lean * Math.sin(seed));
        double folds = 1 + 0.17 * Math.sin(angle * 3 + seed * 1.7 + y * 0.05) + 0.10 * Math.sin(angle * 7 + seed) + 0.08 * Math.sin(y * 0.45 + seed);
        double narrow = high < 7 ? Math.sqrt(1 - 0.8 * up * up) : 1.12 - 0.62 * Math.pow(up, 1.3) + 0.10 * Math.sin(up * 11 + seed);
        return far <= wide * folds * narrow;
    }

    private static BlockState stone(int x, int y, int z, int high, int seed) {
        double pale = (double) Math.max(0, y) / Math.max(high, 12) * 4.2 + 1.8 * noise(x / 2 + seed, y / 5, z / 2) - 0.4;
        return ROCK[Mth.clamp((int) pale, 0, ROCK.length - 1)];
    }

    /** A bent trunk under flat clouds of needles. */
    private static void pine(ServerLevel level, BlockPos foot, int high, int seed) {
        double way = noise(seed, 8, 8) * Mth.TWO_PI;
        double x = 0;
        double z = 0;
        for (int y = 0; y < high; y++) {
            double bend = 0.75 * Math.sin(y * 0.9 + seed);
            x += Math.cos(way) * bend;
            z += Math.sin(way) * bend;
            BlockPos at = foot.offset((int) Math.round(x), y, (int) Math.round(z));
            put(level, at, BARK);
            put(level, at.below(), BARK);
            if (y >= high / 2 && (y - high / 2) % 2 == 0) {
                double off = (y / 2 % 2 == 0 ? 1 : -1) * (y == high - 1 ? 0 : 2);
                cloud(level, at.offset((int) Math.round(Math.sin(way) * off), 1, (int) Math.round(-Math.cos(way) * off)), 3.4 - 0.3 * (y - high / 2.0), seed + y);
            }
        }
        cloud(level, foot.offset((int) Math.round(x), high, (int) Math.round(z)), 2.4, seed);
    }

    private static void cloud(ServerLevel level, BlockPos middle, double size, int seed) {
        int reach = Mth.ceil(size);
        for (int x = -reach; x <= reach; x++) {
            for (int z = -reach; z <= reach; z++) {
                double far = Mth.length(x, z) + 0.9 * noise(x + seed, z, 4);
                if (far <= size) {
                    put(level, middle.offset(x, 0, z), NEEDLES);
                    if (far <= size - 1.5) {
                        put(level, middle.offset(x, 1, z), noise(x, z, seed) < 0.35 ? PALE_NEEDLES : NEEDLES);
                    }
                }
            }
        }
    }

    /** Four white pillars under a black roof whose corners go up. */
    private static void pavilion(ServerLevel level, BlockPos foot) {
        int half = 3;
        square(level, foot.below(), half + 1, WHITE);
        for (int y = 0; y < 5; y++) {
            for (int x = -half; x <= half; x += 2 * half) {
                for (int z = -half; z <= half; z += 2 * half) {
                    put(level, foot.offset(x, y, z), PILLAR);
                }
            }
        }
        for (int step = 0; step <= half + 2; step++) {
            square(level, foot.above(5 + step), half + 2 - step, TILE);
        }
        for (int x = -1; x <= 1; x += 2) {
            for (int z = -1; z <= 1; z += 2) {
                put(level, foot.offset(x * (half + 3), 6, z * (half + 3)), TILE);
            }
        }
        put(level, foot.above(8 + half), WHITE);
    }

    private static void square(ServerLevel level, BlockPos middle, int half, BlockState state) {
        for (int x = -half; x <= half; x++) {
            for (int z = -half; z <= half; z++) {
                put(level, middle.offset(x, 0, z), state);
            }
        }
    }
}
