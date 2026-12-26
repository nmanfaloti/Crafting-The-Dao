package net.ctd.ctdmod.combat.action;

import java.util.Set;

import net.ctd.ctdmod.combat.Blows;
import net.ctd.ctdmod.combat.CombatCue;
import net.ctd.ctdmod.combat.CombatInput;
import net.ctd.ctdmod.combat.Fighter;
import net.ctd.ctdmod.combat.Signal;
import net.ctd.ctdmod.combat.style.StrikeProfile;
import net.minecraft.world.entity.LivingEntity;

/** Turns to whoever has just struck and cuts them, and only them. Nothing touches who does it until it is done. */
public final class RiposteAction extends CombatAction {
    /** How near it brings the two, in blocks. */
    private static final float CLOSE = 2.2f;

    private final StrikeProfile profile;
    private final LivingEntity attacker;
    private final StrikeAction blow;

    public RiposteAction(StrikeProfile profile, LivingEntity attacker) {
        this.profile = profile;
        this.attacker = attacker;
        blow = StrikeAction.sudden(profile, Signal.GOLD).touching(Set.of(attacker));
    }

    public LivingEntity attacker() {
        return attacker;
    }

    @Override
    public void begin(Fighter fighter) {
        fighter.show(new CombatCue(fighter.style(), profile.movement(), CombatCue.STANCE, false, Signal.NONE), false);
    }

    @Override
    public void tick(Fighter fighter) {
        super.tick(fighter);
        if (age <= profile.to() && attacker.isAlive()) {
            fighter.face(attacker, CLOSE);
        }
        if (fighter.body().level().isClientSide) {
            return;
        }
        if (age == profile.from() && fighter.body().distanceTo(attacker) <= profile.reach()) {
            Blows.cut(fighter, blow, attacker);
        }
        profile.release(fighter, blow, age);
    }

    @Override
    public boolean isUntouched() {
        return age <= profile.to();
    }

    @Override
    public boolean isOver(Fighter fighter) {
        return age >= profile.length();
    }

    @Override
    public boolean yields(CombatInput wanted) {
        return age >= profile.next();
    }

    @Override
    public float pace() {
        return 0;
    }
}
