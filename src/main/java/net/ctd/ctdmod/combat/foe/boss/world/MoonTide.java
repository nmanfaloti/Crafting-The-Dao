package net.ctd.ctdmod.combat.foe.boss.world;

import java.util.Set;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The world of the lord of the tide: a shoal under a thumb of water, in a sea without shore. Red gates stand in it one behind the other, towards the
 * moon, and black rocks all around. The water is drawn by the client over the ground that is laid here.
 */
final class MoonTide implements Places.Place {
    static final String KEY = "moon_tide";
    private static final int QUIET = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS;

    /** Where one can stand, and how far the ground goes, in blocks. */
    private static final int ARENA = 25;
    private static final int EDGE = 30;
    private static final int CEILING = 18;
    private static final int THICK = 2;
    /** How far under the water what stands in it begins. */
    private static final int DEEP = 6;
    /** The gates, towards the moon: how far, half of what is between their posts, and how high. */
    private static final int[][] GATES = {{34, 7, 15}, {52, 9, 20}, {76, 12, 28}};
    /** The rocks: where in degrees, how far, how high, and how wide at their foot. */
    private static final int[][] ROCKS = {{38, 46, 13, 6}, {66, 58, 21, 9}, {104, 44, 9, 5}, {142, 56, 16, 8}, {188, 48, 11, 6}, {226, 60, 23, 9}, {262, 45, 10, 5}, {304, 54, 18, 8}, {328, 42, 7, 4}};
    private static final int STONES = 20;
    /** The rock that carries a shrine. */
    private static final int SHRINE = 1;

