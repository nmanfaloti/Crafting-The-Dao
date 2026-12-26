package net.ctd.ctdmod.combat.action;

import net.ctd.ctdmod.combat.CombatInput;
import net.ctd.ctdmod.combat.Fighter;
import net.ctd.ctdmod.combat.Incoming;

/** What a fighter is doing. The same runs on the server, that decides, and for the player themself, who must not wait for it. */
public abstract class CombatAction {
    /** Ticks since it started. */
    protected int age;

    public final int age() {
        return age;
    }

    public abstract void begin(Fighter fighter);

    public void tick(Fighter fighter) {
        age++;
    }

    public abstract boolean isOver(Fighter fighter);

    /** What is asked may be a part of this, and not something to do after it. Tells whether it was. */
    public boolean takes(Fighter fighter, CombatInput input) {
        return false;
    }

    /** Whether something else may take its place now. */
    public abstract boolean yields(CombatInput wanted);

    /** Whether it is remembered, to come as soon as this yields. */
    public boolean remembers(CombatInput wanted, boolean server) {
        return true;
    }

    /** Whether no blow touches them now. */
    public boolean isUntouched() {
        return false;
    }

    /** Whether this stops a blow by itself, whatever the guard: it then does nothing. On the server only. */
    public boolean answers(Fighter fighter, Incoming blow) {
        return false;
    }

    /** How fast one walks meanwhile, 1 as usual. */
    public abstract float pace();

    /** Whether the body keeps a pose that nothing but a cue ends. */
    public boolean staysPosed() {
        return false;
    }
}
