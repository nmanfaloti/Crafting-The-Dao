package net.ctd.ctdmod.formation.source;

import java.util.List;
import java.util.Map;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.ctd.ctdmod.formation.ActiveFormation;
import net.ctd.ctdmod.formation.FormationCenter;
import net.ctd.ctdmod.formation.FormationInsight;
import net.ctd.ctdmod.formation.FormationLevel;
import net.ctd.ctdmod.formation.effect.FormationEffect;
import net.ctd.ctdmod.formation.effect.FormationTicker;
import net.ctd.ctdmod.formation.rune.RuneValues;
import net.ctd.ctdmod.formation.rune.effect.RuneEffect;
import net.ctd.ctdmod.insight.InsightTooltip;
import net.minecraft.network.chat.Component;
import net.minecraft.util.ExtraCodecs;

/**
 * Collects the Qi of the air for the formations linked to the same Great Protection, see {@link SpiritSource}.
 *
 * @param feeds          for each level, how many normal formations it feeds all the time
 * @param reserveMinutes for each level, how long it takes to fill its reserve
 * @param veinFactor     multiplies what it collects when there is a spirit vein in the zone
 * @param highAltitude   from this height on, it is high in the sky for its runes
 */
public record SpiritSourceEffect(Map<FormationLevel, Float> feeds, Map<FormationLevel, Integer> reserveMinutes,
        float veinFactor, int highAltitude) implements FormationEffect {
    static final int TICKS_PER_MINUTE = 1200;

    public static final MapCodec<SpiritSourceEffect> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            FormationLevel.perLevelCodec(ExtraCodecs.POSITIVE_FLOAT).fieldOf("feeds")
                    .forGetter(SpiritSourceEffect::feeds),
            FormationLevel.perLevelCodec(ExtraCodecs.POSITIVE_INT).fieldOf("reserve_minutes")
                    .forGetter(SpiritSourceEffect::reserveMinutes),
            Codec.floatRange(1, 100).fieldOf("vein_factor").forGetter(SpiritSourceEffect::veinFactor),
            Codec.INT.fieldOf("high_altitude").forGetter(SpiritSourceEffect::highAltitude)
    ).apply(instance, SpiritSourceEffect::new));

    @Override
    public MapCodec<SpiritSourceEffect> codec() {
        return CODEC;
    }

    @Override
    public List<Component> describe(FormationLevel level) {
        return List.of(FormationEffect.line("spirit_source", RuneEffect.number(feeds.get(level))),
                FormationEffect.line("spirit_source.reserve", reserveMinutes.get(level)),
                FormationEffect.line("spirit_source.vein", RuneEffect.number(veinFactor)),
                FormationEffect.line("spirit_source.alone"));
    }

    float feedsOf(ActiveFormation formation) {
        return feeds.get(formation.powerLevel());
    }

    /** The most it can keep, in ticks of use of a normal formation. */
    float reserveOf(ActiveFormation formation) {
        return feedsOf(formation) * reserveMinutes.get(formation.powerLevel()) * TICKS_PER_MINUTE
                * formation.runes().change(RuneValues.QI_RESERVE, 1, 1);
    }

    @Override
    public FormationTicker start(ActiveFormation formation) {
        return new SpiritSource(formation, this);
    }

    /** Its circle is only complete once it is linked. */
    @Override
    public boolean isReady(ActiveFormation formation) {
        return FormationCenter.runnerAt(formation.level(), formation.shape().core())
                .filter(runner -> runner.protector().isActive()).isPresent();
    }

    @Override
    public void addInsight(ActiveFormation formation, InsightTooltip tooltip) {
        CollectedQi collected = CollectedQi.of(formation);
        float minute = feedsOf(formation) * TICKS_PER_MINUTE;
        tooltip.detail(Component.translatable(FormationInsight.KEY + "source.reserve",
                (int) (collected.reserve() / minute), Math.round(reserveOf(formation) / minute)));
        tooltip.detail(collected.blocked() ? Component.translatable(FormationInsight.KEY + "source.blocked")
                : Component.translatable(FormationInsight.KEY + "source.rate", RuneEffect.number(collected.rate())));
        if (!isReady(formation)) {
            tooltip.nextStep(Component.translatable(FormationInsight.KEY + "source.link_first"));
        }
    }
}
