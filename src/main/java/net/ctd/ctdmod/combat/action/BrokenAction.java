package net.ctd.ctdmod.combat.action;

import net.ctd.ctdmod.combat.CombatCue;
import net.ctd.ctdmod.combat.CombatInput;
import net.ctd.ctdmod.combat.Fighter;

/** No posture left: open to anything, until it comes back whole. */
public class BrokenAction extends CombatAction {
    private static final float PACE = 0.15f;

    private int length;

    public BrokenAction(int length) {
        this.length = length;
    }

    public int left() {
        return Math.max(1, length - age);
    }

    /** Stays so for this many more ticks, and no less than it already had to. */
    public final void last(int ticks) {
        length = Math.max(length, age + ticks);
    }

    @Override
    public void begin(Fighter fighter) {
        fighter.show(CombatCue.stay(fighter.style(), CombatCue.BROKEN), false);
    }

    @Override
    public boolean isOver(Fighter fighter) {
        return age >= length;
    }

    @Override
    public boolean yields(CombatInput wanted) {
        return false;
    }

    @Override
    public boolean remembers(CombatInput wanted, boolean server) {
        return false;
    }

    @Override
    public float pace() {
        return PACE;
    }

    @Override
    public boolean staysPosed() {
        return true;
    }
}
