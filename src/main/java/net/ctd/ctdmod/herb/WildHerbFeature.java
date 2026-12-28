package net.ctd.ctdmod.herb;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import java.util.Optional;
import net.ctd.ctdmod.herb.guardian.GuardianKind;
import net.ctd.ctdmod.herb.guardian.HerbGuardian;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.RandomSource;
import net.minecraft.util.random.WeightedEntry;
import net.minecraft.util.random.WeightedRandomList;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;

/**
 * Wild herbs, on the same soils as those that are sown. There is no light yet when they are placed: only the water they need
 * is looked for.
 */
public class WildHerbFeature extends Feature<WildHerbFeature.Config> {
    /**
     * @param herb  what grows
     * @param tries places looked at around the first
     * @param most  how many can grow there
     * @param spread how far from the first, in blocks
     * @param ages  how old they can be, and how often
     * @param guardian the beast that settles by the oldest one if it is strong, see {@link #isStrong}
     */
    public record Config(Block herb, int tries, int most, int spread, WeightedRandomList<WeightedEntry.Wrapper<Integer>> ages,
                         Optional<GuardianKind> guardian) implements FeatureConfiguration {
        public static final Codec<Config> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                BuiltInRegistries.BLOCK.byNameCodec().fieldOf("herb").forGetter(Config::herb),
                ExtraCodecs.POSITIVE_INT.fieldOf("tries").forGetter(Config::tries),
                ExtraCodecs.POSITIVE_INT.fieldOf("most").forGetter(Config::most),
                ExtraCodecs.POSITIVE_INT.fieldOf("spread").forGetter(Config::spread),
                WeightedRandomList.codec(WeightedEntry.Wrapper.codec(ExtraCodecs.intRange(HerbAge.CENTURY, HerbAge.OLDEST))).fieldOf("ages").forGetter(Config::ages),
                GuardianKind.CODEC.optionalFieldOf("guardian").forGetter(Config::guardian)
        ).apply(instance, Config::new));
    }

    public WildHerbFeature() {
        super(Config.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<Config> context) {
        Config config = context.config();
        if (!(config.herb() instanceof HerbBlock herb)) {
            return false;
        }
        WorldGenLevel level = context.level();
        RandomSource random = context.random();
        int grown = 0;
        BlockPos oldest = null;
        int years = 0;
        for (int i = 0; i < config.tries() && grown < config.most(); i++) {
            BlockPos pos = i == 0 ? context.origin() : context.origin().offset(around(random, config.spread()), around(random, 2), around(random, config.spread()));
            BlockState plant = config.ages().getRandom(random).map(age -> herb.aged(age.data())).orElse(herb.defaultBlockState());
            if (level.isEmptyBlock(pos) && plant.canSurvive(level, pos)
                    && (herb.need() != HerbNeed.WATER || herb.need().isMet(level, pos))) {
                level.setBlock(pos, plant, Block.UPDATE_CLIENTS);
                grown++;
                if (HerbBlock.years(plant) > years) {
                    years = HerbBlock.years(plant);
                    oldest = pos;
                }
            }
        }
        if (oldest != null && config.guardian().isPresent() && isStrong(herb, years)) {
            HerbGuardian.settle(level, oldest, config.guardian().get(), HerbStage.of(years), random);
        }
        return grown > 0;
    }

    /** Mature ones, and all those that give a constitution. */
    private static boolean isStrong(HerbBlock herb, int years) {
        return herb.isRare() || years >= HerbStage.MATURE.years();
    }

    private static int around(RandomSource random, int spread) {
        return random.nextInt(spread + 1) - random.nextInt(spread + 1);
    }
}
