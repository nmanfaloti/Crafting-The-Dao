package net.ctd.ctdmod.formation.effect;

import java.util.List;
import java.util.Map;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.ctd.ctdmod.formation.ActiveFormation;
import net.ctd.ctdmod.formation.FormationInsight;
import net.ctd.ctdmod.formation.FormationLevel;
import net.ctd.ctdmod.formation.rune.RuneValues;
import net.ctd.ctdmod.formation.rune.effect.RuneEffect;
import net.ctd.ctdmod.insight.InsightTooltip;
import net.minecraft.network.chat.Component;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.Mth;

/**
 * Lightning falls on the enemies of the zone several times, then has to gather again, see {@link ThunderStorm}.
 *
 * @param powers          what it does at each level
 * @param strikes         how many times it falls before it has to gather
 * @param energyPerStrike energy used each time, in ticks of normal use
 */
public record NineThundersEffect(Map<FormationLevel, Power> powers, int strikes, int energyPerStrike)
        implements FormationEffect {
    private static final int TICKS_PER_SECOND = 20;

    /**
     * @param damage   of each lightning
     * @param recharge seconds before the next series
     */
    public record Power(float damage, int recharge) {
        static final Codec<Power> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                ExtraCodecs.POSITIVE_FLOAT.fieldOf("damage").forGetter(Power::damage),
                ExtraCodecs.POSITIVE_INT.fieldOf("recharge").forGetter(Power::recharge)
        ).apply(instance, Power::new));
    }

    public static final MapCodec<NineThundersEffect> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            FormationLevel.perLevelCodec(Power.CODEC).fieldOf("powers").forGetter(NineThundersEffect::powers),
            ExtraCodecs.POSITIVE_INT.fieldOf("strikes").forGetter(NineThundersEffect::strikes),
            ExtraCodecs.NON_NEGATIVE_INT.fieldOf("energy_per_strike").forGetter(NineThundersEffect::energyPerStrike)
    ).apply(instance, NineThundersEffect::new));

    @Override
    public MapCodec<NineThundersEffect> codec() {
        return CODEC;
    }

    @Override
    public List<Component> describe(FormationLevel level) {
        Power power = powers.get(level);
        return List.of(FormationEffect.line("nine_thunders", RuneEffect.number(power.damage()), power.recharge()),
                FormationEffect.line("nine_thunders.strikes", strikes),
                FormationEffect.line("nine_thunders.cost", FormationEffect.seconds(energyPerStrike)));
    }

    int strikesOf(ActiveFormation formation) {
        return strikes + formation.runes().addWhole(RuneValues.MORE_STRIKES, formation.efficiency());
    }

    float damageOf(ActiveFormation formation) {
        return powers.get(formation.powerLevel()).damage();
    }

    int rechargeTicks(ActiveFormation formation) {
        return Math.round(powers.get(formation.powerLevel()).recharge() * TICKS_PER_SECOND
                * formation.runes().change(RuneValues.RECHARGE, 1, 1)
                * formation.protectedValue(RuneValues.LINKED_RECHARGE, 1));
    }

    @Override
    public FormationTicker start(ActiveFormation formation) {
        return new ThunderStorm(formation, this);
    }

    @Override
    public void addInsight(ActiveFormation formation, InsightTooltip tooltip) {
        long left = ThunderStorm.savedReadyTime(formation) - formation.level().getGameTime();
        if (left > 0) {
            tooltip.detail(Component.translatable(FormationInsight.KEY + "recharge",
                    Mth.positiveCeilDiv((int) left, TICKS_PER_SECOND)));
        }
    }
}
