package net.ctd.ctdmod.client.render.formation.fusion;

import net.ctd.ctdmod.formation.fusion.FusionPower;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Draws what a kind of power does in the world, from its start to its end. To add one: list it in
 * {@link FusionScenes}.
 */
interface FusionPainter<P extends FusionPower> {
    /** How long an act is drawn. */
    int ticks(P power, int act);

    /** Whether to start again what is not over only makes it last longer. */
    default boolean isRenewed() {
        return false;
    }

    /** How long it goes on once it was stopped, to fade away. */
    default int fadeTicks() {
        return 0;
    }

    /** The space an act takes at a place. */
    AABB bounds(P power, Vec3 place, FusionPair pair);

    /** @param canvas around the place of the act, with the time since its start */
    void draw(P power, SceneCanvas canvas);

    /** Colour of the seal now. */
    default int sealColor(P power, FusionPair pair, int usual) {
        return usual;
    }

    /**
     * Draws what is always there while both are merged.
     *
     * @param canvas around the seal, with the time since they merged
     * @param shown  from 0 to 1
     */
    default void drawSteady(P power, SceneCanvas canvas, float shown) {
    }
}
