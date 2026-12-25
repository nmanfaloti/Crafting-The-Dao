package net.ctd.ctdmod.combat.action;

import net.ctd.ctdmod.combat.CombatCue;
import net.ctd.ctdmod.combat.CombatInput;
import net.ctd.ctdmod.combat.Fighter;
import net.ctd.ctdmod.combat.Signal;
import net.ctd.ctdmod.combat.style.StrikeProfile;

/** Gathers a blow that will not fall. No signal goes with it: those never lie. */
public final class FeintAction extends CombatAction {
    /** Ticks it stays gathered before it is given up. */
    private static final int STAYS = 3;
    private static final float PACE = 0.5f;

    private final StrikeProfile blow;

    public FeintAction(StrikeProfile blow) {
        this.blow = blow;
    }

    @Override
    public void begin(Fighter fighter) {
        fighter.show(new CombatCue(fighter.style(), blow.movement(), CombatCue.STANCE, true, Signal.NONE), false);
    }

    @Override
    public boolean isOver(Fighter fighter) {
        return age >= blow.from() + STAYS;
    }

    @Override
    public boolean yields(CombatInput wanted) {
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
