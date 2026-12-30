package net.ctd.ctdmod.worldgen.land;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.ctd.ctdmod.worldgen.landmark.LandmarkStructure;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.VineBlock;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;
import net.minecraft.world.level.material.Fluids;

/** What hangs from a cliff: vines, a bent tree at its edge, and water that falls from the highest ones. */
public class CliffFeature extends Feature<CliffFeature.Cliff> {
    private static final int TRIES = 40;
    private static final int VINES = 8;
    private static final int WATERFALL = 26;

    /**
     * @param falls how often a high cliff has a waterfall
     * @param trees how many trees at most on the edges of a chunk
     */
    public record Cliff(float falls, int trees, boolean vines, CrookedTreeFeature.Tree tree) implements FeatureConfiguration {
        public static final Codec<Cliff> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Codec.floatRange(0, 1).fieldOf("falls").forGetter(Cliff::falls),
                Codec.intRange(0, 16).fieldOf("trees").forGetter(Cliff::trees),
                Codec.BOOL.optionalFieldOf("vines", true).forGetter(Cliff::vines),
                CrookedTreeFeature.Tree.CODEC.fieldOf("tree").forGetter(Cliff::tree)
        ).apply(instance, Cliff::new));
    }

    public CliffFeature() {
        super(Cliff.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<Cliff> context) {
        WorldGenLevel level = context.level();
        RandomSource random = context.random();
        Cliff cliff = context.config();
        boolean fall = random.nextFloat() < cliff.falls;
        int trees = cliff.trees;
        for (int i = 0; i < TRIES; i++) {
            BlockPos edge = context.origin().offset(random.nextInt(16), 0, random.nextInt(16));
            edge = edge.atY(level.getHeight(Heightmap.Types.OCEAN_FLOOR, edge.getX(), edge.getZ()) - 1);
            if (LandmarkStructure.isTaken(level, edge, LandmarkStructure.CLOSE)) {
                continue;
            }
            Direction out = Direction.Plane.HORIZONTAL.getRandomDirection(random);
            BlockPos beyond = edge.relative(out);
            if (!level.getBlockState(edge).isSolidRender(level, edge) || !level.isEmptyBlock(edge.above()) || !level.isEmptyBlock(beyond) || drop(level, edge, out) < VINES) {
                continue;
            }
            if (fall && drop(level, edge, out) >= WATERFALL) {
                level.setBlock(edge, Blocks.WATER.defaultBlockState(), Block.UPDATE_CLIENTS);
                level.scheduleTick(edge, Fluids.WATER, 0);
                fall = false;
            } else if (trees > 0 && random.nextInt(3) == 0) {
                CrookedTreeFeature.grow(level, random, edge.above(), cliff.tree);
                trees--;
            } else if (cliff.vines) {
                int length = 3 + random.nextInt(10);
                for (int down = 0; down < length && level.isEmptyBlock(beyond.below(down)) && level.getBlockState(edge.below(down)).isSolidRender(level, edge.below(down)); down++) {
                    level.setBlock(beyond.below(down), Blocks.VINE.defaultBlockState().setValue(VineBlock.getPropertyForFace(out.getOpposite()), true), Block.UPDATE_CLIENTS);
                }
            }
        }
        return true;
    }

    /** How far down it goes, a few steps out. */
    private static int drop(WorldGenLevel level, BlockPos edge, Direction out) {
        BlockPos far = edge.relative(out, 4);
        return edge.getY() - level.getHeight(Heightmap.Types.OCEAN_FLOOR, far.getX(), far.getZ());
    }
}
