package net.ctd.ctdmod.combat;

/** What someone has earned for an instant, by reading their opponent well. */
public enum Opening {
    /** They turned a blow away: the next click is the counter of their style. */
    COUNTER(14),
    /** They dodged at the last moment: their next blow weighs more. */
    FLOW(40),
    /** They threw someone in the air: they may go after them. */
    CHASE(16);

    final int ticks;

    Opening(int ticks) {
        this.ticks = ticks;
    }
}
