package net.ctd.ctdmod.combat;

/** What a player asks for. The client and the server give them the same way to a {@link Fighter}. */
public enum CombatInput {
    STRIKE,
    /** The button is held: the blow becomes a heavy one, until {@link #RELEASE}. */
    HEAVY,
    RELEASE,
    GUARD,
    UNGUARD,
    DODGE_FRONT,
    DODGE_BACK,
    DODGE_LEFT,
    DODGE_RIGHT,
    /** The power of the weapon. */
    ART,
    /** The technique of the style they fight in. */
    TECHNIQUE,
    /** Its second one, the button held. */
    SECRET,
    /** After someone they threw in the air. */
    CHASE,
    /** Their flame on their weapon. */
    TEMPER,
    /** The button of the techniques comes up: what was gathered goes. */
    LOOSE
}
