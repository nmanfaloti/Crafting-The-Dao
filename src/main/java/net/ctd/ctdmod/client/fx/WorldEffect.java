package net.ctd.ctdmod.client.fx;

import net.minecraft.world.phys.Vec3;

/** An effect somewhere in the world, run by {@link WorldEffects} until it says it is over. */
public interface WorldEffect {
    /** Advances by one tick: moves things, plays sounds. */
    void tick();

    boolean isOver();

    /** Draws it, in the world. */
    void render(FxBrush brush, float partialTick);

    Vec3 center();

    /** Farther than this from its centre, it is neither felt nor seen. */
    double reach();

    /** How much it shakes the view of who stands at its centre, 0 to 1. Fades with the distance. */
    default float shake(float partialTick) {
        return 0;
    }

    /** White light over the whole screen at its centre, 0 to 1. Fades with the distance. */
    default float flash(float partialTick) {
        return 0;
    }

    /** How much it darkens the horizon at its centre, 0 to 1. Fades with the distance. */
    default float gloom(float partialTick) {
        return 0;
    }
}
