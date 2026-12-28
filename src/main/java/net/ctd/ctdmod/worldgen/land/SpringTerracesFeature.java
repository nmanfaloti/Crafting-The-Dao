package net.ctd.ctdmod.worldgen.land;

import net.ctd.ctdmod.core.definition.CTDLands;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/** Hot water that comes out on top of a white hill it built itself, and goes down from basin to basin. */
public class SpringTerracesFeature extends Feature<NoneFeatureConfiguration> {
    private static final int REACH = 14;
    private static final int UNEVEN = 3;
    private static final float BASIN = 2.7f;
    /** From where, in its basin, the rim starts. */
    private static final float RIM = 0.62f;

    public SpringTerracesFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        RandomSource random = context.random();
        BlockPos middle = context.origin();
        if (!level.getFluidState(middle.below()).isEmpty() || !isFlat(level, middle)) {
            return false;
        }
        int steps = 4 + random.nextInt(2);
        float turn = random.nextFloat() * Mth.TWO_PI;
        for (int x = -REACH; x <= REACH; x++) {
            for (int z = -REACH; z <= REACH; z++) {
                float far = far(x, z, turn);
                int step = Mth.floor(far);
                if (step < steps) {
                    column(level, random, middle.offset(x, steps - step, z), far - step > RIM || isEdge(x, z, turn, step));
                }
            }
        }
        return true;
    }

    /** On a slope its lower side would be a wall. */
    private static boolean isFlat(WorldGenLevel level, BlockPos middle) {
        for (int i = 0; i < 16; i++) {
            int out = i % 2 == 0 ? REACH : REACH / 2;
            int x = middle.getX() + Math.round(Mth.cos(i * Mth.TWO_PI / 16) * out);
            int z = middle.getZ() + Math.round(Mth.sin(i * Mth.TWO_PI / 16) * out);
            if (Math.abs(level.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, x, z) - middle.getY()) > UNEVEN) {
                return false;
            }
        }
        return true;
    }

    /** From the middle, in basins. */
    private static float far(int x, int z, float turn) {
        float angle = (float) Mth.atan2(z, x);
        return Mth.sqrt(x * x + z * z) / (1 + 0.16f * Mth.sin(3 * angle + turn) + 0.09f * Mth.sin(7 * angle - turn)) / BASIN;
    }

    /** Next to a lower basin: water must not get out there. */
    private static boolean isEdge(int x, int z, float turn, int step) {
        return Math.max(Math.abs(x), Math.abs(z)) == REACH || Math.max(Math.max(far(x + 1, z, turn), far(x - 1, z, turn)), Math.max(far(x, z + 1, turn), far(x, z - 1, turn))) >= step + 1;
    }

    private static void column(WorldGenLevel level, RandomSource random, BlockPos at, boolean rim) {
        int ground = level.getHeight(Heightmap.Types.OCEAN_FLOOR, at.getX(), at.getZ());
        for (int y = Math.max(ground, at.getY()) + 1; y > at.getY(); y--) {
            level.setBlock(at.atY(y), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
        }
        BlockState pale = (random.nextInt(4) == 0 ? Blocks.DIORITE : Blocks.CALCITE).defaultBlockState();
        level.setBlock(at, rim ? pale : Blocks.WATER.defaultBlockState(), Block.UPDATE_CLIENTS);
        level.setBlock(at.below(), rim ? pale : CTDLands.HOT_SPRING_STONE.block().defaultBlockState(), Block.UPDATE_CLIENTS);
        for (int y = at.getY() - 2; y >= Math.min(ground - 1, at.getY() - 2) && y > at.getY() - 16; y--) {
            level.setBlock(at.atY(y), Blocks.CALCITE.defaultBlockState(), Block.UPDATE_CLIENTS);
        }
    }
}
