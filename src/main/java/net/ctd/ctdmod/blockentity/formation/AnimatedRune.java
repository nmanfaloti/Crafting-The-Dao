package net.ctd.ctdmod.blockentity.formation;

/** Block entity of a rune, animated on the client. */
public interface AnimatedRune {
    /** Block event telling the clients that the rune was just drawn. */
    int EVENT_DRAWN = 1;

    RuneAnimation animation();

    void clientTick();
}
