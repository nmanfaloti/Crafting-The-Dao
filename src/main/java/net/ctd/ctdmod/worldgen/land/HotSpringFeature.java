package net.ctd.ctdmod.worldgen.land;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;
import net.minecraft.world.level.levelgen.feature.stateproviders.BlockStateProvider;

/** A pool in its rim, where the ground is flat enough to hold it: a hot spring, or still water with lily pads. */
public class HotSpringFeature extends Feature<HotSpringFeature.Pool> {
    public record Pool(BlockStateProvider floor, BlockStateProvider rim, boolean lilies) implements FeatureConfiguration {
        public static final Codec<Pool> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                BlockStateProvider.CODEC.fieldOf("floor").forGetter(Pool::floor),
                BlockStateProvider.CODEC.fieldOf("rim").forGetter(Pool::rim),
                Codec.BOOL.optionalFieldOf("lilies", false).forGetter(Pool::lilies)
        ).apply(instance, Pool::new));
    }

    public HotSpringFeature() {
        super(Pool.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<HotSpringFeature.Pool> context) {
        WorldGenLevel level = context.level();
        RandomSource random = context.random();
        BlockPos top = context.origin().below();
        float wide = 2.6f + random.nextFloat() * 2.2f;
        int reach = Mth.ceil(wide) + 2;
        if (!level.getFluidState(top).isEmpty() || !isFlat(level, top, reach)) {
            return false;
        }
        float turn = random.nextFloat() * Mth.TWO_PI;
        for (int x = -reach; x <= reach; x++) {
            for (int z = -reach; z <= reach; z++) {
                float edge = wide * (1 + 0.18f * Mth.sin(2 * (float) Mth.atan2(z, x) + turn));
                float far = Mth.sqrt(x * x + z * z) - edge;
                if (far < 1.4f) {
                    column(level, random, context.config(), top.offset(x, 0, z), far);
                }
            }
        }
        return true;
    }

    private static boolean isFlat(WorldGenLevel level, BlockPos top, int reach) {
        for (int i = 0; i < 12; i++) {
            BlockPos rim = top.offset(Math.round(Mth.cos(i * Mth.TWO_PI / 12) * reach), 0, Math.round(Mth.sin(i * Mth.TWO_PI / 12) * reach));
            if (Math.abs(level.getHeight(Heightmap.Types.OCEAN_FLOOR, rim.getX(), rim.getZ()) - 1 - top.getY()) > 1) {
                return false;
            }
        }
        return true;
    }

    /** @param far from the edge of the water, less than 0 in it */
    private static void column(WorldGenLevel level, RandomSource random, Pool pool, BlockPos at, float far) {
        for (int up = 1; up <= 3; up++) {
            level.setBlock(at.above(up), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
        }
        int deep = far >= 0 ? 0 : far > -1 ? 1 : 2;
        for (int i = 0; i < deep; i++) {
            level.setBlock(at.below(i), Blocks.WATER.defaultBlockState(), Block.UPDATE_CLIENTS);
        }
        level.setBlock(at.below(deep), (deep > 0 ? pool.floor : pool.rim).getState(random, at), Block.UPDATE_CLIENTS);
        if (deep > 0 && pool.lilies && random.nextInt(6) == 0) {
            level.setBlock(at.above(), Blocks.LILY_PAD.defaultBlockState(), Block.UPDATE_CLIENTS);
        }
        level.setBlock(at.below(deep + 1), Blocks.STONE.defaultBlockState(), Block.UPDATE_CLIENTS);
    }
}
