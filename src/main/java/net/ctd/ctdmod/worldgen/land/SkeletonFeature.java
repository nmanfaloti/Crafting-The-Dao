package net.ctd.ctdmod.worldgen.land;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.phys.Vec3;

/** What is left of a beast larger than a house, half sunk: a spine, ribs one can walk under, and a horned skull. */
public class SkeletonFeature extends Feature<NoneFeatureConfiguration> {
    private static final int REACH = 15;

    public SkeletonFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    /** Its own way of counting: along the spine, to the side, and up. */
    private record Beast(WorldGenLevel level, BlockPos middle, float way) {
        void bone(double along, double side, double up, double thick, Direction.Axis axis) {
            Vec3 at = Vec3.atCenterOf(middle).add(Mth.cos(way) * along - Mth.sin(way) * side, up, Mth.sin(way) * along + Mth.cos(way) * side);
            int r = Mth.ceil(thick);
            BlockPos center = BlockPos.containing(at);
            for (BlockPos one : BlockPos.betweenClosed(center.offset(-r, -r, -r), center.offset(r, r, r))) {
                if (Vec3.atCenterOf(one).distanceTo(at) <= Math.max(0.72, thick) && isNear(one)) {
                    level.setBlock(one, Blocks.BONE_BLOCK.defaultBlockState().setValue(RotatedPillarBlock.AXIS, axis), Block.UPDATE_CLIENTS);
                }
            }
        }

        void hollow(double along, double side, double up, double wide) {
            Vec3 at = Vec3.atCenterOf(middle).add(Mth.cos(way) * along - Mth.sin(way) * side, up, Mth.sin(way) * along + Mth.cos(way) * side);
            BlockPos center = BlockPos.containing(at);
            int r = Mth.ceil(wide);
            for (BlockPos one : BlockPos.betweenClosed(center.offset(-r, -r, -r), center.offset(r, r, r))) {
                if (Vec3.atCenterOf(one).distanceTo(at) <= wide && isNear(one) && level.getBlockState(one).is(Blocks.BONE_BLOCK)) {
                    level.setBlock(one, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
                }
            }
        }

        private boolean isNear(BlockPos at) {
            return Math.abs(at.getX() - middle.getX()) <= REACH && Math.abs(at.getZ() - middle.getZ()) <= REACH;
        }
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        RandomSource random = context.random();
        BlockPos middle = context.origin();
        if (!context.level().getFluidState(middle).isEmpty() || Footing.isPerched(context.level(), middle)) {
            return false;
        }
        float way = random.nextFloat() * Mth.TWO_PI;
        Beast beast = new Beast(context.level(), middle, way);
        double high = 7 + random.nextInt(4);
        for (double along = -14; along <= 7; along += 0.5) {
            beast.bone(along, Math.sin(along * 0.25) * 1.2, spine(along, high), along % 2 == 0 ? 1.3 : 0.8, Direction.Axis.X);
        }
        for (int rib = 0; rib < 6; rib++) {
            double along = -8 + rib * 2.6;
            double wide = 6.5 - Math.abs(rib - 3) * 0.8;
            boolean broken = random.nextInt(4) == 0;
            for (int side = -1; side <= 1; side += 2) {
                for (double t = 0; t <= (broken && side > 0 ? 1.4 : 2.7); t += 0.07) {
                    beast.bone(along + t * 0.5, side * wide * Math.sin(t), spine(along, high) - (1 - Math.cos(t)) * high * 0.62, 0.6, Direction.Axis.Y);
                }
            }
        }
        skull(beast, spine(7, high) - 2.5);
        return true;
    }

    private static double spine(double along, double high) {
        return along < -8 ? high + (along + 8) * high / 7 : high + Math.sin((along + 8) * 0.2);
    }

    private static void skull(Beast beast, double up) {
        for (double t = 0; t <= 1; t += 0.12) {
            beast.bone(8.5 + t * 5, 0, up - t * 1.5, 3.3 - t * 1.5, Direction.Axis.X);
            beast.bone(9 + t * 5, 0, up - 4.2 - t * 0.6, 1.6 - t * 0.6, Direction.Axis.X);
        }
        for (int side = -1; side <= 1; side += 2) {
            beast.hollow(11, side * 2.8, up + 0.6, 1.5);
            for (double t = 0; t <= 1; t += 0.08) {
                beast.bone(8 - t * 4 * (1 - t) - t * 2, side * (2.6 + 4.5 * Math.sin(t * 2)), up + 2 + t * t * 6, 0.95 - t * 0.35, Direction.Axis.Y);
            }
        }
    }
}
