package net.ctd.ctdmod.formation.rune.effect;

import net.ctd.ctdmod.formation.ActiveFormation;
import net.minecraft.server.level.ServerPlayer;

/** A rune effect of the monsters a player believes to see in a mist. */
public interface IllusionEffect extends RuneEffect {
    /** Called when the player destroys one of them. */
    default void onDestroyed(ActiveFormation formation, ServerPlayer victim, float strength) {
    }

    /** Called each time one of them attacks the player. */
    default void onAttack(ActiveFormation formation, ServerPlayer victim, float strength) {
    }
}
