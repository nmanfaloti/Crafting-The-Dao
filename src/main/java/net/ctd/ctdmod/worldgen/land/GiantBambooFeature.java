package net.ctd.ctdmod.worldgen.land;

import java.util.HashSet;
import java.util.Set;
import net.ctd.ctdmod.core.definition.CTDLands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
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
    /** They all lean more or less the same way. */
    private static final float WIND = 0.7f;
    /** Up to where no leaf grows. */
    private static final float BARE = 0.38f;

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
        // Tall in the heart of a grove, short at its edge: from afar they make waves
        double old = LandNoise.grove(foot.getX(), foot.getZ());
        boolean thick = random.nextFloat() < THICK + 0.3f * old;
        int high = Math.round((float) ((thick ? 30 : 21) + 9 * old) + random.nextInt(8));
        float way = WIND + (random.nextFloat() - 0.5f) * 1.8f;
        float lean = 4 + random.nextFloat() * 4;
        BlockPos at = foot;
        Set<BlockPos> stalk = new HashSet<>();
        float side = random.nextFloat() * Mth.TWO_PI;
        for (int y = -1; y < high; y++) {
            float up = Math.max(0, (float) y / high);
            float out = lean * up * up * up;
            at = foot.offset(Math.round(Mth.cos(way) * out), y, Math.round(Mth.sin(way) * out));
            stalk(level, stalk, at);
            if (thick && y < high * 0.8f) {
                stalk(level, stalk, at.east());
                stalk(level, stalk, at.south());
                stalk(level, stalk, at.east().south());
            }
            if (up > BARE && y % 2 == 0) {
                // A plume: longest at two thirds, thin at both ends
                side += 2.4f;
                float full = 1 - Math.abs(up - 0.68f) / 0.42f;
                spray(level, random, at, side, 1 + Math.round(3 * full));
                spray(level, random, at, side + 2.1f, 1 + Math.round(2 * full));
            }
        }
        // Its tip bows under its own leaves
        for (int i = 1; i <= 4; i++) {
            leaf(level, at.offset(Math.round(Mth.cos(way) * i), i < 2 ? 1 : 2 - i, Math.round(Mth.sin(way) * i)));
            leaf(level, at.offset(Math.round(Mth.cos(way) * i), i < 2 ? 0 : 1 - i, Math.round(Mth.sin(way) * i)));
        }
        join(level, stalk, foot.getY() + random.nextInt(4));
        return true;
    }

    private static void stalk(WorldGenLevel level, Set<BlockPos> stalk, BlockPos at) {
        BlockState there = level.getBlockState(at);
        if (there.canBeReplaced() || there.getBlock() instanceof LeavesBlock) {
            level.setBlock(at, CTDLands.GIANT_BAMBOO.block().defaultBlockState(), Block.UPDATE_CLIENTS);
            stalk.add(at.immutable());
        }
    }

    /** Only with itself: two stalks that touch stay two. */
    private static void join(WorldGenLevel level, Set<BlockPos> stalk, int rings) {
        for (BlockPos at : stalk) {
            BlockState state = CTDLands.GIANT_BAMBOO.block().defaultBlockState().setValue(GiantBambooBlock.JOINT, GiantBambooBlock.isJoint(at.getY(), rings));
            for (Direction side : Direction.Plane.HORIZONTAL) {
                state = GiantBambooBlock.joined(state, side, stalk.contains(at.relative(side)));
            }
            level.setBlock(at, state, Block.UPDATE_CLIENTS);
        }
    }

    /** Leaves that arch out, then fall. */
    private static void spray(WorldGenLevel level, RandomSource random, BlockPos from, float way, int length) {
        for (int i = 0; i <= length; i++) {
            BlockPos at = from.offset(Math.round(Mth.cos(way) * i), i < 2 ? i : 2 - (i - 1) * (i - 1) / 4, Math.round(Mth.sin(way) * i));
            for (int down = 0; down <= (i > 1 ? random.nextInt(3) : 0); down++) {
                leaf(level, at.below(down));
            }
        }
    }

    private static void leaf(WorldGenLevel level, BlockPos at) {
        if (level.getBlockState(at).canBeReplaced()) {
            level.setBlock(at, CTDLands.BAMBOO_CANOPY.block().defaultBlockState().setValue(LeavesBlock.PERSISTENT, true), Block.UPDATE_CLIENTS);
        }
    }
}
