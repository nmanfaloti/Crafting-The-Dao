package net.ctd.ctdmod.worldgen.land;

import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.VineBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.level.material.Fluids;

/** Tall pillars of pale stone, close together: ribbed by the rain, with ledges where moss and pines hold on, and water that falls from the highest. */
public class StonePillarsFeature extends Feature<NoneFeatureConfiguration> {
    private static final int ROOTS = 14;
    /** How far from the middle a pillar may stand: with its own width, no farther than the game lets a feature reach. */
    private static final float APART = 8;
    private static final float WATERFALL = 0.45f;
    private static final CrookedTreeFeature.Tree PINE = pine(7, 11, 5);
    private static final CrookedTreeFeature.Tree CLIFF_PINE = pine(3, 4, 3);

    public StonePillarsFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    private static CrookedTreeFeature.Tree pine(int lowest, int highest, int crown) {
        return new CrookedTreeFeature.Tree(Blocks.SPRUCE_LOG.defaultBlockState(), Optional.of(Blocks.SPRUCE_LEAVES.defaultBlockState()), lowest, highest, 0.4f, crown);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        RandomSource random = context.random();
        BlockPos middle = context.origin();
        int count = 1 + random.nextInt(4);
        float turn = random.nextFloat() * Mth.TWO_PI;
        int tallest = 38 + random.nextInt(42);
        for (int i = 0; i < count; i++) {
            float away = i == 0 ? 0 : APART * (0.7f + 0.3f * random.nextFloat());
            float angle = turn + i * Mth.TWO_PI / Math.max(1, count - 1);
            int x = middle.getX() + Math.round(Mth.cos(angle) * away);
            int z = middle.getZ() + Math.round(Mth.sin(angle) * away);
            BlockPos foot = new BlockPos(x, level.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, x, z), z);
            int high = i == 0 ? tallest : Math.round(tallest * (0.35f + 0.5f * random.nextFloat()));
            float wide = i == 0 ? 5 + random.nextFloat() * 2.5f : 2.8f + random.nextFloat() * 2.2f;
            if (foot.getY() + high + 24 < level.getMaxBuildHeight()) {
                pillar(level, random, foot, high, wide, i == 0 && random.nextFloat() < WATERFALL);
            }
        }
        return true;
    }

    private static void pillar(WorldGenLevel level, RandomSource random, BlockPos foot, int high, float wide, boolean waterfall) {
        float turn = random.nextFloat() * Mth.TWO_PI;
        int ribs = 5 + random.nextInt(4);
        int ledge = 9 + random.nextInt(6);
        int reach = Mth.ceil(wide * 1.45f);
        for (int x = -reach; x <= reach; x++) {
            for (int z = -reach; z <= reach; z++) {
                float angle = (float) Mth.atan2(z, x);
                float far = Mth.sqrt(x * x + z * z);
                float rib = 1 + 0.10f * Mth.sin(ribs * angle + turn) + 0.12f * Mth.sin(2 * angle - turn);
                for (int y = -ROOTS; y < high; y++) {
                    if (far > wide * rib * width(y, high, ledge, turn, angle)) {
                        continue;
                    }
                    BlockPos at = foot.offset(x, y, z);
                    boolean top = y == high - 1 || far > wide * rib * width(y + 1, high, ledge, turn, angle);
                    if (y >= 0 || !level.getBlockState(at).isSolid()) {
                        level.setBlock(at, top ? Blocks.MOSS_BLOCK.defaultBlockState() : rock(random, y, angle, turn), Block.UPDATE_CLIENTS);
                    }
                }
            }
        }
        grow(level, random, foot, high, reach);
        CrookedTreeFeature.grow(level, random, foot.above(high), wide > 4.5f ? PINE : CLIFF_PINE);
        if (waterfall) {
            fall(level, foot.above(high - 1), random.nextFloat() * Mth.TWO_PI, reach + 2);
        }
    }

    /** Wider at the foot, pinched under each ledge, and rounded at the very top. */
    private static float width(int y, int high, int ledge, float turn, float angle) {
        float up = Mth.clamp((float) y / high, 0, 1);
        float flare = 0.32f * (1 - Math.min(1, up * 4)) * (1 - Math.min(1, up * 4));
        float steps = Mth.positiveModulo(y + 3 * Mth.sin(angle * 2 + turn), ledge) / ledge;
        float round = Mth.sqrt(Math.max(0, 1 - Mth.square(Math.max(0, (y - high + 5) / 6f))));
        return (0.84f + 0.2f * steps + flare) * round;
    }

    /** In vertical streaks, as the rain draws them. */
    private static BlockState rock(RandomSource random, int y, float angle, float turn) {
        float streak = Mth.sin(angle * 9 + turn) + Mth.sin(angle * 4 - turn + y * 0.03f) + (random.nextFloat() - 0.5f) * 0.35f;
        return (streak > 1.0f ? Blocks.CALCITE : streak > -0.7f ? Blocks.STONE : streak > -1.4f ? Blocks.ANDESITE : Blocks.TUFF).defaultBlockState();
    }

    /** Moss, flowers and small pines on the ledges, vines under them. */
    private static void grow(WorldGenLevel level, RandomSource random, BlockPos foot, int high, int reach) {
        int pines = 2 + random.nextInt(3);
        for (int i = 0; i < reach * high * 3; i++) {
            BlockPos at = foot.offset(random.nextInt(2 * reach + 3) - reach - 1, random.nextInt(high + 1), random.nextInt(2 * reach + 3) - reach - 1);
            if (!level.isEmptyBlock(at)) {
                continue;
            }
            if (level.getBlockState(at.below()).is(Blocks.MOSS_BLOCK)) {
                if (pines > 0 && at.getY() > foot.getY() + high / 3 && at.getY() < foot.getY() + high - 6 && level.isEmptyBlock(at.above(3))) {
                    CrookedTreeFeature.grow(level, random, at, CLIFF_PINE);
                    pines--;
                } else {
                    level.setBlock(at, (random.nextInt(4) == 0 ? Blocks.FLOWERING_AZALEA : random.nextInt(3) == 0 ? Blocks.FERN : Blocks.SHORT_GRASS).defaultBlockState(), Block.UPDATE_CLIENTS);
                }
                continue;
            }
            Direction side = Direction.Plane.HORIZONTAL.getRandomDirection(random);
            if (random.nextInt(3) == 0 && level.getBlockState(at.relative(side)).isFaceSturdy(level, at.relative(side), side.getOpposite())) {
                int long_ = 2 + random.nextInt(8);
                for (int down = 0; down < long_ && level.isEmptyBlock(at.below(down)); down++) {
                    level.setBlock(at.below(down), Blocks.VINE.defaultBlockState().setValue(VineBlock.getPropertyForFace(side), true), Block.UPDATE_CLIENTS);
                }
            }
        }
    }

    /** A spring at the edge of the top, that finds its own way down. */
    private static void fall(WorldGenLevel level, BlockPos top, float angle, int reach) {
        BlockPos edge = top;
        for (int i = 0; i <= reach; i++) {
            BlockPos next = top.offset(Math.round(Mth.cos(angle) * i), -2, Math.round(Mth.sin(angle) * i));
            if (level.isEmptyBlock(next)) {
                break;
            }
            edge = next;
        }
        level.setBlock(edge, Blocks.WATER.defaultBlockState(), Block.UPDATE_CLIENTS);
        level.setBlock(edge.above(), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
        level.scheduleTick(edge, Fluids.WATER, 0);
    }
}
