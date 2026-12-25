package net.ctd.ctdmod.combat.action;

import net.ctd.ctdmod.combat.CombatCue;
import net.ctd.ctdmod.combat.Fighter;
import net.ctd.ctdmod.combat.Posture;
import net.ctd.ctdmod.combat.style.ExecutionProfile;

/** Broken, and executed: nobody else can do it at the same time. The player learns it from the server. */
public final class ExecutedAction extends BrokenAction {
    private final ExecutionProfile profile;

    public ExecutedAction(ExecutionProfile profile) {
        super(profile.length());
        this.profile = profile;
    }

    @Override
    public void begin(Fighter fighter) {
        fighter.posture().set(Posture.MAX);
        fighter.show(CombatCue.once(fighter.style(), profile.victim()), true);
    }

    @Override
    public float pace() {
        return 0;
    }
}
