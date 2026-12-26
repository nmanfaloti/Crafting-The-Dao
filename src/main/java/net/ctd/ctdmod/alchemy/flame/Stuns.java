package net.ctd.ctdmod.alchemy.flame;

import net.minecraft.world.entity.LivingEntity;

/** Lets what is not a flame stun as they do, by the same rules. */
public final class Stuns {
    private Stuns() {
    }

    /** Stuns the target for a moment, unless it has just been. */
    public static void stun(LivingEntity target, int ticks) {
        Grip.stun(target, ticks);
    }
}
