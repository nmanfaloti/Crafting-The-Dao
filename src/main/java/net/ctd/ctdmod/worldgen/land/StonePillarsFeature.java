package net.ctd.ctdmod.worldgen.land;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.Optional;
import net.ctd.ctdmod.core.definition.CTDLands;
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
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;
import net.minecraft.world.level.material.Fluids;

/** Tall pillars of pale stone, close together: ribbed by the rain, with ledges where moss and pines hold on, and water that falls from the highest. */
public class StonePillarsFeature extends Feature<StonePillarsFeature.Pillars> {
    private static final int ROOTS = 32;
    /** How far from the middle a pillar may stand: with its own width, no farther than the game lets a feature reach. */
    private static final float APART = 8;
    private static final float WATERFALL = 0.45f;

    /**
     * @param most how many together at most
     * @param wide half the width of the tallest, give or take
     * @param strata the colors of the rock, one for each height; none for pale stone in streaks
     * @param tree   what grows on them
     */
    public record Pillars(int most, int lowest, int highest, float wide, List<BlockState> strata, BlockState top, CrookedTreeFeature.Tree tree, boolean plants) implements FeatureConfiguration {
        public static final Codec<Pillars> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Codec.intRange(1, 6).fieldOf("most").forGetter(Pillars::most),
                Codec.intRange(4, 100).fieldOf("lowest").forGetter(Pillars::lowest),
                Codec.intRange(4, 100).fieldOf("highest").forGetter(Pillars::highest),
                Codec.floatRange(1, 6).fieldOf("wide").forGetter(Pillars::wide),
                BlockState.CODEC.listOf().optionalFieldOf("strata", List.of()).forGetter(Pillars::strata),
                BlockState.CODEC.fieldOf("top").forGetter(Pillars::top),
                CrookedTreeFeature.Tree.CODEC.fieldOf("tree").forGetter(Pillars::tree),
                Codec.BOOL.optionalFieldOf("plants", true).forGetter(Pillars::plants)
        ).apply(instance, Pillars::new));
    }

    public StonePillarsFeature() {
        super(Pillars.CODEC);
    }

    static CrookedTreeFeature.Tree pine(int lowest, int highest, int crown) {
        return new CrookedTreeFeature.Tree(Blocks.SPRUCE_LOG.defaultBlockState(), Optional.of(CTDLands.CLOUD_PINE_NEEDLES.block().defaultBlockState()), lowest, highest, 0.4f, crown);
    }

    @Override
    public boolean place(FeaturePlaceContext<StonePillarsFeature.Pillars> context) {
        WorldGenLevel level = context.level();
        RandomSource random = context.random();
        BlockPos middle = context.origin();
        Pillars pillars = context.config();
        int count = 1 + random.nextInt(pillars.most);
        float turn = random.nextFloat() * Mth.TWO_PI;
        int tallest = Mth.nextInt(random, pillars.lowest, pillars.highest);
        for (int i = 0; i < count; i++) {
            float away = i == 0 ? 0 : APART * Math.min(1, pillars.wide / 4) * (0.7f + 0.3f * random.nextFloat());
            float angle = turn + i * Mth.TWO_PI / Math.max(1, count - 1);
            int x = middle.getX() + Math.round(Mth.cos(angle) * away);
            int z = middle.getZ() + Math.round(Mth.sin(angle) * away);
            BlockPos foot = new BlockPos(x, level.getHeight(Heightmap.Types.OCEAN_FLOOR, x, z), z);
            int high = i == 0 ? tallest : Math.round(tallest * (0.35f + 0.5f * random.nextFloat()));
            float wide = pillars.wide * (i == 0 ? 0.8f + random.nextFloat() * 0.4f : 0.45f + random.nextFloat() * 0.35f);
            if (foot.getY() + high + 24 < level.getMaxBuildHeight()) {
                pillar(level, random, pillars, foot, high, wide, i == 0 && pillars.wide > 4 && pillars.strata.isEmpty() && random.nextFloat() < WATERFALL);
            }
        }
        return true;
    }

    private static void pillar(WorldGenLevel level, RandomSource random, Pillars pillars, BlockPos foot, int high, float wide, boolean waterfall) {
        float turn = random.nextFloat() * Mth.TWO_PI;
        int ribs = 5 + random.nextInt(4);
        int ledge = 9 + random.nextInt(6);
        int reach = Mth.ceil(wide * 1.45f);
        for (int x = -reach; x <= reach; x++) {
            for (int z = -reach; z <= reach; z++) {
                float angle = (float) Mth.atan2(z, x);
                float far = Mth.sqrt(x * x + z * z);
                float rib = 1 + 0.10f * Mth.sin(ribs * angle + turn) + 0.12f * Mth.sin(2 * angle - turn);
                for (int y = roots(level, foot.offset(x, 0, z)); y < high; y++) {
                    if (far > wide * rib * width(y, high, ledge, turn, angle)) {
                        continue;
                    }
                    BlockPos at = foot.offset(x, y, z);
                    boolean top = y == high - 1 || far > wide * rib * width(y + 1, high, ledge, turn, angle);
                    if (y >= 0 || !level.getBlockState(at).isSolid()) {
                        level.setBlock(at, top ? pillars.top : pillars.strata.isEmpty() ? rock(random, y, angle, turn) : GroundFeature.strata(pillars.strata, at), Block.UPDATE_CLIENTS);
                    }
                }
            }
        }
        if (pillars.plants) {
            grow(level, random, pillars, foot, high, reach);
        }
        if (wide > 2 || random.nextInt(3) == 0) {
            CrookedTreeFeature.grow(level, random, foot.above(high), sized(pillars.tree, wide > 4.5f ? 7 : 3, wide > 4.5f ? 11 : 5, wide > 4.5f ? 5 : 3));
        }
        if (waterfall) {
            fall(level, foot.above(high - 1), random.nextFloat() * Mth.TWO_PI, reach + 2);
        }
    }

    /** Down to the ground under this column, which may be much lower on a slope. */
    private static int roots(WorldGenLevel level, BlockPos at) {
        int down = -1;
        while (down > -ROOTS && !level.getBlockState(at.above(down)).isSolid()) {
            down--;
        }
        return down;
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
    private static void grow(WorldGenLevel level, RandomSource random, Pillars pillars, BlockPos foot, int high, int reach) {
        int pines = high > 25 ? 2 + random.nextInt(3) : 0;
        for (int i = 0; i < reach * high * 3; i++) {
            BlockPos at = foot.offset(random.nextInt(2 * reach + 3) - reach - 1, random.nextInt(high + 1), random.nextInt(2 * reach + 3) - reach - 1);
            if (!level.isEmptyBlock(at)) {
                continue;
            }
            if (level.getBlockState(at.below()).is(pillars.top.getBlock())) {
                if (pines > 0 && at.getY() > foot.getY() + high / 3 && at.getY() < foot.getY() + high - 6 && level.isEmptyBlock(at.above(3))) {
                    CrookedTreeFeature.grow(level, random, at, sized(pillars.tree, 3, 4, 3));
                    pines--;
                } else {
                    level.setBlock(at, plant(random), Block.UPDATE_CLIENTS);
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

    private static CrookedTreeFeature.Tree sized(CrookedTreeFeature.Tree tree, int lowest, int highest, int crown) {
        return new CrookedTreeFeature.Tree(tree.wood(), tree.leaves(), lowest, highest, tree.bends(), crown);
    }

    static BlockState plant(RandomSource random) {
        return (switch (random.nextInt(9)) {
            case 0 -> Blocks.FLOWERING_AZALEA;
            case 1 -> Blocks.AZALEA;
            case 2, 3 -> Blocks.FERN;
            case 4 -> Blocks.OXEYE_DAISY;
            default -> Blocks.SHORT_GRASS;
        }).defaultBlockState();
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
