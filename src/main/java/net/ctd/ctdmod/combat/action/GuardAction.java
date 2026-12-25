package net.ctd.ctdmod.combat.action;

import net.ctd.ctdmod.combat.CombatCue;
import net.ctd.ctdmod.combat.CombatInput;
import net.ctd.ctdmod.combat.Fighter;
import net.ctd.ctdmod.combat.Signal;

/** The weapon before the body, as long as the button is held; a quick press still guards for as long as it deflects. */
public final class GuardAction extends CombatAction {
    private static final float PACE = 0.45f;
    private static final int SHORTEST = 6;
    private static final int DEFLECTIONS = 2;

    private int deflected;

    @Override
    public void begin(Fighter fighter) {
        fighter.show(CombatCue.stay(fighter.style(), CombatCue.GUARD), false);
    }

    /** Shows how a blow was received. The player learns it from the server. */
    public void receive(Fighter fighter, boolean deflects) {
        String movement = deflects ? "deflect_" + (1 + deflected++ % DEFLECTIONS) : "guard_hit";
        fighter.show(new CombatCue(fighter.style(), movement, CombatCue.GUARD, false, Signal.NONE), true);
    }

    /** How many blows it has turned away. */
    public int deflected() {
        return deflected;
    }

    @Override
    public boolean isOver(Fighter fighter) {
        return !fighter.holdsGuard() && age >= SHORTEST;
    }

    @Override
    public boolean yields(CombatInput wanted) {
        return true;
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
