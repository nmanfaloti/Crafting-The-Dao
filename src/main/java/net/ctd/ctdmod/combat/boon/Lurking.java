package net.ctd.ctdmod.combat.boon;

import net.ctd.ctdmod.combat.Fighter;

/** They are somewhere around, and nobody sees where: what hid them brings them back. */
public final class Lurking extends Boon {
    public static final String KEY = "lurking";

    public Lurking(int ticks) {
        super(KEY, ticks);
    }

    /** Before its time. */
    public void leave(Fighter fighter) {
        cut(fighter);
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
