package net.ctd.ctdmod.worldgen.land;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;
import net.minecraft.world.phys.Vec3;

/** A tree bent by the wind: a trunk that leans, branches that go their own way, and flat clouds of needles at their ends. Without leaves it is a dead one. */
public class CrookedTreeFeature extends Feature<CrookedTreeFeature.Tree> {
    /**
     * @param bends how much it leans, in blocks for each block it climbs
     * @param crown how wide its highest cloud is; the others and the branches follow
     */
    public record Tree(BlockState wood, Optional<BlockState> leaves, int lowest, int highest, float bends, int crown) implements FeatureConfiguration {
        public static final Codec<Tree> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                BlockState.CODEC.fieldOf("wood").forGetter(Tree::wood),
                BlockState.CODEC.optionalFieldOf("leaves").forGetter(Tree::leaves),
                Codec.intRange(2, 16).fieldOf("lowest").forGetter(Tree::lowest),
                Codec.intRange(2, 16).fieldOf("highest").forGetter(Tree::highest),
                Codec.floatRange(0, 1).fieldOf("bends").forGetter(Tree::bends),
                Codec.intRange(2, 6).optionalFieldOf("crown", 3).forGetter(Tree::crown)
        ).apply(instance, Tree::new));
    }

    public CrookedTreeFeature() {
        super(Tree.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<Tree> context) {
        BlockPos foot = context.origin();
        WorldGenLevel level = context.level();
        if (!level.getBlockState(foot.below()).isFaceSturdy(level, foot.below(), Direction.UP) || !level.getBlockState(foot).canBeReplaced() || !level.getFluidState(foot).isEmpty() || Footing.isPerched(level, foot)) {
            return false;
        }
        grow(level, context.random(), foot, context.config());
        return true;
    }

    static void grow(WorldGenLevel level, RandomSource random, BlockPos foot, Tree tree) {
        int high = Mth.nextInt(random, tree.lowest, Math.max(tree.lowest, tree.highest));
        float way = random.nextFloat() * Mth.TWO_PI;
        Vec3 at = Vec3.atCenterOf(foot);
        float next = way + 2;
        for (int i = 0; i < high; i++) {
            Vec3 above = at.add(Mth.cos(way) * tree.bends, 1, Mth.sin(way) * tree.bends);
            line(level, at, above, tree.wood);
            at = above;
            way += (random.nextFloat() - 0.5f) * 1.6f;
            if (i >= high / 2 - 1 && i < high - 1 && random.nextFloat() < 0.75f) {
                next += 2 + random.nextFloat();
                float length = (2 + random.nextFloat() * 2.5f) * tree.crown / 3;
                Vec3 tip = at.add(Mth.cos(next) * length, 0.6 + random.nextFloat() * 1.4, Mth.sin(next) * length);
                line(level, at, tip, tree.wood);
                cloud(level, random, tip, tree.crown - 1, tree);
            }
        }
        cloud(level, random, at, tree.crown, tree);
    }

    /** Logs all along, turned the way they go. */
    private static void line(WorldGenLevel level, Vec3 from, Vec3 to, BlockState wood) {
        Vec3 way = to.subtract(from);
        Direction.Axis axis = Direction.getNearest(way.x, way.y, way.z).getAxis();
        BlockState log = wood.hasProperty(RotatedPillarBlock.AXIS) ? wood.setValue(RotatedPillarBlock.AXIS, axis) : wood;
        int steps = Math.max(1, Mth.ceil(way.length() * 2));
        for (int i = 0; i <= steps; i++) {
            BlockPos at = BlockPos.containing(from.add(way.scale((double) i / steps)));
            if (isFree(level, at)) {
                level.setBlock(at, log, Block.UPDATE_CLIENTS);
            }
        }
    }

    private static void cloud(WorldGenLevel level, RandomSource random, Vec3 middle, int wide, Tree tree) {
        if (tree.leaves.isEmpty()) {
            return;
        }
        BlockPos tip = BlockPos.containing(middle);
        for (BlockPos at : BlockPos.betweenClosed(tip.offset(-wide, 0, -wide), tip.offset(wide, 1, wide))) {
            int up = at.getY() - tip.getY();
            double far = Math.hypot(at.getX() - tip.getX(), at.getZ() - tip.getZ()) + up * 1.3;
            if (far <= wide - 0.4 + random.nextFloat() * 0.6 && isFree(level, at) && !level.getBlockState(at).is(tree.wood.getBlock())) {
                BlockState leaves = tree.leaves.get();
                int steps = at.distManhattan(tip);
                // Too far from the wood they would fall: those stay for good
                level.setBlock(at, leaves.setValue(LeavesBlock.DISTANCE, Mth.clamp(steps, 1, 7)).setValue(LeavesBlock.PERSISTENT, steps > 6), Block.UPDATE_CLIENTS);
            }
        }
    }

    private static boolean isFree(WorldGenLevel level, BlockPos at) {
        BlockState there = level.getBlockState(at);
        return there.canBeReplaced() || there.getBlock() instanceof LeavesBlock;
    }
}
