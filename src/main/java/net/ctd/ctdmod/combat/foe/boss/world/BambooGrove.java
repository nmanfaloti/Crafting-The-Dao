package net.ctd.ctdmod.combat.foe.boss.world;

import java.util.Set;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.BambooStalkBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BambooLeaves;
import net.minecraft.world.level.levelgen.synth.SimplexNoise;

/** The Peng: a clearing at night, in a forest of bamboo so thick that nothing is seen of what waits in it. */
final class BambooGrove implements Places.Place {
    static final String KEY = "bamboo_grove";
    private static final int QUIET = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS;
    private static final long SEED = 5;

    /** Where one can stand, where the bamboo starts, and how far the ground goes, in blocks. */
    private static final int ARENA = 25;
    private static final double GROVE = 27.5;
    private static final int EDGE = 50;
    private static final int DEEP = 4;
    private static final int CEILING = 18;
    /** The bamboo: how high, and how much of the ground has some, at the edge of the clearing and farther. */
    private static final int LOWEST = 10;
    private static final int HIGHER = 13;
    private static final double THIN = 0.14;
    private static final double THICK = 0.55;
    private static final double THICKENS = 11;
    /** The old floor of the duels, and the four gashes a tiger left in it. */
    private static final int FLOOR = 9;
    private static final int GASHES = 4;
    private static final double APART = 3;
    private static final int LANTERNS = 6;
    /** All that belongs over the ground. */
    private static final Set<Block> OWN = Set.of(Blocks.BARRIER, Blocks.BAMBOO, Blocks.SHORT_GRASS, Blocks.FERN, Blocks.MOSS_CARPET, Blocks.COBBLED_DEEPSLATE_WALL, Blocks.LANTERN, Blocks.MOSSY_COBBLESTONE, Blocks.STONE);

    @Override
    public void build(ServerLevel level, BlockPos middle) {
        SimplexNoise noise = new SimplexNoise(RandomSource.create(SEED));
        RandomSource random = RandomSource.create(SEED);
        for (int x = -64; x <= 64; x += 16) {
            for (int z = -64; z <= 64; z += 16) {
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
        for (int i = 0; i < LANTERNS; i++) {
            double angle = Mth.TWO_PI * (i + 0.5) / LANTERNS;
            BlockPos foot = middle.offset(Mth.floor(Math.cos(angle) * (ARENA + 1.4)), 0, Mth.floor(Math.sin(angle) * (ARENA + 1.4)));
            put(level, foot, Blocks.COBBLED_DEEPSLATE_WALL.defaultBlockState());
            put(level, foot.above(), Blocks.LANTERN.defaultBlockState());
        }
        Enclosure.raise(level, middle, ARENA, CEILING, there -> there.is(Blocks.SHORT_GRASS) || there.is(Blocks.FERN) || there.is(Blocks.MOSS_CARPET));
    }

    /** Plants may have grown over the ground. */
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

    private static void column(ServerLevel level, BlockPos feet, int x, int z, double far, SimplexNoise noise, RandomSource random) {
        for (int deep = 2; deep <= DEEP; deep++) {
            put(level, feet.below(deep), Blocks.DIRT.defaultBlockState());
        }
        double kind = noise.getValue(x * 0.11, z * 0.11);
        if (far <= FLOOR + 1.2 * noise.getValue(x * 0.3, z * 0.3)) {
            put(level, feet.below(), floor(x, z, kind));
            return;
        }
        put(level, feet.below(), (kind > 0.6 ? Blocks.MOSS_BLOCK : kind < -0.5 ? Blocks.COARSE_DIRT : Blocks.GRASS_BLOCK).defaultBlockState());
        if (far < GROVE) {
            float plant = random.nextFloat();
            if (plant < 0.10f) {
                put(level, feet, (kind > 0.6 ? Blocks.MOSS_CARPET : plant < 0.03f ? Blocks.FERN : Blocks.SHORT_GRASS).defaultBlockState());
            }
        } else if (random.nextDouble() < Mth.clampedLerp(THIN, THICK, (far - GROVE) / THICKENS)) {
            stalk(level, feet, LOWEST + random.nextInt(HIGHER));
        }
    }

    /** Old stone, torn by four claws as long as the floor. */
    private static BlockState floor(int x, int z, double kind) {
        double across = x * 0.94 + z * 0.34;
        double along = z * 0.94 - x * 0.34;
        for (int gash = 0; gash < GASHES; gash++) {
            double off = (gash - (GASHES - 1) / 2.0) * APART;
            double length = 6.5 - 0.9 * Math.abs(gash - 1.5);
            if (Math.abs(across - off - 0.025 * along * along) < 0.62 && Math.abs(along) < length) {
                return Blocks.BLACKSTONE.defaultBlockState();
            }
        }
        return (kind > 0.35 ? Blocks.MOSSY_STONE_BRICKS : kind < -0.45 ? Blocks.CRACKED_STONE_BRICKS : Blocks.STONE_BRICKS).defaultBlockState();
    }

    /** Full grown: it stays as it is. */
    private static void stalk(ServerLevel level, BlockPos foot, int high) {
        for (int y = 0; y < high; y++) {
            int under = high - 1 - y;
            put(level, foot.above(y), Blocks.BAMBOO.defaultBlockState().setValue(BambooStalkBlock.AGE, 1).setValue(BambooStalkBlock.STAGE, 1)
                    .setValue(BambooStalkBlock.LEAVES, under < 2 ? BambooLeaves.LARGE : under < 4 || under == 7 ? BambooLeaves.SMALL : BambooLeaves.NONE));
        }
    }
}
