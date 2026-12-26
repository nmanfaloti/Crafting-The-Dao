package net.ctd.ctdmod.combat.action;

import net.ctd.ctdmod.combat.CombatCue;
import net.ctd.ctdmod.combat.CombatInput;
import net.ctd.ctdmod.combat.CombatSync;
import net.ctd.ctdmod.combat.Fighter;
import net.ctd.ctdmod.combat.Incoming;
import net.ctd.ctdmod.combat.Signal;
import net.ctd.ctdmod.combat.style.StillnessProfile;
import net.ctd.ctdmod.combat.style.TechniqueProfile;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;

/** Waits without a move for someone to strike: the first one near enough is stopped and cut. Nobody comes: it was for nothing. */
public final class StillnessAction extends CombatAction {
    private final TechniqueProfile profile;
    private final StillnessProfile stillness;

    public StillnessAction(TechniqueProfile profile, StillnessProfile stillness) {
        this.profile = profile;
        this.stillness = stillness;
    }

    public StillnessProfile stillness() {
        return stillness;
    }

    /** Before and after, anything may touch them. */
    public boolean isWaiting() {
        return age >= profile.blow().from() && age <= profile.blow().to();
    }

    @Override
    public void begin(Fighter fighter) {
        fighter.show(new CombatCue(fighter.style(), profile.blow().movement(), CombatCue.STANCE, false, Signal.NONE), false);
    }

    /** All that a weapon stops, even what a guard would not; but not the ground that breaks under them. */
    @Override
    public boolean answers(Fighter fighter, Incoming blow) {
        Fighter striker = Fighter.of(blow.attacker());
        if (!isWaiting() || !blow.stoppable() || striker != null && striker.landing() != null && striker.landing().isTremor()) {
            return false;
        }
        LivingEntity body = fighter.body();
        LivingEntity attacker = blow.attacker();
        if (attacker != null && attacker != body && attacker.isAlive() && body.distanceTo(attacker) <= stillness.reach()) {
            fighter.begin(new RiposteAction(stillness.riposte(), attacker));
            CombatSync.riposte(fighter, attacker);
        } else {
            ((ServerLevel) body.level()).playSound(null, body.blockPosition(), SoundEvents.TRIDENT_HIT, body.getSoundSource(), 0.7f, 1.7f);
        }
        return true;
    }

    @Override
    public boolean isOver(Fighter fighter) {
        return age >= profile.blow().length();
    }

    @Override
    public boolean yields(CombatInput wanted) {
        return age >= profile.blow().next();
    }

    @Override
    public boolean remembers(CombatInput wanted, boolean server) {
        return age > profile.blow().to();
    }

    @Override
    public float pace() {
        return 0;
    }
}
