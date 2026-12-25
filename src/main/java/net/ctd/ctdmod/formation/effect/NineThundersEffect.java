package net.ctd.ctdmod.formation.effect;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.ctd.ctdmod.formation.ActiveFormation;
import net.ctd.ctdmod.formation.FormationInsight;
import net.ctd.ctdmod.formation.FormationLevel;
import net.ctd.ctdmod.formation.QiPrice;
import net.ctd.ctdmod.formation.rune.RuneValues;
import net.ctd.ctdmod.formation.rune.effect.RuneEffect;
import net.ctd.ctdmod.insight.InsightTooltip;
import net.minecraft.network.chat.Component;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.Mth;

/**
 * Lightning falls on the enemies of the zone several times. The Qi of the owner then brings it back at once. Without
 * it, the storm has to gather again, see {@link ThunderStorm}.
 *
 * @param powers          what it does at each level
 * @param strikes         how many times it falls before it has to gather
 * @param energyPerStrike energy used each time, in ticks of normal use
 * @param qiKept          share of their Qi the storm always leaves to the owner
 */
public record NineThundersEffect(Map<FormationLevel, Power> powers, int strikes, int energyPerStrike, float qiKept)
        implements FormationEffect {
    private static final int TICKS_PER_SECOND = 20;

    /**
     * @param damage   of each lightning
     * @param recharge seconds before the next series, without Qi
     * @param qiCost   of a series, as a share of the most Qi the owner can hold
     */
    public record Power(float damage, int recharge, float qiCost) {
        static final Codec<Power> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                ExtraCodecs.POSITIVE_FLOAT.fieldOf("damage").forGetter(Power::damage),
                ExtraCodecs.POSITIVE_INT.fieldOf("recharge").forGetter(Power::recharge),
                Codec.floatRange(0, 1).fieldOf("qi_cost").forGetter(Power::qiCost)
        ).apply(instance, Power::new));
    }

    public static final MapCodec<NineThundersEffect> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            FormationLevel.perLevelCodec(Power.CODEC).fieldOf("powers").forGetter(NineThundersEffect::powers),
            ExtraCodecs.POSITIVE_INT.fieldOf("strikes").forGetter(NineThundersEffect::strikes),
            ExtraCodecs.NON_NEGATIVE_INT.fieldOf("energy_per_strike").forGetter(NineThundersEffect::energyPerStrike),
            Codec.floatRange(0, 1).fieldOf("qi_kept").forGetter(NineThundersEffect::qiKept)
    ).apply(instance, NineThundersEffect::new));

    @Override
    public MapCodec<NineThundersEffect> codec() {
        return CODEC;
    }

    @Override
    public List<Component> describe(FormationLevel level) {
        Power power = powers.get(level);
        return List.of(FormationEffect.line("nine_thunders", RuneEffect.number(power.damage())),
                FormationEffect.line("nine_thunders.qi", FormationEffect.percent(power.qiCost())),
                FormationEffect.line("nine_thunders.recharge", FormationEffect.percent(qiKept), power.recharge()),
                FormationEffect.line("nine_thunders.strikes", strikes),
                FormationEffect.line("nine_thunders.cost", FormationEffect.seconds(energyPerStrike)));
    }

    int strikesOf(ActiveFormation formation) {
        return strikes + formation.runes().addWhole(RuneValues.MORE_STRIKES, formation.efficiency());
    }

    float damageOf(ActiveFormation formation) {
        return powers.get(formation.powerLevel()).damage();
    }

    /** What the owner pays for a series, or empty if they are away or must keep their Qi. */
    Optional<QiPrice> priceOf(ActiveFormation formation) {
        float share = powers.get(formation.powerLevel()).qiCost();
        return formation.onlineOwner().map(owner -> QiPrice.of(formation, owner, share))
                .filter(price -> price.leaves(qiKept));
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
