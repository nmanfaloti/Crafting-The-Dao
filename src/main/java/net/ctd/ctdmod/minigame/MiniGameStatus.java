package net.ctd.ctdmod.minigame;

/** What a {@link MiniGame} reports after each tick. */
public enum MiniGameStatus {
    /** Still being played. */
    RUNNING,
    /** The player reached the end of the game; the host reads the result from the game. */
    COMPLETED,
    /** The game ended badly by its own rules (e.g. the cauldron exploded). */
    FAILED
}
