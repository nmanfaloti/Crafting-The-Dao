package net.ctd.ctdmod.combat.boon;

/** They go too fast to be seen or struck: an art takes them from a place to another. See {@link Vanished} for those who leave petals behind. */
public final class Rushing extends Boon {
    public static final String KEY = "rushing";

    public Rushing(int ticks) {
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
