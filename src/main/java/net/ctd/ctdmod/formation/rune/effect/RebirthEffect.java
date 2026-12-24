package net.ctd.ctdmod.formation.rune.effect;

import net.ctd.ctdmod.formation.ActiveFormation;
import net.minecraft.server.level.ServerPlayer;

/** A rune effect that adds something when the formation saves a player. */
public interface RebirthEffect extends RuneEffect {
    /**
     * Called once the player is saved, while the formation still runs.
     *
     * @param power strength of the rune, with the {@link net.ctd.ctdmod.formation.MentalLink}
     */
    void onRebirth(ActiveFormation formation, ServerPlayer player, float power);
}
