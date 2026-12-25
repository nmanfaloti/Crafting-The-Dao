package net.ctd.ctdmod.formation.concealment;

import java.util.List;
import java.util.Map;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.ctd.ctdmod.formation.ActiveFormation;
import net.ctd.ctdmod.formation.FormationInsight;
import net.ctd.ctdmod.formation.FormationLevel;
import net.ctd.ctdmod.formation.Zone;
import net.ctd.ctdmod.formation.effect.FormationEffect;
import net.ctd.ctdmod.formation.effect.FormationTicker;
import net.ctd.ctdmod.formation.rune.RuneValues;
import net.ctd.ctdmod.insight.InsightTooltip;
import net.minecraft.network.chat.Component;
import net.minecraft.util.ExtraCodecs;

/**
 * Hides all that is in the zone from strangers, who see the natural terrain instead, see {@link Concealment}.
 *
 * @param heights     for each level, how many blocks above the centre are hidden
 * @param returnTicks how long after they left the zone strangers see it no more
 */
public record ConcealmentEffect(Map<FormationLevel, Integer> heights, int returnTicks) implements FormationEffect {
    public static final MapCodec<ConcealmentEffect> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            FormationLevel.perLevelCodec(ExtraCodecs.POSITIVE_INT).fieldOf("heights")
                    .forGetter(ConcealmentEffect::heights),
            ExtraCodecs.NON_NEGATIVE_INT.fieldOf("return_ticks").forGetter(ConcealmentEffect::returnTicks)
    ).apply(instance, ConcealmentEffect::new));

    @Override
    public MapCodec<ConcealmentEffect> codec() {
        return CODEC;
    }

    @Override
    public List<Component> describe(FormationLevel level) {
        return List.of(FormationEffect.line("concealment", heights.get(level)),
                FormationEffect.line("concealment.return", FormationEffect.seconds(returnTicks)));
    }

    int heightOf(ActiveFormation formation) {
        return Math.round(heights.get(formation.powerLevel())
                * formation.runes().change(RuneValues.HIDDEN_HEIGHT, 1, 1));
    }

    /** All that it hides. */
    @Override
    public Zone zoneOf(ActiveFormation formation) {
        return HiddenZone.of(formation.shape(), heightOf(formation), formation.level());
    }

    @Override
    public FormationTicker start(ActiveFormation formation) {
        return new Concealment(formation, this);
    }

    @Override
    public void addInsight(ActiveFormation formation, InsightTooltip tooltip) {
        tooltip.detail(Component.translatable(FormationInsight.KEY + "hidden_height", heightOf(formation)));
        tooltip.detail(FormationEffect.line("concealment.return", FormationEffect.seconds(returnTicks)));
    }
}
