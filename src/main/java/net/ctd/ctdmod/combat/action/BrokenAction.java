package net.ctd.ctdmod.combat.action;

import net.ctd.ctdmod.combat.CombatCue;
import net.ctd.ctdmod.combat.CombatInput;
import net.ctd.ctdmod.combat.Fighter;

/** No posture left: open to anything, until it comes back whole. */
public final class BrokenAction extends CombatAction {
    private static final float PACE = 0.15f;

    private final int length;

    public BrokenAction(int length) {
        this.length = length;
    }

    public int left() {
        return Math.max(1, length - age);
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
