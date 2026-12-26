package net.ctd.ctdmod.skill;

import net.ctd.ctdmod.combat.CombatInput;
import net.ctd.ctdmod.combat.Fighter;
import net.ctd.ctdmod.combat.action.CombatAction;

/** What someone who holds a weapon does while they cast a skill: nothing else. The {@link SkillCaster} counts the time and shows the gesture. */
final class SkillAction extends CombatAction {
    private final SkillCaster caster;

    SkillAction(SkillCaster caster) {
        this.caster = caster;
    }

    @Override
    public void begin(Fighter fighter) {
        // the gesture is the same without a weapon: the caster begins it
    }

    @Override
    public boolean isOver(Fighter fighter) {
        return !caster.isCasting();
    }

    @Override
    public boolean yields(CombatInput wanted) {
        return false;
    }

    /** As usual: the {@link SkillCaster} slows those who have no weapon too. */
    @Override
    public float pace() {
        return 1;
    }
}
