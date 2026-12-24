package net.ctd.ctdmod.formation.effect;

import java.util.Map;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.ctd.ctdmod.formation.ActiveFormation;
import net.ctd.ctdmod.formation.FormationLevel;
import net.ctd.ctdmod.formation.rune.RuneValues;
import net.minecraft.util.ExtraCodecs;

/**
 * Brings back to life a player who should die in the zone, then goes out.
 *
 * @param health              for each level, share of their health the player gets back
 * @param invulnerableSeconds how long nothing can hurt them then
 * @param waitMinutes         before the same player can be saved again, wherever they are
 */
public record PhoenixNirvanaEffect(Map<FormationLevel, Float> health, int invulnerableSeconds, int waitMinutes)
        implements FormationEffect {
    private static final int TICKS_PER_SECOND = 20;
    private static final int TICKS_PER_MINUTE = 60 * TICKS_PER_SECOND;

    public static final MapCodec<PhoenixNirvanaEffect> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            FormationLevel.perLevelCodec(Codec.floatRange(0, 1)).fieldOf("health")
                    .forGetter(PhoenixNirvanaEffect::health),
            ExtraCodecs.NON_NEGATIVE_INT.fieldOf("invulnerable_seconds")
                    .forGetter(PhoenixNirvanaEffect::invulnerableSeconds),
            ExtraCodecs.NON_NEGATIVE_INT.fieldOf("wait_minutes").forGetter(PhoenixNirvanaEffect::waitMinutes)
    ).apply(instance, PhoenixNirvanaEffect::new));

    @Override
    public MapCodec<PhoenixNirvanaEffect> codec() {
        return CODEC;
    }

    /** Share of their health a player gets back now. */
    float healthOf(ActiveFormation formation) {
        return formation.runes().change(RuneValues.REBIRTH_HEALTH, health.get(formation.powerLevel()), 1)
                * formation.efficiency();
    }

    /** What the player remembers of being saved at this time. */
    Rebirth rebirthAt(ActiveFormation formation, long time) {
        float wait = waitMinutes * TICKS_PER_MINUTE * formation.runes().change(RuneValues.REBIRTH_WAIT, 1, 1);
        return new Rebirth(time + invulnerableSeconds * TICKS_PER_SECOND, time + Math.round(wait));
    }

    static float cornerChance(ActiveFormation formation) {
        return formation.runes().change(RuneValues.CORNER_CHANCE, 0, 1);
    }
}
