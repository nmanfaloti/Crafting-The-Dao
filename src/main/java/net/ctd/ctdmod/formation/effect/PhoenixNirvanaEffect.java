package net.ctd.ctdmod.formation.effect;

import java.util.List;
import java.util.Map;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.ctd.ctdmod.core.definition.CTDMobEffects;
import net.ctd.ctdmod.formation.ActiveFormation;
import net.ctd.ctdmod.formation.FormationLevel;
import net.ctd.ctdmod.formation.rune.RuneValues;
import net.minecraft.network.chat.Component;
import net.minecraft.util.ExtraCodecs;

/**
 * Brings back to life a player who should die in the zone, then goes out.
 *
 * @param health              for each level, share of their health the player gets back
 * @param invulnerableSeconds how long nothing can hurt them then
 * @param qiCost              of being saved, as a share of the most Qi the player can hold
 */
public record PhoenixNirvanaEffect(Map<FormationLevel, Float> health, int invulnerableSeconds, float qiCost)
        implements FormationEffect {
    public static final MapCodec<PhoenixNirvanaEffect> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            FormationLevel.perLevelCodec(Codec.floatRange(0, 1)).fieldOf("health")
                    .forGetter(PhoenixNirvanaEffect::health),
            ExtraCodecs.NON_NEGATIVE_INT.fieldOf("invulnerable_seconds")
                    .forGetter(PhoenixNirvanaEffect::invulnerableSeconds),
            Codec.floatRange(0, 1).fieldOf("qi_cost").forGetter(PhoenixNirvanaEffect::qiCost)
    ).apply(instance, PhoenixNirvanaEffect::new));

    @Override
    public MapCodec<PhoenixNirvanaEffect> codec() {
        return CODEC;
    }

    @Override
    public List<Component> describe(FormationLevel level) {
        return List.of(FormationEffect.line("phoenix_nirvana", FormationEffect.percent(health.get(level))),
                FormationEffect.line("phoenix_nirvana.invulnerable", invulnerableSeconds),
                FormationEffect.line("phoenix_nirvana.qi", FormationEffect.percent(qiCost)));
    }

    /** Share of their health the saved one gets back now. */
    float healthOf(ActiveFormation formation) {
        return formation.runes().change(RuneValues.REBIRTH_HEALTH, health.get(formation.powerLevel()), 1)
                * formation.efficiency();
    }

    /** What someone remembers of being saved at this time. */
    Rebirth rebirthAt(ActiveFormation formation, long time) {
        return new Rebirth(time + CTDMobEffects.ticks(formation.runes().change(RuneValues.INVULNERABLE_SECONDS,
                invulnerableSeconds, formation.efficiency())));
    }

    static float cornerChance(ActiveFormation formation) {
        return formation.runes().change(RuneValues.CORNER_CHANCE, 0, 1);
    }
}
