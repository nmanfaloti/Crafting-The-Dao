package net.ctd.ctdmod.client.skill.art;

import net.ctd.ctdmod.client.forge.weapon.LightBrush.Light;

/** How an art looks: it draws what the score tells. One for each name that the data may give. */
public interface ArtPainter {
    /** @param time ticks since the art left */
    void paint(ArtScene scene, ArtLight light, float time);

    /** Each tick: sounds, and what flies by itself. */
    default void tick(ArtScene scene, int time) {
    }

    /** Someone has just broken a part of it. */
    default void lost(ArtScene scene, int part) {
    }

    /** How much it darkens the sky, 0 to 1. */
    default float gloom(ArtScene scene, float time) {
        return 0;
    }

    /** What flies from it by itself: see {@link Petals}. */
    default Light motes() {
        return Light.SHARD;
    }

    /** Ticks it is still seen once the score is over. */
    default int stays() {
        return 12;
    }
}
