package net.ctd.ctdmod.formation.extermination;

import java.util.List;
import java.util.Optional;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.ctd.ctdmod.formation.ActiveFormation;
import net.ctd.ctdmod.formation.FormationFriends;
import net.ctd.ctdmod.formation.FormationInsight;
import net.ctd.ctdmod.formation.FormationLevel;
import net.ctd.ctdmod.formation.FormationManager;
import net.ctd.ctdmod.formation.effect.FormationEffect;
import net.ctd.ctdmod.formation.effect.FormationTicker;
import net.ctd.ctdmod.formation.rune.RuneValues;
import net.ctd.ctdmod.formation.rune.effect.RuneEffect;
import net.ctd.ctdmod.insight.InsightTooltip;
import net.minecraft.network.chat.Component;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;

/**
 * Puts a giant sword on each side of the zone, each doing something to all the enemies. They can be knocked down.
 *
 * @param damage             given by the {@link SwordGate#SLAYING} sword
 * @param damageSeconds      between two times
 * @param slowness           share of their speed taken by the {@link SwordGate#TRAPPING} one
 * @param armorPiercing      share of their armour ignored with the {@link SwordGate#PIERCING} one
 * @param executionThreshold share of their health under which the {@link SwordGate#EXECUTING} one acts
 * @param executionFactor    what it multiplies the damage by
 * @param swordHealth        damage that knocks a sword down
 * @param returnSeconds      before it stands again
 */
public record ExterminationEffect(float damage, int damageSeconds, float slowness, float armorPiercing,
        float executionThreshold, float executionFactor, float swordHealth, int returnSeconds)
        implements FormationEffect {
    static final int TICKS_PER_SECOND = 20;
    private static final Codec<Float> SHARE = Codec.floatRange(0, 1);

    public static final MapCodec<ExterminationEffect> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("damage").forGetter(ExterminationEffect::damage),
            ExtraCodecs.POSITIVE_INT.fieldOf("damage_seconds").forGetter(ExterminationEffect::damageSeconds),
            SHARE.fieldOf("slowness").forGetter(ExterminationEffect::slowness),
            SHARE.fieldOf("armor_piercing").forGetter(ExterminationEffect::armorPiercing),
            SHARE.fieldOf("execution_threshold").forGetter(ExterminationEffect::executionThreshold),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("execution_factor").forGetter(ExterminationEffect::executionFactor),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("sword_health").forGetter(ExterminationEffect::swordHealth),
            ExtraCodecs.NON_NEGATIVE_INT.fieldOf("return_seconds").forGetter(ExterminationEffect::returnSeconds)
    ).apply(instance, ExterminationEffect::new));

    @Override
    public MapCodec<ExterminationEffect> codec() {
        return CODEC;
    }

    @Override
    public List<Component> describe(FormationLevel level) {
        return List.of(
                FormationEffect.line("extermination.slaying", SwordGate.SLAYING.displayName(),
                        RuneEffect.number(damage), damageSeconds),
                FormationEffect.line("extermination.trapping", SwordGate.TRAPPING.displayName(),
                        FormationEffect.percent(slowness)),
                FormationEffect.line("extermination.piercing", SwordGate.PIERCING.displayName(),
                        FormationEffect.percent(armorPiercing)),
                FormationEffect.line("extermination.executing", SwordGate.EXECUTING.displayName(),
                        RuneEffect.number(executionFactor), FormationEffect.percent(executionThreshold)),
                FormationEffect.line("extermination.health", RuneEffect.number(swordHealth), returnSeconds));
    }

    /** The formation whose sword of a kind acts on an enemy, if any. Those that overlap do not add up. */
    static Optional<ActiveFormation> over(LivingEntity enemy, SwordGate gate) {
        long time = enemy.level().getGameTime();
        return FormationManager.strongestAt(enemy.level(), enemy.position(),
                formation -> formation.formation().effect() instanceof ExterminationEffect
                        && gate.isActing(formation, time)
                        && FormationFriends.isEnemy(formation, enemy) ? formation.efficiency() : 0);
    }

    float slownessOf(ActiveFormation formation) {
        return formation.runes().change(RuneValues.SLOWNESS, slowness, 1) * formation.efficiency();
    }

    float armorPiercingOf(ActiveFormation formation) {
        return formation.runes().change(RuneValues.ARMOR_PIERCING, armorPiercing, 1) * formation.efficiency();
    }

    float executionThresholdOf(ActiveFormation formation) {
        return formation.runes().change(RuneValues.EXECUTION_THRESHOLD, executionThreshold, formation.efficiency());
    }

    float swordHealthOf(ActiveFormation formation) {
        return swordHealth * formation.runes().change(RuneValues.SWORD_HEALTH, 1, 1);
    }

    int returnTicks(ActiveFormation formation) {
        return Math.round(returnSeconds * TICKS_PER_SECOND * formation.runes().change(RuneValues.SWORD_RETURN, 1, 1));
    }

    @Override
    public FormationTicker start(ActiveFormation formation) {
        return new Extermination(formation, this);
    }

    @Override
    public void addInsight(ActiveFormation formation, InsightTooltip tooltip) {
        long time = formation.level().getGameTime();
        float health = swordHealthOf(formation);
        for (SwordGate gate : SwordGate.ALL) {
            SwordState state = gate.stateOf(formation);
            tooltip.detail(state.isStanding(time)
                    ? Component.translatable(FormationInsight.KEY + "sword_health", gate.displayName(),
                            Mth.ceil(health - state.damage()), Math.round(health))
                    : Component.translatable(FormationInsight.KEY + "sword_fallen", gate.displayName(),
                            Mth.positiveCeilDiv((int) (state.returnAt() - time), TICKS_PER_SECOND)));
        }
    }
}
