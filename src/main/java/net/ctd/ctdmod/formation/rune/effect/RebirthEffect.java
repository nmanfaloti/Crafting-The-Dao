package net.ctd.ctdmod.formation.rune.effect;

import net.ctd.ctdmod.formation.ActiveFormation;
import net.minecraft.world.entity.LivingEntity;

/** A rune effect that adds something when the formation saves a player, or their pet. */
public interface RebirthEffect extends RuneEffect {
    /**
     * Called once someone is saved, while the formation still runs.
     *
     * @param power strength of the rune, with the {@link net.ctd.ctdmod.formation.MentalLink}
     */
    void onRebirth(ActiveFormation formation, LivingEntity saved, float power);
}
