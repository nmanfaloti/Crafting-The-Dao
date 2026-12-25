package net.ctd.ctdmod.combat;

/** What a weapon shows before a blow. */
public enum Signal {
    NONE,
    /** A usual blow: it can be guarded or deflected. */
    PLAIN,
    /** To deflect: guarding it costs more, and deflecting it is worth more. */
    RED,
    /** Neither guard nor deflection: it has to be dodged. */
    GOLD
}
