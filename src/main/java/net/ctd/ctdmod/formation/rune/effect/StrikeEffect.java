package net.ctd.ctdmod.formation.rune.effect;

import net.ctd.ctdmod.formation.ActiveFormation;
import net.minecraft.world.entity.LivingEntity;

/** A rune effect that adds something to each hit of the formation. */
public interface StrikeEffect extends RuneEffect {
    /**
     * Called when an enemy was hurt, and maybe killed.
     *
     * @param dealt health it lost
     * @param power strength of the rune, with the {@link net.ctd.ctdmod.formation.MentalLink}
     */
    void onStrike(ActiveFormation formation, LivingEntity target, float dealt, float power);
}
