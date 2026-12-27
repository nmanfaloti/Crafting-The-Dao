package net.ctd.ctdmod.combat.boon;

/** They are nowhere for a moment: what made them vanish brings them back. */
public final class Vanished extends Boon {
    public static final String KEY = "vanished";

    public Vanished(int ticks) {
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
