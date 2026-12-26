package net.ctd.ctdmod.formation.effect;

import net.ctd.ctdmod.core.definition.CTDMobEffects;
import net.ctd.ctdmod.formation.Cooldowns;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;

/** Keeps an enemy from walking and jumping for a moment. */
public final class FormationStun {
    /** The same enemy cannot be held again before, whatever formation does it. */
    private static final int WAIT_TICKS = 100;

    private FormationStun() {
    }

    /** Holds an enemy, unless it is a boss or was held a moment ago. */
    public static void hold(LivingEntity enemy, float seconds) {
        hold(enemy, seconds, ParticleTypes.ELECTRIC_SPARK);
    }

    /** The same, with something else around it. Returns whether it is held. */
    public static boolean hold(LivingEntity enemy, float seconds, ParticleOptions particle) {
        boolean held = !GravityFieldEffect.isBoss(enemy) && Cooldowns.start(enemy, "stun", WAIT_TICKS);
        if (held) {
            CTDMobEffects.give(enemy, CTDMobEffects.SLOWED, 1, CTDMobEffects.ticks(seconds));
            CTDMobEffects.give(enemy, CTDMobEffects.WEIGHED_DOWN, 1, CTDMobEffects.ticks(seconds));
            ((ServerLevel) enemy.level()).sendParticles(particle, enemy.getX(), enemy.getY(0.5),
                    enemy.getZ(), 12, enemy.getBbWidth() / 2, enemy.getBbHeight() / 4, enemy.getBbWidth() / 2, 0.05);
        }
        return held;
    }
}
