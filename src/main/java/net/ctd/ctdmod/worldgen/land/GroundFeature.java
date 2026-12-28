package net.ctd.ctdmod.worldgen.land;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;
import net.minecraft.world.level.levelgen.feature.stateproviders.BlockStateProvider;

/** The ground of a land, instead of grass and dirt: over a whole chunk, wherever this biome is. It may be cut in terraces, and by a gorge. */
public class GroundFeature extends Feature<GroundFeature.Ground> {
    /** Under it the sea would come in. */
    private static final int LOWEST = 65;
    /** From how many blocks up in five it is a cliff, and from how many the ground is loose. */
    private static final int STEEP = 7;
    private static final int LOOSE = 5;
    private static final int SHORE = 65;
    /** How hollow the rock must be for the rain to stain it. */
    private static final double STAIN = 3;
    /** Deep enough to hide the rock on the side of each step. */
    private static final int SNOW = 5;
    private static final Block[] SCREE = {Blocks.GRASS_BLOCK, Blocks.GRASS_BLOCK, Blocks.GRASS_BLOCK, Blocks.COARSE_DIRT, Blocks.COARSE_DIRT, Blocks.COARSE_DIRT, Blocks.STONE, Blocks.STONE, Blocks.ANDESITE, Blocks.GRAVEL};
    private static final Block[] RED_SCREE = {Blocks.COARSE_DIRT, Blocks.COARSE_DIRT, Blocks.COARSE_DIRT, Blocks.GRASS_BLOCK, Blocks.GRASS_BLOCK, Blocks.RED_SANDSTONE, Blocks.RED_SANDSTONE, Blocks.TERRACOTTA};
    private static final Block[] RED_SHORES = {Blocks.RED_SAND, Blocks.RED_SAND, Blocks.RED_SAND, Blocks.COARSE_DIRT, Blocks.GRASS_BLOCK};
    private static final Block[] SHORES = {Blocks.GRAVEL, Blocks.GRAVEL, Blocks.COARSE_DIRT, Blocks.COARSE_DIRT, Blocks.GRASS_BLOCK, Blocks.MOSS_BLOCK, Blocks.CLAY};

