package net.ctd.ctdmod.combat.action;

import net.ctd.ctdmod.combat.CombatCue;
import net.ctd.ctdmod.combat.CombatInput;
import net.ctd.ctdmod.combat.Fighter;

/** Thrown in the air: nothing to do but fall. */
public final class TossedAction extends CombatAction {
    /** Ticks before the ground counts, and after which they are free wherever they are. */
    private static final int LEAVES = 4;
    private static final int LONGEST = 80;

    @Override
    public void begin(Fighter fighter) {
        fighter.show(CombatCue.stay(fighter.style(), "tossed"), true);
    }

    @Override
    public void tick(Fighter fighter) {
        super.tick(fighter);
        // the blow hurts, not the ground
        fighter.body().resetFallDistance();
    }

    @Override
    public boolean isOver(Fighter fighter) {
        return age >= LONGEST || age > LEAVES && fighter.body().onGround();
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
        return 0;
    }

    @Override
    public boolean staysPosed() {
        return true;
    }
}
