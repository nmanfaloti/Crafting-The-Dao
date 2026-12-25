package net.ctd.ctdmod.combat;

/** What a foe announces before a blow. */
public enum Signal {
    NONE,
    /** To deflect: guarding it costs more, and deflecting it is worth more. */
    RED,
    /** Neither guard nor deflection: it has to be dodged. */
    GOLD
}
