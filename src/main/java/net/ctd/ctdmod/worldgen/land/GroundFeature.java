package net.ctd.ctdmod.worldgen.land;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;
import net.minecraft.world.level.levelgen.feature.stateproviders.BlockStateProvider;

/** The ground of a land, instead of grass and dirt: over a whole chunk, wherever this biome is. */
public class GroundFeature extends Feature<GroundFeature.Ground> {
    /**
     * @param top   what one walks on
     * @param under what is under it, {@code depth} blocks deep
     */
    public record Ground(ResourceKey<Biome> biome, BlockStateProvider top, BlockStateProvider under, int depth) implements FeatureConfiguration {
        public static final Codec<Ground> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                ResourceKey.codec(Registries.BIOME).fieldOf("biome").forGetter(Ground::biome),
                BlockStateProvider.CODEC.fieldOf("top").forGetter(Ground::top),
                BlockStateProvider.CODEC.fieldOf("under").forGetter(Ground::under),
                Codec.intRange(1, 8).fieldOf("depth").forGetter(Ground::depth)
        ).apply(instance, Ground::new));
    }

    public GroundFeature() {
        super(Ground.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<Ground> context) {
        WorldGenLevel level = context.level();
        Ground ground = context.config();
        ChunkPos chunk = new ChunkPos(context.origin());
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
        for (int x = chunk.getMinBlockX(); x <= chunk.getMaxBlockX(); x++) {
            for (int z = chunk.getMinBlockZ(); z <= chunk.getMaxBlockZ(); z++) {
                at.set(x, level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z) - 1, z);
                if (!level.getBiome(at).is(ground.biome)) {
                    continue;
                }
                for (int i = 0; i < ground.depth && level.getBlockState(at).is(BlockTags.DIRT); i++) {
                    level.setBlock(at, (i == 0 ? ground.top : ground.under).getState(context.random(), at), Block.UPDATE_CLIENTS);
                    at.move(0, -1, 0);
                }
            }
        }
        return true;
    }
}
