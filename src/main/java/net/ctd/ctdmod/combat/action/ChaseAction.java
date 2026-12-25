package net.ctd.ctdmod.combat.action;

import net.ctd.ctdmod.combat.CombatCue;
import net.ctd.ctdmod.combat.CombatInput;
import net.ctd.ctdmod.combat.Fighter;

/** Leaps after someone who was thrown in the air. */
public final class ChaseAction extends CombatAction {
    private static final int LENGTH = 10;
    private static final int CUT = 4;

    @Override
    public void begin(Fighter fighter) {
        fighter.show(CombatCue.once(fighter.style(), "chase"), false);
        fighter.takeOff();
    }

    @Override
    public boolean isOver(Fighter fighter) {
        return age >= LENGTH;
    }

    @Override
    public boolean yields(CombatInput wanted) {
        return age >= CUT;
    }

    @Override
    public float pace() {
        return 1;
    }
}
