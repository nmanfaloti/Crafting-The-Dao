package net.ctd.ctdmod.worldgen.land;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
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

    /**
     * @param top     what one walks on
     * @param under   what is under it, {@code depth} blocks deep
     * @param terrace how high each step is, 0 for a natural slope
     * @param gorge   how deep the gorge is, 0 for none
     * @param strata  the colors of the rock, one for each height, instead of {@code under}
     * @param bottom  what lies at the bottom of the gorge
     * @param path    what the paths are made of, none without paths
     */
    public record Ground(ResourceKey<Biome> biome, BlockStateProvider top, BlockStateProvider under, int depth, int terrace, int gorge,
                         List<BlockState> strata, Optional<BlockStateProvider> bottom, Optional<BlockStateProvider> path) implements FeatureConfiguration {
        public static final Codec<Ground> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                ResourceKey.codec(Registries.BIOME).fieldOf("biome").forGetter(Ground::biome),
                BlockStateProvider.CODEC.fieldOf("top").forGetter(Ground::top),
                BlockStateProvider.CODEC.fieldOf("under").forGetter(Ground::under),
                Codec.intRange(1, 32).fieldOf("depth").forGetter(Ground::depth),
                Codec.intRange(0, 16).optionalFieldOf("terrace", 0).forGetter(Ground::terrace),
                Codec.intRange(0, 32).optionalFieldOf("gorge", 0).forGetter(Ground::gorge),
                BlockState.CODEC.listOf().optionalFieldOf("strata", List.of()).forGetter(Ground::strata),
                BlockStateProvider.CODEC.optionalFieldOf("bottom").forGetter(Ground::bottom),
                BlockStateProvider.CODEC.optionalFieldOf("path").forGetter(Ground::path)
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
                BlockPos at = new BlockPos(x, level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z) - 1, z);
                if (level.getBiome(at).is(context.config().biome)) {
                    column(level, context.random(), at, context.config());
                }
            }
        }
        return true;
    }

    private static void column(WorldGenLevel level, RandomSource random, BlockPos surface, Ground ground) {
        int from = surface.getY();
        boolean dry = level.getFluidState(surface).isEmpty() && from > LOWEST;
        float cut = ground.gorge > 0 ? LandNoise.gorge(surface.getX(), surface.getZ()) : 0;
        int to = from;
        if (dry && ground.terrace > 0) {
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
        boolean cutRock = to < from || !ground.strata.isEmpty();
        boolean path = ground.path.isPresent() && LandNoise.isPath(surface.getX(), surface.getZ());
        boolean bottom = dry && cut > 0.6f && ground.bottom.isPresent();
        int depth = ground.depth + (cut > -1 && ground.gorge > 0 && !ground.strata.isEmpty() ? ground.gorge : 0);
        for (int i = 0; i < depth; i++) {
            BlockState there = level.getBlockState(at.setY(to - i));
            if (!there.is(BlockTags.DIRT) && !(cutRock && there.is(BlockTags.BASE_STONE_OVERWORLD)) && !(cutRock && there.is(BlockTags.SAND))) {
                if (i == 0 && !cutRock) {
                    return;
                }
                continue;
            }
            BlockStateProvider provider = i > 0 ? ground.under : bottom ? ground.bottom.get() : path ? ground.path.get() : ground.top;
            BlockState state = i > 0 && !ground.strata.isEmpty() ? strata(ground.strata, at) : provider.getState(random, at);
            level.setBlock(at, state, Block.UPDATE_CLIENTS);
        }
    }

    /** The color of the rock at this height: layers that wave a little from place to place. */
    static BlockState strata(List<BlockState> strata, BlockPos at) {
        return strata.get(Math.floorMod(at.getY() + Mth.floor(2.5 * LandNoise.wave(at.getX(), at.getZ())), strata.size()));
    }
}
