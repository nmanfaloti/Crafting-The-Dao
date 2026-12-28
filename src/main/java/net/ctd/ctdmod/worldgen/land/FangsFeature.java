package net.ctd.ctdmod.worldgen.land;

import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/** Black fangs that come out of the earth, all bent the same way, as a jaw about to close. Fire still runs in their cracks. */
public class FangsFeature extends Feature<NoneFeatureConfiguration> {
    private static final int REACH = 15;

    /** Where its base starts, and how far down it goes to find the ground on a slope. */
    private static final int ROOT = -6;
    private static final int DEEPEST = 28;

    public FangsFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        RandomSource random = context.random();
        BlockPos middle = context.origin();
        float way = random.nextFloat() * Mth.TWO_PI;
        int count = 3 + random.nextInt(4);
        int tallest = 18 + random.nextInt(22);
        for (int i = 0; i < count; i++) {
            float along = (i - (count - 1) / 2f) * 4.2f;
            float size = 1 - Math.abs(i - (count - 1) / 2f) / count * 1.3f;
            int x = middle.getX() + Math.round(-Mth.sin(way) * along);
            int z = middle.getZ() + Math.round(Mth.cos(way) * along);
            BlockPos foot = Footing.ground(level, x, z);
            fang(level, random, middle, foot, way, Math.round(tallest * size * (0.8f + random.nextFloat() * 0.3f)), (1.6f + tallest * 0.075f) * size);
        }
        return true;
    }

    private static void fang(WorldGenLevel level, RandomSource random, BlockPos middle, BlockPos foot, float way, int high, float wide) {
        float bend = high * (0.35f + random.nextFloat() * 0.15f);
        float turn = random.nextFloat() * Mth.TWO_PI;
        for (int y = ROOT; y < high; y++) {
            float up = Math.max(0, (float) y / high);
            float thick = wide * (float) Math.pow(1 - up, 0.7) + 0.3f;
            float out = bend * up * up;
            int r = Mth.ceil(thick) + 1;
            BlockPos center = foot.offset(Math.round(Mth.cos(way) * out), y, Math.round(Mth.sin(way) * out));
            for (BlockPos at : BlockPos.betweenClosed(center.offset(-r, 0, -r), center.offset(r, 0, r))) {
                float x = at.getX() - foot.getX() - Mth.cos(way) * out;
                float z = at.getZ() - foot.getZ() - Mth.sin(way) * out;
                float angle = (float) Mth.atan2(z, x);
                if (Mth.sqrt(x * x + z * z) <= thick * (1 + 0.15f * Mth.sin(5 * angle + turn + y * 0.12f))
                        && Math.abs(at.getX() - middle.getX()) <= REACH && Math.abs(at.getZ() - middle.getZ()) <= REACH) {
                    level.setBlock(at, rock(random, angle, up, y, turn), Block.UPDATE_CLIENTS);
                    for (int down = 1; y == ROOT && down < DEEPEST && !level.getBlockState(at.below(down)).isSolid(); down++) {
                        level.setBlock(at.below(down), Blocks.BLACKSTONE.defaultBlockState(), Block.UPDATE_CLIENTS);
                    }
                }
            }
        }
    }

    /** Fire in thin cracks that climb around it, fainter near the tip. */
    private static BlockState rock(RandomSource random, float angle, float up, int y, float turn) {
        float crack = Math.abs(Mth.sin(angle * 1.5f + y * 0.22f + turn));
        if (crack < 0.13f * (1 - up) && y >= 0) {
            return Blocks.MAGMA_BLOCK.defaultBlockState();
        }
        return (up > 0.8f ? Blocks.OBSIDIAN : random.nextInt(5) == 0 ? Blocks.SMOOTH_BASALT : crack < 0.35f ? Blocks.BASALT : Blocks.BLACKSTONE).defaultBlockState();
    }
}