    private static final BlockState SHOAL = Blocks.BLACK_CONCRETE.defaultBlockState();
    private static final BlockState SLATE = Blocks.POLISHED_BLACKSTONE.defaultBlockState();
    private static final BlockState[] ROCK = {Blocks.DEEPSLATE.defaultBlockState(), Blocks.BLACKSTONE.defaultBlockState(), Blocks.SMOOTH_BASALT.defaultBlockState()};
    private static final BlockState MOSS = Blocks.MOSS_BLOCK.defaultBlockState();
    private static final BlockState RED = Blocks.RED_CONCRETE.defaultBlockState();
    private static final BlockState RED_WOOD = Blocks.STRIPPED_MANGROVE_WOOD.defaultBlockState();
    private static final BlockState BLACK = Blocks.BLACK_CONCRETE.defaultBlockState();
    private static final BlockState TILE = Blocks.DEEPSLATE_TILES.defaultBlockState();
    private static final BlockState PAPER = Blocks.WHITE_WOOL.defaultBlockState();
    private static final BlockState ROPE = Blocks.HAY_BLOCK.defaultBlockState();
    private static final BlockState LAMP = Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true);
    private static final Set<Block> OWN = Set.of(Blocks.BARRIER);

    @Override
    public void build(ServerLevel level, BlockPos middle) {
        for (int x = -96; x <= 96; x += 16) {
            for (int z = -96; z <= 96; z += 16) {
                level.getChunkAt(middle.offset(x, 0, z));
            }
        }
        floor(level, middle);
        for (int[] gate : GATES) {
            gate(level, middle.offset(0, 0, -gate[0]), gate[1], gate[2]);
        }
        for (int i = 0; i < ROCKS.length; i++) {
            rock(level, on(middle, ROCKS[i][0], ROCKS[i][1]), ROCKS[i][2], ROCKS[i][3], i);
        }
        for (int i = 0; i < STONES; i++) {
            int degrees = (int) (i * 137.5) % 360;
            if (degrees > 24 && degrees < 336) {                   // nothing before the gates
                rock(level, on(middle, degrees, 30 + 8 * noise(i, 3, 7)), 1 + (int) (3 * noise(i, 5, 1)), 1.4 + 1.5 * noise(i, 9, 2), 100 + i);
            }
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

    private static void floor(ServerLevel level, BlockPos middle) {
        for (int x = -EDGE; x <= EDGE; x++) {
            for (int z = -EDGE; z <= EDGE; z++) {
                double far = Math.sqrt(x * x + z * z);
                if (far <= EDGE) {
                    for (int y = 1; y <= THICK; y++) {
                        put(level, middle.offset(x, -y, z), Math.abs(far - ARENA) < 0.6 ? SLATE : SHOAL);
                    }
                }
            }
        }
    }

    // ------------------------------------------------------------------ the gates

    /** Two posts that lean to each other, a beam through them, a roof that goes up at both ends, and a rope with papers. */
    private static void gate(ServerLevel level, BlockPos foot, int half, int high) {
        int thick = Math.max(1, half / 5);
        for (int side = -1; side <= 1; side += 2) {
            for (int y = -DEEP; y <= high; y++) {
                int lean = Math.round((1 - (float) y / high) * half * 0.18f);
                for (int x = 0; x <= thick; x++) {
                    for (int z = 0; z <= thick; z++) {
                        put(level, foot.offset(side * (half + lean + x), y, z), y < 2 ? BLACK : (x + z + y) % 7 == 0 ? RED_WOOD : RED);
                    }
                }
            }
        }
        int through = high - Math.max(3, high / 5);
        beam(level, foot.above(through), half + thick + 2, thick, RED, 0);
        beam(level, foot.above(high + 1), half + thick + 3, thick, RED, 1);
        beam(level, foot.above(high + 2), half + thick + 5, thick + 1, TILE, 2);
        for (int y = through + 1; y <= high; y++) {
            put(level, foot.offset(0, y, thick / 2), BLACK);
        }
        for (int x = -half; x <= half; x++) {                       // it hangs, the lowest in the middle
            int low = through - 1 - Math.round((1 - (float) (x * x) / (half * half)) * high * 0.10f);
            put(level, foot.offset(x, low, 0), ROPE);
            if (Math.floorMod(x, 4) == 2) {
                put(level, foot.offset(x, low - 1, 0), PAPER);
                put(level, foot.offset(x, low - 2, 0), PAPER);
            }
        }
        for (int side = -1; side <= 1; side += 2) {
            put(level, foot.offset(side * (half - 2), through - 1, thick / 2), LAMP);
        }
    }

    /** @param raised how much its ends go up, in blocks */
    private static void beam(ServerLevel level, BlockPos middle, int half, int thick, BlockState state, int raised) {
        for (int x = -half; x <= half; x++) {
            int up = Math.round(raised * (float) Math.pow(Math.abs((double) x / half), 3));
            for (int z = 0; z <= thick; z++) {
                put(level, middle.offset(x, up, z), state);
            }
        }
    }

    // ------------------------------------------------------------------ the rocks

    /** Broad, worn by the waves, with moss on what is flat. */
    private static void rock(ServerLevel level, BlockPos foot, int high, double wide, int seed) {
        int reach = Mth.ceil(wide * 1.4) + 1;
        for (int x = -reach; x <= reach; x++) {
            for (int z = -reach; z <= reach; z++) {
                int top = Integer.MIN_VALUE;
                for (int y = -DEEP; y <= high; y++) {
                    if (isRock(x, y, z, high, wide, seed)) {
                        put(level, foot.offset(x, y, z), ROCK[Math.floorMod((int) (y * 0.45 + 1.2 * Math.sin(x * 0.4 + seed) + Math.sin(z * 0.5)), ROCK.length)]);
                        top = y;
                    }
                }
                if (top > 3 && top >= high * 0.7 && noise(x / 2 + seed, z / 2, 5) < 0.75) {
                    put(level, foot.offset(x, top, z), MOSS);
                }
            }
        }
        if (seed == SHRINE) {
            shrine(level, foot.above(high + 1));
        } else if (high > 8 && seed < 100) {
            pine(level, foot.above(high + 1), 5 + (int) (3 * noise(seed, 2, 2)), seed);
        }
    }

    private static boolean isRock(int x, int y, int z, int high, double wide, int seed) {
        double up = Mth.clamp((double) y / high, 0, 1);
        double angle = Math.atan2(z, x);
        double folds = 1 + 0.18 * Math.sin(angle * 3 + seed * 1.7) + 0.10 * Math.sin(angle * 7 + seed + y * 0.3);
        // the sea ate its foot
        double eaten = y >= 0 && y < 3 && high > 5 ? 0.82 : 1;
        return Mth.length(x, z) <= wide * folds * eaten * Math.sqrt(1 - 0.72 * up * up);
    }

    private static void pine(ServerLevel level, BlockPos foot, int high, int seed) {
        double way = noise(seed, 8, 8) * Mth.TWO_PI;
        double x = 0;
        double z = 0;
        for (int y = 0; y < high; y++) {
            x += 0.7 * Math.cos(way);
            z += 0.7 * Math.sin(way);
            BlockPos at = foot.offset((int) Math.round(x), y, (int) Math.round(z));
            put(level, at, Blocks.DARK_OAK_WOOD.defaultBlockState());
            put(level, at.below(), Blocks.DARK_OAK_WOOD.defaultBlockState());
            if (y >= high - 3) {
                cloud(level, at.offset((y % 2 == 0 ? 2 : -1), 1, (y % 2 == 0 ? -1 : 2)), 3.2 - 0.4 * (y - high + 3), seed + y);
            }
        }
    }

    private static void cloud(ServerLevel level, BlockPos middle, double size, int seed) {
        int reach = Mth.ceil(size);
        for (int x = -reach; x <= reach; x++) {
            for (int z = -reach; z <= reach; z++) {
                if (Mth.length(x, z) + 0.9 * noise(x + seed, z, 4) <= size) {
                    put(level, middle.offset(x, 0, z), Blocks.SPRUCE_LEAVES.defaultBlockState().setValue(net.minecraft.world.level.block.LeavesBlock.PERSISTENT, true));
                }
            }
        }
    }

    /** A small house of the sea: dark posts, paper walls, a heavy roof. */
    private static void shrine(ServerLevel level, BlockPos foot) {
        int half = 3;
        for (int x = -half - 1; x <= half + 1; x++) {
            for (int z = -half - 1; z <= half + 1; z++) {
                put(level, foot.offset(x, -1, z), Blocks.SPRUCE_PLANKS.defaultBlockState());
                boolean corner = Math.abs(x) == half && Math.abs(z) == half;
                boolean wall = Math.max(Math.abs(x), Math.abs(z)) == half;
                for (int y = 0; y < 4 && wall; y++) {
                    put(level, foot.offset(x, y, z), corner || y == 3 ? RED : Math.floorMod(x + z, 2) == 0 && y > 0 ? Blocks.SHROOMLIGHT.defaultBlockState() : PAPER);
                }
            }
        }
        for (int step = 0; step <= half + 2; step++) {
            int wide = half + 2 - step;
            for (int x = -wide; x <= wide; x++) {
                for (int z = -wide; z <= wide; z++) {
                    put(level, foot.offset(x, 4 + step / 2, z), TILE);
                }
            }
        }
    }
}
