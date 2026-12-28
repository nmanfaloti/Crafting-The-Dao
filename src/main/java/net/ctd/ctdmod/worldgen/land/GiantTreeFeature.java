package net.ctd.ctdmod.worldgen.land;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;
import net.minecraft.world.phys.Vec3;

/** A tree of a thousand years: roots that crawl, a trunk that twists, long limbs, and clouds of leaves from which strands hang. Without leaves, a dead one. */
public class GiantTreeFeature extends Feature<GiantTreeFeature.Giant> {
    /** From the foot, no farther than the game lets a feature reach. */
    private static final int REACH = 15;

    /** @param leaves one is chosen for each cloud, none for a dead tree */
    public record Giant(BlockState wood, List<BlockState> leaves, int lowest, int highest, float wide) implements FeatureConfiguration {
        public static final Codec<Giant> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                BlockState.CODEC.fieldOf("wood").forGetter(Giant::wood),
                BlockState.CODEC.listOf().optionalFieldOf("leaves", List.of()).forGetter(Giant::leaves),
                Codec.intRange(8, 40).fieldOf("lowest").forGetter(Giant::lowest),
                Codec.intRange(8, 40).fieldOf("highest").forGetter(Giant::highest),
                Codec.floatRange(1, 4).fieldOf("wide").forGetter(Giant::wide)
        ).apply(instance, Giant::new));
    }

    public GiantTreeFeature() {
        super(Giant.CODEC);
    }

    /** What is being drawn, and from where. */
    private record Brush(WorldGenLevel level, RandomSource random, BlockPos foot, Giant tree) {
        void wood(Vec3 middle, double wide, Direction.Axis axis) {
            int r = Mth.ceil(wide);
            BlockPos center = BlockPos.containing(middle);
            for (BlockPos at : BlockPos.betweenClosed(center.offset(-r, -r, -r), center.offset(r, r, r))) {
                if (Vec3.atCenterOf(at).distanceTo(middle) <= Math.max(0.75, wide) && isNear(at) && isFree(at)) {
                    level.setBlock(at, tree.wood.hasProperty(RotatedPillarBlock.AXIS) ? tree.wood.setValue(RotatedPillarBlock.AXIS, axis) : tree.wood, Block.UPDATE_CLIENTS);
                }
            }
        }

        /** A limb that bends: from, to, and the point that draws it aside. */
        void limb(Vec3 from, Vec3 bend, Vec3 to, double thick, double thin) {
            int steps = Mth.ceil(from.distanceTo(bend) + bend.distanceTo(to)) * 2;
            for (int i = 0; i <= steps; i++) {
                double t = (double) i / steps;
                Vec3 way = to.subtract(from);
                wood(curve(from, bend, to, t), Mth.lerp(t, thick, thin), Direction.getNearest(way.x, way.y, way.z).getAxis());
            }
        }

        void cloud(Vec3 middle, float wide) {
            if (tree.leaves.isEmpty()) {
                return;
            }
            BlockState leaves = tree.leaves.get(random.nextInt(tree.leaves.size()));
            BlockPos center = BlockPos.containing(middle);
            int r = Mth.ceil(wide);
            for (BlockPos at : BlockPos.betweenClosed(center.offset(-r, -2, -r), center.offset(r, 3, r))) {
                double x = at.getX() - center.getX();
                double y = at.getY() - center.getY();
                double z = at.getZ() - center.getZ();
                double far = (x * x + z * z) / (wide * wide) + y * y / (y < 0 ? 3 : 10);
                if (far < 0.85 + random.nextFloat() * 0.25) {
                    leaf(at, leaves);
                    if (y <= -1 && random.nextInt(9) == 0) {
                        int strand = 1 + random.nextInt(5);
                        for (int down = 1; down <= strand; down++) {
                            leaf(at.below(down), leaves);
                        }
                    }
                }
            }
        }

        private void leaf(BlockPos at, BlockState leaves) {
            if (isNear(at) && level.getBlockState(at).canBeReplaced()) {
                level.setBlock(at, leaves.setValue(LeavesBlock.PERSISTENT, true), Block.UPDATE_CLIENTS);
            }
        }

        private boolean isNear(BlockPos at) {
            return Math.abs(at.getX() - foot.getX()) <= REACH && Math.abs(at.getZ() - foot.getZ()) <= REACH;
        }

        private boolean isFree(BlockPos at) {
            BlockState there = level.getBlockState(at);
            return there.canBeReplaced() || there.getBlock() instanceof LeavesBlock || at.getY() < foot.getY() + 1;
        }
    }

    private static Vec3 curve(Vec3 from, Vec3 bend, Vec3 to, double t) {
        return from.scale((1 - t) * (1 - t)).add(bend.scale(2 * t * (1 - t))).add(to.scale(t * t));
    }

    private static Vec3 way(double angle, double out, double up) {
        return new Vec3(Math.cos(angle) * out, up, Math.sin(angle) * out);
    }

    @Override
    public boolean place(FeaturePlaceContext<Giant> context) {
        WorldGenLevel level = context.level();
        RandomSource random = context.random();
        BlockPos foot = context.origin();
        Giant tree = context.config();
        if (!level.getFluidState(foot).isEmpty() || Footing.isPerched(level, foot) || !level.getBlockState(foot.below()).isSolid() || foot.getY() + 50 > level.getMaxBuildHeight()) {
            return false;
        }
        Brush brush = new Brush(level, random, foot, tree);
        int high = Mth.nextInt(random, tree.lowest, tree.highest);
        double turn = random.nextDouble() * Mth.TWO_PI;
        Vec3 base = Vec3.atBottomCenterOf(foot);
        Vec3 fork = base.add(way(turn, 3, high * 0.55));
        brush.limb(base.subtract(0, 2, 0), base.add(way(turn + 2.4, 3, high * 0.3)), fork, tree.wide, tree.wide * 0.7);
        for (int i = 0; i < 6; i++) {
            roots(brush, base, turn + i * Mth.TWO_PI / 6 + random.nextDouble() * 0.6, 4 + random.nextDouble() * 5);
        }
        int limbs = 6 + random.nextInt(3);
        for (int i = 0; i < limbs; i++) {
            double angle = turn + i * Mth.TWO_PI / limbs + random.nextDouble() * 0.5;
            double out = i % 3 == 2 ? 4 + random.nextDouble() * 2 : 8 + random.nextDouble() * 3;
            double up = high * (i % 3 == 2 ? 0.45 : 0.04 + random.nextDouble() * 0.2);
            Vec3 tip = fork.add(way(angle, out, up));
            Vec3 bend = fork.add(way(angle, out * 0.6, up * (random.nextBoolean() ? -0.1 : 1.1)));
            brush.limb(fork, bend, tip, tree.wide * 0.5, 0.5);
            brush.cloud(tip, 4 + random.nextFloat() * 1.5f);
            for (int twig = 0; twig < 2; twig++) {
                Vec3 from = curve(fork, bend, tip, 0.5 + twig * 0.2);
                Vec3 to = from.add(way(angle + (twig == 0 ? 1.1 : -1.1), 3 + random.nextDouble() * 2, 1 + random.nextDouble() * 3));
                brush.limb(from, from.add(to).scale(0.5).add(0, 0.8, 0), to, 0.5, 0.5);
                brush.cloud(to, 3 + random.nextFloat());
            }
        }
        return true;
    }

    private static void roots(Brush brush, Vec3 base, double angle, double out) {
        for (double d = 0; d < out; d += 0.5) {
            Vec3 at = base.add(way(angle + d * 0.09, d, 0));
            int ground = brush.level.getHeight(Heightmap.Types.OCEAN_FLOOR, Mth.floor(at.x), Mth.floor(at.z));
            double up = Math.max(0, 2.4 * (1 - d / 4));
            if (Math.abs(ground - base.y) < 5) {
                brush.wood(new Vec3(at.x, base.y + Math.min(0, ground - base.y) + up - 0.4, at.z), d < 2.5 ? 1.2 : 0.7, Direction.Axis.Y);
            }
        }
    }
}
