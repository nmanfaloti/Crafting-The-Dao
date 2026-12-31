package net.ctd.ctdmod.combat.foe.boss.world;

import java.util.Set;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.synth.SimplexNoise;

/**
 * The Yang: a plain after the battle. Seven standards as high as towers stand around the place where one fights, and hills close the field.
 * The spears planted between them are not blocks: see {@code client/boss/SunsetSky}.
 */
final class SunsetField implements Places.Place {
    static final String KEY = "sunset_field";
    private static final int QUIET = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS;
    private static final long SEED = 7;

    /** Where one can stand, how far it is flat, and how far the ground goes, in blocks. */
    private static final int ARENA = 25;
    private static final double FLAT = 45;
    private static final int EDGE = 78;
    private static final int DEEP = 4;
    private static final int CEILING = 18;
    /** The hills: how high at the edge of the world, and how much higher some are. */
    private static final double RISES = 5;
    private static final double ROLLS = 5;
    /** The seven standards: how far, how high, and the cloth of each. */
    private static final int STANDARDS = 7;
    private static final double AWAY = 32;
    private static final int HIGH = 19;
    private static final int LONG = 9;
    private static final int DROPS = 6;
    /** Watchtowers on the hills: where, in degrees. */
    private static final int[] TOWERS = {62, 118, 205, 335};
    private static final double POSTS = 56;
    private static final int TOWER = 9;

    private static final BlockState RED = Blocks.RED_WOOL.defaultBlockState();
    private static final BlockState DARK = Blocks.NETHER_WART_BLOCK.defaultBlockState();
    private static final BlockState GOLD = Blocks.GOLD_BLOCK.defaultBlockState();
    private static final BlockState POLE = Blocks.STRIPPED_DARK_OAK_LOG.defaultBlockState();
    private static final BlockState WOOD = Blocks.DARK_OAK_PLANKS.defaultBlockState();
    /** All that belongs over the ground of the arena. */
    private static final Set<Block> OWN = Set.of(Blocks.BARRIER, Blocks.RED_WOOL, Blocks.NETHER_WART_BLOCK, Blocks.GOLD_BLOCK, Blocks.STRIPPED_DARK_OAK_LOG);

    @Override
    public void build(ServerLevel level, BlockPos middle) {
        SimplexNoise noise = new SimplexNoise(RandomSource.create(SEED));
        RandomSource random = RandomSource.create(SEED);
        for (int x = -80; x <= 80; x += 16) {
            for (int z = -80; z <= 80; z += 16) {
                level.getChunkAt(middle.offset(x, 0, z));
            }
        }
        for (int x = -EDGE; x <= EDGE; x++) {
            for (int z = -EDGE; z <= EDGE; z++) {
                double far = Math.sqrt(x * x + z * z);
                if (far <= EDGE) {
                    column(level, middle.offset(x, 0, z), x, z, far, noise, random);
                }
            }
        }
        for (int i = 0; i < STANDARDS; i++) {
            // none of them stands before the sun, that goes down to the north
            standard(level, middle, Mth.TWO_PI * (i + 0.5) / STANDARDS);
        }
        for (int degrees : TOWERS) {
            double angle = Math.toRadians(degrees);
            int x = Mth.floor(Math.sin(angle) * POSTS), z = Mth.floor(-Math.cos(angle) * POSTS);
            tower(level, middle.offset(x, hill(x, z, Math.sqrt(x * x + z * z), noise), z));
        }
        Enclosure.raise(level, middle, ARENA, CEILING, there -> !OWN.contains(there.getBlock()));
    }

    /** Someone may have left something there. */
    @Override
    public void tidy(ServerLevel level, BlockPos middle) {
        for (BlockPos pos : BlockPos.betweenClosed(middle.offset(-ARENA, 0, -ARENA), middle.offset(ARENA, CEILING - 1, ARENA))) {
            BlockState there = level.getBlockState(pos);
            if (!there.isAir() && !OWN.contains(there.getBlock()) && pos.distSqr(middle.atY(pos.getY())) <= ARENA * ARENA) {
                put(level, pos.immutable(), Blocks.AIR.defaultBlockState());
            }
        }
    }

    private static void put(ServerLevel level, BlockPos pos, BlockState state) {
        level.setBlock(pos, state, QUIET);
    }

    /** How high the ground is over that of the arena, in blocks. */
    private static int hill(int x, int z, double far, SimplexNoise noise) {
        double t = Mth.clamp((far - FLAT) / (EDGE - 8 - FLAT), 0, 1);
        double smooth = t * t * (3 - 2 * t);
        return (int) Math.round(smooth * (RISES + ROLLS * noise.getValue(x * 0.035, z * 0.035)));
    }

