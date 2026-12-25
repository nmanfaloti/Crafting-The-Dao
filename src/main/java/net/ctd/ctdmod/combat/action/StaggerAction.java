package net.ctd.ctdmod.combat.action;

import net.ctd.ctdmod.combat.CombatCue;
import net.ctd.ctdmod.combat.CombatInput;
import net.ctd.ctdmod.combat.Fighter;

/** Cut short in what they were doing, for an instant. */
public final class StaggerAction extends CombatAction {
    private static final int LENGTH = 12;
    private static final String MOVEMENT = "guard_hit";

    @Override
    public void begin(Fighter fighter) {
        fighter.show(CombatCue.once(fighter.style(), MOVEMENT), true);
    }

    @Override
    public boolean isOver(Fighter fighter) {
        return age >= LENGTH;
    }

    @Override
    public boolean yields(CombatInput wanted) {
        return false;
    }

    @Override
    public float pace() {
        return 0;
    }
}