    /**
     * @param top     what one walks on
     * @param under   what is under it, {@code depth} blocks deep
     * @param terrace how high each step is, 0 for a natural slope
     * @param gorge   how deep the gorge is, 0 for none
     * @param strata  the colors of the rock, one for each height, instead of {@code under}
     * @param bottom  what lies at the bottom of the gorge
     * @param cliffs  bare rock where it is steep, instead of the ground
     * @param alpine  from what height, more or less, there is only snow and bare rock; 0 for never
     * @param path    what the paths are made of, none without paths
     */
    public record Ground(ResourceKey<Biome> biome, BlockStateProvider top, BlockStateProvider under, int depth, int terrace, int gorge,
                         List<BlockState> strata, Optional<BlockStateProvider> bottom, Optional<BlockStateProvider> path, boolean cliffs, int alpine) implements FeatureConfiguration {
        public static final Codec<Ground> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                ResourceKey.codec(Registries.BIOME).fieldOf("biome").forGetter(Ground::biome),
                BlockStateProvider.CODEC.fieldOf("top").forGetter(Ground::top),
                BlockStateProvider.CODEC.fieldOf("under").forGetter(Ground::under),
                Codec.intRange(1, 32).fieldOf("depth").forGetter(Ground::depth),
                Codec.intRange(0, 16).optionalFieldOf("terrace", 0).forGetter(Ground::terrace),
                Codec.intRange(0, 32).optionalFieldOf("gorge", 0).forGetter(Ground::gorge),
                BlockState.CODEC.listOf().optionalFieldOf("strata", List.of()).forGetter(Ground::strata),
                BlockStateProvider.CODEC.optionalFieldOf("bottom").forGetter(Ground::bottom),
                BlockStateProvider.CODEC.optionalFieldOf("path").forGetter(Ground::path),
                Codec.BOOL.optionalFieldOf("cliffs", false).forGetter(Ground::cliffs),
                Codec.intRange(0, 320).optionalFieldOf("alpine", 0).forGetter(Ground::alpine)
        ).apply(instance, Ground::new));
    }

    public GroundFeature() {
        super(Ground.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<Ground> context) {
        WorldGenLevel level = context.level();
        ChunkPos chunk = new ChunkPos(context.origin());
        for (int x = chunk.getMinBlockX(); x <= chunk.getMaxBlockX(); x++) {
            for (int z = chunk.getMinBlockZ(); z <= chunk.getMaxBlockZ(); z++) {
                BlockPos at = new BlockPos(x, level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z) - 1, z);
                if (level.getBiome(at).is(context.config().biome)) {
                    column(level, context.random(), at, context.config());
                }
            }
        }
        return true;
    }

    private static boolean dry(WorldGenLevel level, BlockPos surface) {
        return level.getFluidState(surface).isEmpty();
    }

    private static void column(WorldGenLevel level, RandomSource random, BlockPos surface, Ground ground) {
        int from = surface.getY();
        boolean dry = level.getFluidState(surface).isEmpty() && from > LOWEST;
        // The chunk next to this one may already be done: what it stood here keeps its ground
        boolean carries = level.getBlockState(surface.above()).isSolid();
        float cut = ground.gorge > 0 && !carries ? LandNoise.gorge(surface.getX(), surface.getZ()) : 0;
        int to = from;
        if (dry && ground.terrace > 0 && !carries) {
            float step = (float) Math.floorMod(from, ground.terrace) / ground.terrace;
            to = from - Math.floorMod(from, ground.terrace) + Math.round(ground.terrace * step * step * step * step);
        }
        if (dry && cut > 0) {
            to = Math.max(LOWEST, to - Math.round(ground.gorge * Math.min(1, cut * 1.8f)));
        }
        BlockPos.MutableBlockPos at = surface.mutable();
        for (int y = from; y > to; y--) {
            level.setBlock(at.setY(y), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
        }
        Shape shape = ground.cliffs && dry(level, surface) ? Shape.of(level, surface) : null;
        boolean cliff = shape != null && shape.steep >= STEEP;
        boolean alpine = ground.alpine > 0 && from > ground.alpine + 14 * LandNoise.wave(3 * surface.getX(), 3 * surface.getZ());
        boolean cutRock = shape != null || to < from || !ground.strata.isEmpty();
        boolean path = ground.path.isPresent() && LandNoise.isPath(surface.getX(), surface.getZ());
        boolean bottom = dry && cut > 0.6f && ground.bottom.isPresent();
        int depth = ground.depth + (cut > -1 && ground.gorge > 0 && !ground.strata.isEmpty() ? ground.gorge : 0);
        depth = Math.max(depth, cliff ? Math.min(shape.steep, 40) + 4 : 0);
        for (int i = 0; i < depth; i++) {
            BlockState there = level.getBlockState(at.setY(to - i));
            if (!there.is(BlockTags.DIRT) && !(cutRock && there.is(BlockTags.BASE_STONE_OVERWORLD)) && !(cutRock && there.is(BlockTags.SAND))) {
                if (i == 0 && !cutRock) {
                    return;
                }
                continue;
            }
            BlockStateProvider provider = i > 0 ? ground.under : bottom ? ground.bottom.get() : path ? ground.path.get() : ground.top;
            BlockState state = shape != null ? i == 0 || alpine && i < SNOW && shape.steep < STEEP + 5 ? mountain(random, at, shape, alpine, ground, provider.getState(random, at))
                    : shape.steep < LOOSE && ground.strata.isEmpty() ? provider.getState(random, at) : rock(ground, at, shape)
                    : i > 0 && !ground.strata.isEmpty() ? strata(ground.strata, at) : provider.getState(random, at);
            level.setBlock(at, state, Block.UPDATE_CLIENTS);
        }
    }

    /**
     * The ground around, as it was before anything grew.
     *
     * @param steep  how much it goes up and down, two steps around
     * @param hollow how much lower than around it is, less than 0 for a crest
     */
    private record Shape(int steep, double hollow) {
        static Shape of(WorldGenLevel level, BlockPos at) {
            int high = Integer.MIN_VALUE;
            int low = Integer.MAX_VALUE;
            int sum = 0;
            for (Direction side : Direction.Plane.HORIZONTAL) {
                int height = level.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, at.getX() + 2 * side.getStepX(), at.getZ() + 2 * side.getStepZ());
                high = Math.max(high, height);
                low = Math.min(low, height);
                sum += height;
            }
            return new Shape(high - low, sum / 4.0 - level.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, at.getX(), at.getZ()));
        }
    }

    /** What one walks on, on a mountain: snow, grass, or on the way to bare rock the loose stones between them. */
    private static BlockState mountain(RandomSource random, BlockPos at, Shape shape, boolean alpine, Ground ground, BlockState grown) {
        boolean red = !ground.strata.isEmpty();
        if (shape.steep >= (alpine ? STEEP + 5 : STEEP)) {
            return !alpine && !red && LandNoise.isMossy(at) ? Blocks.MOSS_BLOCK.defaultBlockState() : rock(ground, at, shape);
        }
        if (alpine) {
            return Blocks.SNOW_BLOCK.defaultBlockState();
        }
        if (at.getY() <= SHORE) {
            return any(random, red ? RED_SHORES : SHORES);
        }
        return shape.steep >= LOOSE ? any(random, red ? RED_SCREE : SCREE) : grown;
    }

    private static BlockState any(RandomSource random, Block[] blocks) {
        return blocks[random.nextInt(blocks.length)].defaultBlockState();
    }

    private static BlockState rock(Ground ground, BlockPos at, Shape shape) {
        if (ground.strata.isEmpty()) {
            return LandNoise.cliff(at, shape.hollow);
        }
        return shape.hollow > STAIN ? Blocks.BROWN_TERRACOTTA.defaultBlockState() : strata(ground.strata, at);
    }

    /** The color of the rock at this height: layers that wave a little from place to place. */
    static BlockState strata(List<BlockState> strata, BlockPos at) {
        return strata.get(Math.floorMod(at.getY() + Mth.floor(2.5 * LandNoise.wave(at.getX(), at.getZ())), strata.size()));
    }
}