    private static void column(ServerLevel level, BlockPos feet, int x, int z, double far, SimplexNoise noise, RandomSource random) {
        int high = hill(x, z, far, noise);
        double worn = noise.getValue(x * 0.055 + 40, z * 0.055) + 0.5 * noise.getValue(x * 0.17, z * 0.17 + 40);
        // it was trodden down where they fought
        double trodden = worn + 0.75 * (1 - Math.min(1, far / FLAT));
        boolean grass = trodden < 0.42;
        BlockState skin = trodden > 1.15 ? Blocks.PACKED_MUD.defaultBlockState() : trodden > 0.75 ? Blocks.COARSE_DIRT.defaultBlockState()
                : grass ? Blocks.GRASS_BLOCK.defaultBlockState() : Blocks.ROOTED_DIRT.defaultBlockState();
        for (int y = -DEEP; y < high; y++) {
            put(level, feet.above(y), y == high - 1 ? skin : Blocks.DIRT.defaultBlockState());
        }
        if (grass && far > ARENA + 2.5 && random.nextFloat() < 0.32f) {
            put(level, feet.above(high), Blocks.SHORT_GRASS.defaultBlockState());
        }
    }

    /** A pole with a golden point, and a long cloth that the wind holds out, torn at its end. */
    private static void standard(ServerLevel level, BlockPos middle, double angle) {
        BlockPos foot = middle.offset((int) Math.round(Math.sin(angle) * AWAY), 0, (int) Math.round(-Math.cos(angle) * AWAY));
        for (int x = -1; x <= 1; x++) {
            for (int z = -1; z <= 1; z++) {
                put(level, foot.offset(x, 0, z), x == 0 && z == 0 ? POLE : Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState());
            }
        }
        for (int y = 0; y < HIGH; y++) {
            put(level, foot.above(y), y == HIGH - 4 || y == 3 ? GOLD : POLE);
        }
        put(level, foot.above(HIGH), GOLD);
        put(level, foot.above(HIGH + 1), GOLD);
        put(level, foot.above(HIGH + 2), Blocks.LIGHTNING_ROD.defaultBlockState());
        // along the circle, all the same way as the wind turns around the field
        double alongX = Math.cos(angle), alongZ = Math.sin(angle);
        for (int i = 1; i <= LONG; i++) {
            double wave = 1.3 * Math.sin(i * 0.75) * i / LONG;
            int x = (int) Math.round(alongX * i + alongZ * wave), z = (int) Math.round(alongZ * i - alongX * wave);
            for (int down = 0; down < DROPS; down++) {
                // two tails
                boolean torn = i >= LONG - 2 && Math.abs(down - 2.5) < i - LONG + 2.6;
                if (!torn) {
                    boolean border = down == 0 || down == DROPS - 1;
                    boolean sign = !border && i >= 3 && i <= 5 && (i == 4 || down == 2);
                    put(level, foot.offset(x, HIGH - 5 - down - i / 4, z), sign ? GOLD : border ? DARK : RED);
                }
            }
        }
    }

    /** Four legs, a floor, a railing and a small roof. */
    private static void tower(ServerLevel level, BlockPos foot) {
        for (int x = -2; x <= 2; x++) {
            for (int z = -2; z <= 2; z++) {
                int edge = Math.max(Math.abs(x), Math.abs(z));
                boolean corner = Math.abs(x) == 2 && Math.abs(z) == 2;
                if (corner) {
                    for (int y = -3; y < TOWER + 4; y++) {
                        put(level, foot.offset(x, y, z), POLE);
                    }
                }
                put(level, foot.offset(x, TOWER, z), WOOD);
                if (edge == 2 && !corner) {
                    put(level, foot.offset(x, TOWER + 1, z), Blocks.DARK_OAK_FENCE.defaultBlockState());
                    put(level, foot.offset(x, TOWER / 2, z), Blocks.DARK_OAK_SLAB.defaultBlockState());
                }
            }
        }
        for (int step = 0; step < 4; step++) {
            for (int x = step - 3; x <= 3 - step; x++) {
                for (int z = step - 3; z <= 3 - step; z++) {
                    put(level, foot.offset(x, TOWER + 4 + step, z), step == 3 ? GOLD : RED);
                }
            }
        }
        put(level, foot.above(TOWER + 1), Blocks.CAMPFIRE.defaultBlockState());
    }
}
