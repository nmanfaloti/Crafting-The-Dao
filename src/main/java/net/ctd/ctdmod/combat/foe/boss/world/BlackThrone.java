package net.ctd.ctdmod.combat.foe.boss.world;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The world of the Heavenly Demon: a black court that hangs in the void under a red eclipse. Behind it stairs go up to a throne between two horns as
 * high as towers, broken pillars stand all around, and what is left of the mountain floats further away.
 */
final class BlackThrone implements Places.Place {
    static final String KEY = "black_throne";
    private static final int QUIET = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS;

    /** Where one can stand, and how far the court goes, in blocks. */
    private static final int ARENA = 25;
    private static final int EDGE = 31;
    private static final int CEILING = 18;
    private static final int DEEP = 20;
    /** The seams of the floor, red as embers: rays and circles. */
    private static final int RAYS = 12;
    private static final int[] CIRCLES = {8, 17, 25};
    /** The pillars around the court: how far, and how high the whole ones are. */
    private static final int PILLARS = 14;
    private static final double PILLARS_FAR = 28.5;
    private static final int PILLAR_HIGH = 15;
    /** The stairs to the throne: where they begin, how many steps, and half of their width. */
    private static final int STAIRS = 28;
    private static final int STEPS = 14;
    private static final int WIDE = 8;
    private static final int BACK_HIGH = 24;
    /** The horns: how high, and how far aside of the throne they start. */
    private static final int HORNS = 46;
    private static final int HORNS_ASIDE = 12;
    private static final int ISLANDS = 11;

