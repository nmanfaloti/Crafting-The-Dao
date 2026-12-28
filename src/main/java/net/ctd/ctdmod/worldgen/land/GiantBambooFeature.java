package net.ctd.ctdmod.worldgen.land;

import net.ctd.ctdmod.core.definition.CTDLands;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/** Bamboo as tall as a tower, that leans at the top under its leaves. None grows on the paths. */
public class GiantBambooFeature extends Feature<NoneFeatureConfiguration> {
    private static final float THICK = 0.4f;

    public GiantBambooFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        RandomSource random = context.random();
        BlockPos foot = context.origin();
        if (LandNoise.isPath(foot.getX(), foot.getZ()) || !level.getFluidState(foot).isEmpty() || !level.getBlockState(foot.below()).isSolid()) {
            return false;
        }
        boolean thick = random.nextFloat() < THICK;
        int high = thick ? 28 + random.nextInt(14) : 18 + random.nextInt(14);
        float way = random.nextFloat() * Mth.TWO_PI;
        float lean = 2 + random.nextFloat() * 5;
        BlockPos at = foot;
        for (int y = -1; y < high; y++) {
            float up = Math.max(0, (float) y / high);
            float out = lean * up * up * up;
            at = foot.offset(Math.round(Mth.cos(way) * out), y, Math.round(Mth.sin(way) * out));
            stalk(level, at);
            if (thick && y < high * 0.8f) {
                stalk(level, at.east());
                stalk(level, at.south());
                stalk(level, at.east().south());
            }
            if (up > 0.5f && random.nextFloat() < 0.35f + up * 0.4f) {
                spray(level, random, at, random.nextFloat() * Mth.TWO_PI, 2 + random.nextInt(3));
            }
        }
        for (int i = 0; i < 4; i++) {
            spray(level, random, at, way + (i - 1.5f) * 0.8f, 3 + random.nextInt(3));
        }
        return true;
    }

    private static void stalk(WorldGenLevel level, BlockPos at) {
        BlockState there = level.getBlockState(at);
        if (there.canBeReplaced() || there.getBlock() instanceof LeavesBlock) {
            level.setBlock(at, CTDLands.GIANT_BAMBOO.block().defaultBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    /** Leaves that arch out, then fall. */
    private static void spray(WorldGenLevel level, RandomSource random, BlockPos from, float way, int length) {
        BlockState leaves = CTDLands.BAMBOO_CANOPY.block().defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
        for (int i = 0; i <= length; i++) {
            BlockPos at = from.offset(Math.round(Mth.cos(way) * i), i < 2 ? i : 2 - (i - 1) * (i - 1) / 4, Math.round(Mth.sin(way) * i));
            for (int down = 0; down <= (i > 1 ? random.nextInt(3) : 0); down++) {
                if (level.getBlockState(at.below(down)).canBeReplaced()) {
                    level.setBlock(at.below(down), leaves, Block.UPDATE_CLIENTS);
                }
            }
        }
    }
}
