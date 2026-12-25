package net.ctd.ctdmod.combat.action;

import net.ctd.ctdmod.combat.Blows;
import net.ctd.ctdmod.combat.CombatCue;
import net.ctd.ctdmod.combat.CombatInput;
import net.ctd.ctdmod.combat.Fighter;
import net.ctd.ctdmod.combat.style.ExecutionProfile;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

/** Ends someone who is broken. Nothing touches who does it. */
public final class ExecutionAction extends CombatAction {
    /** Ticks before its end from which what comes next is remembered. */
    private static final int LISTENS = 6;

    private final ExecutionProfile profile;
    private final LivingEntity victim;

    public ExecutionAction(ExecutionProfile profile, LivingEntity victim) {
        this.profile = profile;
        this.victim = victim;
    }

    public LivingEntity victim() {
        return victim;
    }

    /** How many blows of the weapon it is worth. */
    public float damage() {
        return profile.damage();
    }

    @Override
    public void begin(Fighter fighter) {
        fighter.show(CombatCue.once(fighter.style(), profile.movement()), false);
        if (!victim.level().isClientSide) {
            Fighter.of(victim).begin(new ExecutedAction(profile));
        }
    }

    @Override
    public void tick(Fighter fighter) {
        super.tick(fighter);
        if (age <= profile.strike()) {
            fighter.face(victim, profile.distance());
            if (!(victim instanceof Player)) {
                Fighter.of(victim).face(fighter.body(), victim.distanceTo(fighter.body()));
            }
        }
        if (age == profile.strike() && !victim.level().isClientSide) {
            Blows.execute(fighter, victim, profile);
        }
    }

    @Override
    public boolean isOver(Fighter fighter) {
        return age >= profile.length();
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
        return age >= profile.length() - LISTENS;
    }

    @Override
    public float pace() {
        return 0;
    }
}
