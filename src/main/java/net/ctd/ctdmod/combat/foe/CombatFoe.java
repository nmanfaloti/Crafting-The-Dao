package net.ctd.ctdmod.combat.foe;

import net.ctd.ctdmod.combat.action.StrikeAction;
import net.minecraft.world.entity.LivingEntity;

/** A creature that fights by the rules of the players: it has a posture, announces its blows, and can be broken. */
public interface CombatFoe {
    /** Whether its weapon may touch this one. */
    boolean threatens(LivingEntity target);

    /** Its weapon touches someone. */
    void hit(LivingEntity target, StrikeAction blow);
}
