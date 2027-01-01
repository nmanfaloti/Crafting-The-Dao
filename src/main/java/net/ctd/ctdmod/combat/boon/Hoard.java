package net.ctd.ctdmod.combat.boon;

import net.ctd.ctdmod.combat.CombatSync;
import net.ctd.ctdmod.combat.Fighter;
import net.ctd.ctdmod.combat.Incoming;
import net.ctd.ctdmod.combat.Signal;

import java.util.function.IntConsumer;

/** They keep all the blows they are given, to do something with them at the end. */
public final class Hoard extends Boon {
    public static final String KEY = "hoard";

    private final int most;
    private final IntConsumer back;
    private int held;

    /** @param most blows they can hold @param back told how many they hold when it ends, if there is one */
    public Hoard(int ticks, int most, IntConsumer back) {
        super(KEY, ticks);
        this.most = most;
        this.back = back;
    }

    @Override
    public int charge() {
        return held;
    }

    /** A golden blow goes through it, as through any guard. */
    @Override
    public boolean absorbs(Incoming blow) {
        return left() > 0 && blow.signal() != Signal.GOLD;
    }

    @Override
    public void absorbed(Fighter fighter, Incoming blow) {
        held = Math.min(most, held + 1);
        CombatSync.boon(fighter, this);
    }

    @Override
    protected void ends(Fighter fighter) {
        if (held > 0 && !fighter.isBroken()) {
            back.accept(held);
        }
    }

    /** It does not come from their weapon: they may put it away. */
    @Override
    public boolean needsStyle() {
        return false;
    }

    @Override
    public boolean stands() {
        return left() > 0;
    }
}