    private static final BlockState FLOOR = Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState();
    private static final BlockState WORN = Blocks.CRACKED_POLISHED_BLACKSTONE_BRICKS.defaultBlockState();
    private static final BlockState PLAIN = Blocks.POLISHED_BLACKSTONE.defaultBlockState();
    private static final BlockState SEAM = Blocks.RED_NETHER_BRICKS.defaultBlockState();
    private static final BlockState EMBER = Blocks.MAGMA_BLOCK.defaultBlockState();
    private static final BlockState GOLD = Blocks.GILDED_BLACKSTONE.defaultBlockState();
    private static final BlockState[] ROCK = {Blocks.BLACKSTONE.defaultBlockState(), Blocks.BASALT.defaultBlockState(), Blocks.BLACKSTONE.defaultBlockState(), Blocks.SMOOTH_BASALT.defaultBlockState()};
    private static final BlockState SHAFT = Blocks.POLISHED_BASALT.defaultBlockState();
    private static final BlockState CARPET = Blocks.RED_CONCRETE.defaultBlockState();
    private static final BlockState CLOTH = Blocks.RED_WOOL.defaultBlockState();
    private static final BlockState HORN = Blocks.OBSIDIAN.defaultBlockState();
    private static final BlockState VEIN = Blocks.CRYING_OBSIDIAN.defaultBlockState();
    private static final BlockState LAMP = Blocks.SOUL_LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true);
    private static final BlockState CHAIN = Blocks.CHAIN.defaultBlockState();
    private static final BlockState RIM = Blocks.POLISHED_BLACKSTONE_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, net.minecraft.world.level.block.state.properties.SlabType.BOTTOM);

    @Override
    public void build(ServerLevel level, BlockPos middle) {
        for (int x = -96; x <= 96; x += 16) {
            for (int z = -96; z <= 96; z += 16) {
                level.getChunkAt(middle.offset(x, 0, z));
            }
        }
        court(level, middle);
        for (int i = 0; i < PILLARS; i++) {
            double degrees = 360.0 * (i + 0.5) / PILLARS;
            if (degrees > 25 && degrees < 335) {
                pillar(level, on(middle, degrees, PILLARS_FAR), i);
            }
        }
        throne(level, middle);
        for (int side = -1; side <= 1; side += 2) {
            horn(level, middle.offset(side * HORNS_ASIDE, 0, -STAIRS - STEPS - 5), side);
        }
        for (int i = 0; i < ISLANDS; i++) {
            island(level, on(middle, 38 + i * 284.0 / (ISLANDS - 1), 50 + 24 * noise(i, 1, 1)).above((int) (26 * noise(i, 2, 2)) - 12), 3 + (int) (5 * noise(i, 3, 3)), i);
        }
        Enclosure.raise(level, middle, ARENA, CEILING, there -> false);
    }

    /** Nothing of its own is over the ground where one can stand. */
    @Override
    public void tidy(ServerLevel level, BlockPos middle) {
        for (BlockPos pos : BlockPos.betweenClosed(middle.offset(-ARENA, 0, -ARENA), middle.offset(ARENA, CEILING - 1, ARENA))) {
            if (Math.hypot(pos.getX() - middle.getX(), pos.getZ() - middle.getZ()) <= ARENA && !level.getBlockState(pos).isAir()) {
                put(level, pos.immutable(), Blocks.AIR.defaultBlockState());
            }
        }
    }

    private static void put(ServerLevel level, BlockPos pos, BlockState state) {
        level.setBlock(pos, state, QUIET);
    }

    /** @param degrees from the north, to the right */
    private static BlockPos on(BlockPos middle, double degrees, double far) {
        double angle = Math.toRadians(degrees);
        return middle.offset((int) Math.round(Math.sin(angle) * far), 0, (int) Math.round(-Math.cos(angle) * far));
    }

    /** The same place always looks the same. 0 to 1. */
    private static double noise(int a, int b, int c) {
        return Mth.frac(Math.sin(a * 127.1 + b * 311.7 + c * 74.7) * 43758.5453);
    }

    private static BlockState rock(int x, int y, int z) {
        return ROCK[(int) (noise(x, y, z) * ROCK.length)];
    }

    // ------------------------------------------------------------------ the court

    private static void court(ServerLevel level, BlockPos middle) {
        for (int x = -EDGE; x <= EDGE; x++) {
            for (int z = -EDGE; z <= EDGE; z++) {
                double far = Math.sqrt(x * x + z * z);
                if (far > EDGE - 1.6 * noise(x / 3, z / 3, 6)) {
                    continue;
                }
                put(level, middle.offset(x, -1, z), floor(x, z, far));
                // only its skin: nobody goes inside
                int bottom = (int) (3 + DEEP * Math.pow(1 - far / EDGE, 0.6) + 3 * noise(x, z, 8));
                for (int deep = 2; deep <= bottom; deep++) {
                    if (deep <= 3 || deep > bottom - 5) {
                        put(level, middle.offset(x, -deep, z), rock(x, deep, z));
                    }
                }
                if (Math.abs(far - ARENA - 2) < 0.5) {
                    put(level, middle.offset(x, 0, z), RIM);
                }
            }
        }
    }

    private static BlockState floor(int x, int z, double far) {
        if (Math.abs(x) <= 1 && z < -8) {
            return CARPET;
        }
        if (Math.abs(x) == 2 && z < -8) {
            return GOLD;
        }
        for (int circle : CIRCLES) {
            if (Math.abs(far - circle) < 0.55) {
                return noise(x, z, 2) < 0.16 ? EMBER : SEAM;
            }
        }
        double angle = Math.toDegrees(Math.atan2(x, -z)) + 360;
        double off = Math.abs((angle + 180.0 / RAYS) % (360.0 / RAYS) - 180.0 / RAYS);
        if (far > 8 && Math.toRadians(off) * far < 0.5) {
            return SEAM;
        }
        if (far < 4.4) {
            return far < 1.6 ? GOLD : PLAIN;
        }
        return noise(x, z, 4) < 0.14 ? WORN : FLOOR;
    }

    /** Some are whole and bear a lamp, the others are broken. */
    private static void pillar(ServerLevel level, BlockPos foot, int which) {
        int high = which % 3 == 1 ? 4 + (int) (6 * noise(which, 5, 5)) : PILLAR_HIGH;
        for (int x = -1; x <= 1; x++) {
            for (int z = -1; z <= 1; z++) {
                int top = high == PILLAR_HIGH ? high : high - (int) (3 * noise(x + which, z, 9));
                for (int y = 0; y <= top; y++) {
                    boolean corner = x != 0 && z != 0;
                    if (y < 2 || y > PILLAR_HIGH - 2 || !corner) {
                        put(level, foot.offset(x, y, z), y < 2 || y == PILLAR_HIGH ? PLAIN : y == 6 || y == 11 ? SEAM : SHAFT);
                    }
                }
            }
        }
        if (high == PILLAR_HIGH) {
            put(level, foot.above(high + 1), EMBER);
            for (Direction side : Direction.Plane.HORIZONTAL) {
                put(level, foot.relative(side, 2).above(high), PLAIN);
                put(level, foot.relative(side, 2).above(high - 1), CHAIN);
                put(level, foot.relative(side, 2).above(high - 2), LAMP);
            }
        }
    }

    // ------------------------------------------------------------------ the throne

    private static void throne(ServerLevel level, BlockPos middle) {
        for (int step = 0; step <= STEPS; step++) {
            int wide = WIDE - step / 5;
            for (int x = -wide; x <= wide; x++) {
                for (int y = -3; y <= step; y++) {
                    if (y > step - 3) {
                        BlockState state = Math.abs(x) <= 1 ? CARPET : Math.abs(x) == 2 ? GOLD : y == step ? FLOOR : rock(x, y, step);
                        put(level, middle.offset(x, y - 1, -STAIRS - step), state);
                    }
                }
            }
        }
        BlockPos seat = middle.offset(0, STEPS - 1, -STAIRS - STEPS);
        for (int x = -10; x <= 10; x++) {
            for (int z = 0; z <= 11; z++) {
                int under = (int) (4 + 14 * (1 - Math.hypot(x, z - 5) / 13));
                for (int y = 0; y < under; y++) {
                    put(level, seat.offset(x, -y, -z), y == 0 ? Math.abs(x) <= 1 ? CARPET : PLAIN : rock(x, y, z));
                }
            }
        }
        BlockPos chair = seat.offset(0, 1, -5);
        for (int x = -3; x <= 3; x++) {
            for (int z = 0; z <= 3; z++) {
                boolean arm = Math.abs(x) == 3;
                for (int y = 0; y <= (arm ? 3 : 1); y++) {
                    put(level, chair.offset(x, y, -z), arm ? y == 3 ? GOLD : PLAIN : y == 1 ? CLOTH : PLAIN);
                }
            }
        }
        // its back rises to a point, as a flame does
        for (int x = -6; x <= 6; x++) {
            int high = (int) (BACK_HIGH * (1 - Math.pow(Math.abs(x) / 6.6, 1.4)) + (Math.abs(x) % 2 == 0 ? 2 : 0));
            for (int y = 0; y <= high; y++) {
                BlockState state = y > high - 2 ? GOLD : x == 0 && y > 4 ? SEAM : Math.abs(x) <= 2 && y > 2 && y < 9 ? CLOTH : HORN;
                put(level, chair.offset(x, y, -4), state);
                if (Math.abs(x) < 5) {
                    put(level, chair.offset(x, Math.max(0, y - 1), -5), HORN);
                }
            }
        }
        // the black sun over it
        BlockPos sun = chair.offset(0, 13, -3);
        for (int x = -3; x <= 3; x++) {
            for (int y = -3; y <= 3; y++) {
                double far = Math.hypot(x, y);
                if (far < 3.4) {
                    put(level, sun.offset(x, y, 0), far > 2.3 ? EMBER : HORN);
                }
            }
        }
    }

    /** It goes out, up, and bends back over the throne. @param side -1 to the left */
    private static void horn(ServerLevel level, BlockPos foot, int side) {
        for (int step = 0; step <= HORNS * 2; step++) {
            double up = (double) step / (HORNS * 2);
            double x = side * (13 * Math.sin(up * Math.PI * 0.85) - 3 * up);
            double y = -8 + (HORNS + 8) * up;
            double z = 5 * up * up;
            double thick = 3.4 * Math.pow(1 - up, 0.7) + 0.4;
            int reach = Mth.ceil(thick);
            for (int a = -reach; a <= reach; a++) {
                for (int b = -reach; b <= reach; b++) {
                    if (Math.hypot(a, b) <= thick) {
                        BlockPos at = foot.offset((int) Math.round(x + a), (int) Math.round(y), (int) Math.round(z + b));
                        put(level, at, noise(at.getX(), at.getY() / 3, at.getZ()) < 0.08 ? VEIN : (int) y % 9 == 0 ? SHAFT.setValue(RotatedPillarBlock.AXIS, Direction.Axis.X) : HORN);
                    }
                }
            }
        }
    }

    private static void island(ServerLevel level, BlockPos middle, int size, int seed) {
        for (int x = -size; x <= size; x++) {
            for (int z = -size; z <= size; z++) {
                double far = Math.hypot(x, z) / (size * (0.8 + 0.3 * noise(x / 2 + seed, z / 2, 5)));
                if (far > 1) {
                    continue;
                }
                int bottom = (int) (2 + size * 1.8 * (1 - far));
                for (int y = 0; y <= bottom; y++) {
                    put(level, middle.offset(x, -y, z), noise(x + seed, y, z) < 0.05 ? EMBER : rock(x + seed, y, z));
                }
            }
        }
        if (seed % 2 == 0) {
            for (int y = 1; y <= 4 + seed; y++) {
                put(level, middle.above(y), SHAFT);
            }
        }
    }
}
