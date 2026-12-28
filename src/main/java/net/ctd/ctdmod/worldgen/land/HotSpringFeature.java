package net.ctd.ctdmod.worldgen.land;

import net.ctd.ctdmod.core.definition.CTDLands;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/** A pool of hot water in a rim of pale stone, where the ground is flat enough to hold it. */
public class HotSpringFeature extends Feature<NoneFeatureConfiguration> {
    public HotSpringFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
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
                    column(level, random, top.offset(x, 0, z), far);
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
    private static void column(WorldGenLevel level, RandomSource random, BlockPos at, float far) {
        for (int up = 1; up <= 3; up++) {
            level.setBlock(at.above(up), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
        }
        int deep = far >= 0 ? 0 : far > -1 ? 1 : 2;
        for (int i = 0; i < deep; i++) {
            level.setBlock(at.below(i), Blocks.WATER.defaultBlockState(), Block.UPDATE_CLIENTS);
        }
        Block floor = deep > 0 ? CTDLands.HOT_SPRING_STONE.block() : random.nextInt(3) == 0 ? Blocks.DIORITE : Blocks.CALCITE;
        level.setBlock(at.below(deep), floor.defaultBlockState(), Block.UPDATE_CLIENTS);
        level.setBlock(at.below(deep + 1), Blocks.STONE.defaultBlockState(), Block.UPDATE_CLIENTS);
    }
}
