package net.ctd.ctdmod.formation.effect;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.ctd.ctdmod.formation.ActiveFormation;
import net.ctd.ctdmod.formation.FormationLevel;
import net.ctd.ctdmod.formation.rune.RuneValues;
import net.ctd.ctdmod.formation.rune.effect.HealOnKillEffect;
import net.ctd.ctdmod.formation.rune.effect.RuneEffect;
import net.minecraft.network.chat.Component;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

/**
 * Feeds on the life of its owner, who hits harder and gains more Qi while they stay in the zone, see
 * {@link BloodPact}.
 *
 * @param bonus           for each level, share added to the damage and to the Qi gain
 * @param health          taken from the owner each time
 * @param seconds         between two times
 * @param minHealth       it goes out rather than leaving less to the owner
 * @param absenceSeconds  it goes out when the owner is away for this long
 * @param healthPerKill   given back for each enemy killed in the zone
 * @param maxQiMultiplier what the Qi gain is multiplied by at most, with all the other formations
 */
public record BloodSacrificeEffect(Map<FormationLevel, Float> bonus, float health, int seconds, float minHealth,
        int absenceSeconds, float healthPerKill, float maxQiMultiplier) implements FormationEffect {
    public static final MapCodec<BloodSacrificeEffect> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            FormationLevel.perLevelCodec(Codec.floatRange(0, Float.MAX_VALUE)).fieldOf("bonus")
                    .forGetter(BloodSacrificeEffect::bonus),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("health").forGetter(BloodSacrificeEffect::health),
            ExtraCodecs.POSITIVE_INT.fieldOf("seconds").forGetter(BloodSacrificeEffect::seconds),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("min_health").forGetter(BloodSacrificeEffect::minHealth),
            ExtraCodecs.POSITIVE_INT.fieldOf("absence_seconds").forGetter(BloodSacrificeEffect::absenceSeconds),
            Codec.floatRange(0, Float.MAX_VALUE).fieldOf("health_per_kill")
                    .forGetter(BloodSacrificeEffect::healthPerKill),
            Codec.floatRange(1, Float.MAX_VALUE).fieldOf("max_qi_multiplier")
                    .forGetter(BloodSacrificeEffect::maxQiMultiplier)
    ).apply(instance, BloodSacrificeEffect::new));

    @Override
    public MapCodec<BloodSacrificeEffect> codec() {
        return CODEC;
    }

    @Override
    public List<Component> describe(FormationLevel level) {
        return List.of(FormationEffect.line("blood_sacrifice", FormationEffect.percent(bonus.get(level))),
                FormationEffect.line("blood_sacrifice.cost", RuneEffect.number(health), seconds,
                        RuneEffect.number(minHealth)),
                FormationEffect.line("blood_sacrifice.kill", RuneEffect.number(healthPerKill)),
                FormationEffect.line("blood_sacrifice.absence", absenceSeconds),
                FormationEffect.line("max_qi", RuneEffect.number(maxQiMultiplier)));
    }

    @Override
    public FormationTicker start(ActiveFormation formation) {
        return new BloodPact(formation, this);
    }

    /** The formation feeding on an entity now. Overlapping ones do not add up: the strongest one counts. */
    public static Optional<ActiveFormation> of(LivingEntity entity) {
        return !(entity instanceof Player player) || !player.isAlive() ? Optional.empty()
                : Lingering.formationsOver(player).stream()
                        .filter(formation -> player.getUUID().equals(formation.owner())
                                && formation.formation().effect() instanceof BloodSacrificeEffect)
                        .max(Comparator.comparingDouble(formation ->
                                ((BloodSacrificeEffect) formation.formation().effect()).damageBonusOf(formation)));
    }

    float qiBonusOf(ActiveFormation formation) {
        return bonus.get(formation.powerLevel());
    }

    float damageBonusOf(ActiveFormation formation) {
        return formation.runes().change(RuneValues.SACRIFICE_DAMAGE, qiBonusOf(formation), 1);
    }

    float costOf(ActiveFormation formation) {
        return health * formation.runes().change(RuneValues.BLOOD_COST, 1, 1);
    }

    float killHealthOf(ActiveFormation formation) {
        return healthPerKill + (float) formation.runes().effects(HealOnKillEffect.class)
                .mapToDouble(applied -> applied.effect().health() * applied.strength()).sum();
    }
}
