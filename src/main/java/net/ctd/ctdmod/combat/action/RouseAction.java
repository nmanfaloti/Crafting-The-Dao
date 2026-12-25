package net.ctd.ctdmod.combat.action;

import net.ctd.ctdmod.combat.Blows;
import net.ctd.ctdmod.combat.CombatCue;
import net.ctd.ctdmod.combat.CombatInput;
import net.ctd.ctdmod.combat.Fighter;

/** Stops in the middle of the fight, sends away whoever is near, and lights their weapon. Nothing touches them meanwhile. */
public final class RouseAction extends CombatAction {
    private static final int LENGTH = 30;
    /** When their hand has gone all along the weapon. */
    private static final int LIGHTS = 14;
    private static final double AROUND = 4;
    private static final double SPEED = 0.9;

    private final Runnable light;

    public RouseAction(Runnable light) {
        this.light = light;
    }

    @Override
    public void begin(Fighter fighter) {
        fighter.show(CombatCue.once(fighter.style(), "rouse"), false);
        Blows.repel(fighter, AROUND, SPEED);
    }

    @Override
    public void tick(Fighter fighter) {
        super.tick(fighter);
        if (age == LIGHTS) {
            light.run();
        }
    }

    @Override
    public boolean isOver(Fighter fighter) {
        return age >= LENGTH;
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
    public boolean remembers(CombatInput wanted, boolean server) {
        return false;
    }

    @Override
    public float pace() {
        return 0;
    }
}
