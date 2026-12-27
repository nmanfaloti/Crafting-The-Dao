package net.ctd.ctdmod.combat.action;

import net.ctd.ctdmod.combat.CombatInput;
import net.ctd.ctdmod.combat.Fighter;
import net.ctd.ctdmod.combat.CombatCue;

/** They stand in the air and do nothing but what they are told to, until they are told to stop. */
public final class HoverAction extends CombatAction {
    private boolean over;

    /** Makes a movement of their style: that only shows, the blow is another. */
    public void swing(Fighter fighter, String movement) {
        fighter.show(CombatCue.once(fighter.style(), movement), false);
    }

    public void stop() {
        over = true;
    }

    @Override
    public void begin(Fighter fighter) {
        fighter.show(CombatCue.rest(fighter.style()), false);
    }

    @Override
    public boolean isOver(Fighter fighter) {
        return over;
    }

    @Override
    public boolean isUntouched() {
        return true;
    }

    @Override
    public boolean yields(CombatInput wanted) {
        return false;
    }

    @Override
    public float pace() {
        return 0;
    }

    @Override
    public boolean staysPosed() {
        return true;
    }
}
