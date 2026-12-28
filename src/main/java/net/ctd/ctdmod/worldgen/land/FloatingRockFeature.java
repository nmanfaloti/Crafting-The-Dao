package net.ctd.ctdmod.worldgen.land;

import net.ctd.ctdmod.core.definition.CTDBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.VineBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.level.levelgen.synth.SimplexNoise;
import net.minecraft.world.level.material.Fluids;

/**
 * A rock that Qi holds up in the air. No two are alike: one to four lobes, each at its own height and with its own roots, a hill on
 * top, teeth of stone below, and sometimes water that falls from it.
 */
public class FloatingRockFeature extends Feature<NoneFeatureConfiguration> {
    private static final int LOWEST = 24;
    private static final int HIGHEST = 55;
    /** With the lobes, no farther than the game lets a feature reach. */
    private static final int REACH = 15;
    private static final float STONES = 0.35f;
    private static final float WATERFALL = 0.4f;

    public FloatingRockFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    /**
     * @param level how much higher or lower its top is
     * @param deep  how far down its roots go
     * @param sharp above 1, it ends in a point; under 1, it is a slab
     */
    private record Lobe(float x, float z, float wide, int level, float deep, float sharp) {
        static Lobe some(RandomSource random, float x, float z, float wide) {
            boolean slab = random.nextInt(3) == 0;
            return new Lobe(x, z, wide, random.nextInt(7) - 3, wide * (slab ? 0.5f : 0.9f + random.nextFloat() * 1.6f), slab ? 0.5f : 0.9f + random.nextFloat() * 1.3f);
        }
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        RandomSource random = context.random();
        BlockPos middle = context.origin().above(Mth.nextInt(random, LOWEST, HIGHEST));
        if (middle.getY() + 30 > level.getMaxBuildHeight() || !level.isEmptyBlock(middle) || !level.isEmptyBlock(middle.below(12))) {
            return false;
        }
        Lobe[] lobes = new Lobe[1 + random.nextInt(4)];
        float turn = random.nextFloat() * Mth.TWO_PI;
        lobes[0] = Lobe.some(random, 0, 0, 4 + random.nextFloat() * 5);
        for (int i = 1; i < lobes.length; i++) {
            float away = lobes[0].wide * (0.6f + random.nextFloat() * 0.5f);
            float angle = turn + i * 2.1f + random.nextFloat();
            lobes[i] = Lobe.some(random, Mth.cos(angle) * away, Mth.sin(angle) * away, lobes[0].wide * (0.35f + random.nextFloat() * 0.4f));
        }
        SimplexNoise noise = new SimplexNoise(random);
        int hill = random.nextInt(5);
        for (int x = -REACH; x <= REACH; x++) {
            for (int z = -REACH; z <= REACH; z++) {
                column(level, middle.offset(x, 0, z), x, z, lobes, noise, hill);
            }
        }
        dress(level, random, middle, lobes[0].wide);
        return true;
    }

    private static void column(WorldGenLevel level, BlockPos at, int x, int z, Lobe[] lobes, SimplexNoise noise, int hill) {
        int high = Integer.MIN_VALUE;
        int low = Integer.MAX_VALUE;
        double bent = noise.getValue(x * 0.13, z * 0.13);
        double tooth = noise.getValue(x * 0.4 + 50, z * 0.4);
        for (Lobe lobe : lobes) {
            double far = Math.hypot(x - lobe.x, z - lobe.z) / (lobe.wide * (1 + 0.3 * bent));
            if (far < 1) {
                double thick = Math.pow(1 - far * far, lobe.sharp);
                high = Math.max(high, lobe.level + (int) Math.round(hill * (1 - far) + 0.8 * bent));
                low = Math.min(low, lobe.level - 1 - (int) Math.round(lobe.deep * thick * (0.8 + 0.45 * tooth) + (tooth > 0.55 ? 3 * thick : 0)));
            }
        }
        for (int y = low; y <= high; y++) {
            level.setBlock(at.above(y), y == high ? Blocks.MOSS_BLOCK.defaultBlockState() : rock(noise.getValue(x * 0.22, y * 0.09, z * 0.22)), Block.UPDATE_CLIENTS);
        }
    }

    private static BlockState rock(double vein) {
        return (vein > 0.45 ? Blocks.CALCITE : vein < -0.5 ? Blocks.TUFF : vein < -0.15 ? Blocks.ANDESITE : Blocks.STONE).defaultBlockState();
    }

    /** Trees, plants, vines that hang from the rim, a spring. */
    private static void dress(WorldGenLevel level, RandomSource random, BlockPos middle, float wide) {
        int trees = wide > 6 ? 2 + random.nextInt(2) : 1;
        boolean stones = random.nextFloat() < STONES;
        boolean spring = random.nextFloat() < WATERFALL;
        for (int i = 0; i < 160; i++) {
            BlockPos top = top(level, middle.offset(random.nextInt(2 * REACH + 1) - REACH, 0, random.nextInt(2 * REACH + 1) - REACH));
            if (top == null) {
                continue;
            }
            Direction out = Direction.Plane.HORIZONTAL.getRandomDirection(random);
            boolean rim = level.isEmptyBlock(top.relative(out)) && level.isEmptyBlock(top.relative(out).below());
            if (rim && spring) {
                level.setBlock(top, Blocks.WATER.defaultBlockState(), Block.UPDATE_CLIENTS);
                level.scheduleTick(top, Fluids.WATER, 0);
                spring = false;
            } else if (rim) {
                int length = 3 + random.nextInt(9);
                for (int down = 0; down < length && level.isEmptyBlock(top.relative(out).below(down)); down++) {
                    level.setBlock(top.relative(out).below(down), Blocks.VINE.defaultBlockState().setValue(VineBlock.getPropertyForFace(out.getOpposite()), true), Block.UPDATE_CLIENTS);
                }
            } else if (level.isEmptyBlock(top.above())) {
                if (trees > 0) {
                    CrookedTreeFeature.grow(level, random, top.above(), StonePillarsFeature.pine(4 + random.nextInt(3), 8, wide > 6 && trees == 1 ? 4 : 3));
                    trees--;
                } else if (stones) {
                    level.setBlock(top.above(), CTDBlocks.SPIRIT_STONES.block().defaultBlockState(), Block.UPDATE_CLIENTS);
                    stones = false;
                } else {
                    level.setBlock(top.above(), StonePillarsFeature.plant(random), Block.UPDATE_CLIENTS);
                }
            }
        }
    }

    private static BlockPos top(WorldGenLevel level, BlockPos column) {
        for (int y = 10; y >= -6; y--) {
            if (level.getBlockState(column.above(y)).is(Blocks.MOSS_BLOCK)) {
                return column.above(y);
            }
        }
        return null;
    }
}
