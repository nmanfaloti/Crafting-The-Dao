package net.ctd.ctdmod.formation.rune.effect;

import net.ctd.ctdmod.formation.ActiveFormation;
import net.minecraft.world.entity.LivingEntity;

/** A rune effect that acts on an enemy each time a labyrinth brings them back. */
public interface ReturnEffect extends RuneEffect {
    /** Called just after. */
    void onReturn(ActiveFormation formation, LivingEntity enemy, float strength);
}
