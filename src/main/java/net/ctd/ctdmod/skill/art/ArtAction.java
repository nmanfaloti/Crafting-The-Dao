package net.ctd.ctdmod.skill.art;

import net.ctd.ctdmod.combat.CombatCue;
import net.ctd.ctdmod.combat.CombatInput;
import net.ctd.ctdmod.combat.Fighter;
import net.ctd.ctdmod.combat.Signal;
import net.ctd.ctdmod.combat.action.CombatAction;
import net.ctd.ctdmod.skill.SkillGesture;

/** Someone who is not a player casts an art of Qi: the same gesture, that is lost if they are broken before it strikes. On the server only. */
public final class ArtAction extends CombatAction {
    /** Ticks before it leaves from which its author does not turn any more: it can be seen where it will go. */
    private static final int COMMITS = 3;
    /** Of the art, as if by someone who has just learned it. */
    private static final int RANK = 1;

    private final SkillGesture gesture;
    private final QiArt art;

    public ArtAction(SkillGesture gesture, QiArt art) {
        this.gesture = gesture;
        this.art = art;
    }

    public boolean isCommitted() {
        return age >= gesture.strike() - COMMITS;
    }

    @Override
    public void begin(Fighter fighter) {
        fighter.show(new CombatCue(SkillGesture.STYLE, gesture.movement(), CombatCue.STANCE, false, Signal.NONE), false);
        art.gather(fighter.body(), gesture);
    }

    @Override
    public void tick(Fighter fighter) {
        super.tick(fighter);
        if (age == gesture.strike()) {
            art.unleash(fighter.body(), RANK, () -> { });
        }
        gesture.goesOn(fighter, age);
    }

    @Override
    public boolean isOver(Fighter fighter) {
        return age >= gesture.length();
    }

    @Override
    public boolean yields(CombatInput wanted) {
        return false;
    }

    @Override
    public float pace() {
        return gesture.pace();
    }

    /** They go back to their weapon. */
    @Override
    public boolean staysPosed() {
        return true;
    }
}
