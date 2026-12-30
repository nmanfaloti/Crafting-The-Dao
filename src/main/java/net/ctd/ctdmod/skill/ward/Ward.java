package net.ctd.ctdmod.skill.ward;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;

/** What a skill changes, for a time, in the blows its caster receives. See {@link Wards}. */
public interface Ward {
    /** Whether a blow touches nothing at all. Asked before the fight judges it. */
    default boolean avoids(ServerPlayer body, DamageSource source) {
        return false;
    }

    /**
     * What is left of a blow that went in, once the fight has judged it.
     *
     * @param counts whether it may hurt: the game spares whoever was just hurt
     */
    default float suffers(ServerPlayer body, DamageSource source, float amount, boolean counts) {
        return amount;
    }

    /** Share of the posture they still lose. */
    default float yields() {
        return 1;
    }

    /** Whether a hand that touches them leaves nothing in their body. */
    default boolean keepsOut() {
        return false;
    }
}
