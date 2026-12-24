package net.ctd.ctdmod.formation.rune.effect;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.ctd.ctdmod.formation.ActiveFormation;
import net.ctd.ctdmod.formation.FormationFriends;
import net.ctd.ctdmod.formation.FormationManager;
import net.ctd.ctdmod.formation.effect.FormationStrike;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.entity.LivingEntity;

/**
 * Hurts the enemies of the zone little by little. Overlapping zones do not add up: the strongest one counts.
 *
 * @param damage  given each time
 * @param seconds between two times
 */
public record HurtEnemiesEffect(float damage, int seconds) implements RuneEffect {
    private static final int TICKS_PER_SECOND = 20;

    public static final MapCodec<HurtEnemiesEffect> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("damage").forGetter(HurtEnemiesEffect::damage),
            ExtraCodecs.POSITIVE_INT.fieldOf("seconds").forGetter(HurtEnemiesEffect::seconds)
    ).apply(instance, HurtEnemiesEffect::new));

    @Override
    public MapCodec<HurtEnemiesEffect> codec() {
        return CODEC;
    }

    @Override
    public Component describe(float strength) {
        return RuneEffect.line("hurt_enemies", RuneEffect.number(damage * strength), seconds);
    }

    /** All formations do it at the same moments, so that an enemy is hurt by only one of them. */
    @Override
    public void tick(ActiveFormation formation, ServerLevel level, float strength) {
        if (level.getGameTime() / TICKS_PER_SECOND % seconds != 0) {
            return;
        }
        for (LivingEntity enemy : FormationFriends.enemiesIn(formation)) {
            if (FormationManager.isStrongestAt(formation, enemy.position(), other -> powerOn(other, enemy))) {
                enemy.hurt(enemy.damageSources().source(FormationStrike.PRESSURE),
                        FormationStrike.runeDamageOf(formation, damage * strength));
            }
        }
    }

    private static double powerOn(ActiveFormation formation, LivingEntity enemy) {
        double power = formation.runes().effects(HurtEnemiesEffect.class)
                .mapToDouble(applied -> applied.effect().damage() * applied.strength() / applied.effect().seconds())
                .sum();
        return power > 0 && FormationFriends.isEnemy(formation, enemy) 
                ? FormationStrike.runeDamageOf(formation, (float) power) : 0;
    }
}
