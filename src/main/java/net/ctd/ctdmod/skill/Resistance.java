package net.ctd.ctdmod.skill;

import net.ctd.ctdmod.formation.Cooldowns;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

/**
 * What protects a player from skills that hold or move them again and again: after one, they resist all of them for a while. It never
 * holds back who casts, nor protects a creature.
 */
public final class Resistance {
    private static final String NAME = "skill_hold";

    private Resistance() {
    }

    public static boolean resists(LivingEntity target) {
        return target instanceof Player && Cooldowns.isRunning(target, NAME);
    }

    /**
     * Tells whether a skill can hold or move someone now. They then resist the next ones.
     *
     * @param held  ticks this one lasts
     * @param after ticks they resist once it is over
     */
    public static boolean overcome(LivingEntity target, int held, int after) {
        return !(target instanceof Player) || Cooldowns.start(target, NAME, held + after);
    }
}
