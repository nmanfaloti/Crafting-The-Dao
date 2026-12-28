package net.ctd.ctdmod.worldgen.land;

import java.util.Optional;
import net.ctd.ctdmod.core.definition.CTDBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/** A rock that Qi holds up in the air: grass and a bent pine on it, roots of stone under it, and sometimes spirit stones. */
public class FloatingRockFeature extends Feature<NoneFeatureConfiguration> {
    private static final int LOWEST = 12;
    private static final int HIGHEST = 30;
    private static final float STONES = 0.35f;
    private static final CrookedTreeFeature.Tree PINE = new CrookedTreeFeature.Tree(Blocks.SPRUCE_LOG.defaultBlockState(),
            Optional.of(Blocks.SPRUCE_LEAVES.defaultBlockState()), 3, 5, 0.5f);

    public FloatingRockFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        RandomSource random = context.random();
        float wide = 4 + random.nextFloat() * 5;
        int deep = Math.round(wide * (1.1f + random.nextFloat() * 0.7f));
        BlockPos top = context.origin().above(Mth.nextInt(random, LOWEST, HIGHEST) + deep);
        if (top.getY() + 14 > level.getMaxBuildHeight() || !level.isEmptyBlock(top) || !level.isEmptyBlock(top.below(deep + 3))) {
            return false;
        }
        float turn = random.nextFloat() * Mth.TWO_PI;
        int reach = Mth.ceil(wide) + 1;
        for (int x = -reach; x <= reach; x++) {
            for (int z = -reach; z <= reach; z++) {
                float angle = (float) Mth.atan2(z, x);
                float edge = wide * (1 + 0.16f * Mth.sin(3 * angle + turn) + 0.10f * Mth.sin(5 * angle - turn));
                float far = Mth.sqrt(x * x + z * z) / edge;
                if (far >= 1) {
                    continue;
                }
                int down = Math.max(1, Math.round(deep * (1 - far * far) * (0.75f + 0.25f * random.nextFloat())));
                for (int y = 0; y < down; y++) {
                    level.setBlock(top.offset(x, -y, z), rock(random, y, down), Block.UPDATE_CLIENTS);
                }
            }
        }
        CrookedTreeFeature.grow(level, random, top.above(), PINE);
        BlockPos beside = top.offset(random.nextBoolean() ? 2 : -2, 1, random.nextInt(3) - 1);
        if (random.nextFloat() < STONES && level.isEmptyBlock(beside) && !level.isEmptyBlock(beside.below())) {
            level.setBlock(beside, CTDBlocks.SPIRIT_STONES.block().defaultBlockState(), Block.UPDATE_CLIENTS);
        }
        return true;
    }

    private static BlockState rock(RandomSource random, int depth, int down) {
        if (depth == 0) {
            return Blocks.GRASS_BLOCK.defaultBlockState();
        }
        if (depth == 1 && down > 2) {
            return Blocks.DIRT.defaultBlockState();
        }
        return (random.nextInt(5) == 0 ? Blocks.CALCITE : random.nextInt(4) == 0 ? Blocks.ANDESITE : Blocks.STONE).defaultBlockState();
    }
}
