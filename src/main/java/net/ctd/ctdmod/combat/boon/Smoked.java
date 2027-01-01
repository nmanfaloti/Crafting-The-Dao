package net.ctd.ctdmod.combat.boon;

/** They are in their own smoke: nothing touches them until it lifts. */
public final class Smoked extends Boon {
    public static final String KEY = "smoked";

    Smoked(int ticks) {
        super(KEY, ticks);
    }

    @Override
    public boolean isAway() {
        return left() > 0;
    }

    @Override
    public boolean stands() {
        return left() > 0;
    }
}
