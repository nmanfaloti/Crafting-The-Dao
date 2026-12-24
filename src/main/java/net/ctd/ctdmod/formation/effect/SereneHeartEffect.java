package net.ctd.ctdmod.formation.effect;

import java.util.Map;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.ctd.ctdmod.formation.ActiveFormation;
import net.ctd.ctdmod.formation.FormationLevel;
import net.ctd.ctdmod.formation.rune.RuneValues;

/**
 * Calms those who meditate in the zone: the longer they stay still, the more Qi they gain, see {@link Serenity}.
 *
 * @param maxBonus       for each level, the largest share added to the Qi gain
 * @param bonusPerMinute share added after each minute
 * @param maxMultiplier  what the Qi gain is multiplied by at most, with all the other formations
 */
public record SereneHeartEffect(Map<FormationLevel, Float> maxBonus, float bonusPerMinute, float maxMultiplier)
        implements FormationEffect {
    private static final int TICKS_PER_MINUTE = 1200;

    public static final MapCodec<SereneHeartEffect> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            FormationLevel.perLevelCodec(Codec.floatRange(0, Float.MAX_VALUE)).fieldOf("max_bonus")
                    .forGetter(SereneHeartEffect::maxBonus),
            Codec.floatRange(0, Float.MAX_VALUE).fieldOf("bonus_per_minute")
                    .forGetter(SereneHeartEffect::bonusPerMinute),
            Codec.floatRange(1, Float.MAX_VALUE).fieldOf("max_multiplier").forGetter(SereneHeartEffect::maxMultiplier)
    ).apply(instance, SereneHeartEffect::new));

    @Override
    public MapCodec<SereneHeartEffect> codec() {
        return CODEC;
    }

    float maxBonusOf(ActiveFormation formation) {
        return formation.runes().change(RuneValues.SERENITY_MAX, maxBonus.get(formation.powerLevel()), 1);
    }

    /** Ticks of calm before the bonus grows. */
    float ticksPerStep(ActiveFormation formation) {
        return TICKS_PER_MINUTE / formation.runes().change(RuneValues.SERENITY_SPEED, 1, 1);
    }

    /** Share of the bonus left after a move. */
    static float keptShare(ActiveFormation formation) {
        return Math.min(1, formation.runes().change(RuneValues.SERENITY_KEPT, 0, 1));
    }

    /** What the damage taken while meditating is multiplied by. */
    static float damageFactor(ActiveFormation formation) {
        return formation.runes().change(RuneValues.MEDITATION_DAMAGE, 1, formation.efficiency());
    }
}
