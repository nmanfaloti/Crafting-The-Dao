package net.ctd.ctdmod.combat.action;

import net.ctd.ctdmod.combat.CombatCue;
import net.ctd.ctdmod.combat.CombatInput;
import net.ctd.ctdmod.combat.Fighter;
import net.minecraft.world.entity.player.Player;

/** Thrown in the air: nothing to do but fall. */
public final class TossedAction extends CombatAction {
    /** Ticks before the ground counts, and after which they are free wherever they are. */
    private static final int LEAVES = 4;
    private static final int LONGEST = 80;
    /** The same for a player: a moment only. */
    private static final int LONGEST_PLAYER = 30;

    @Override
    public void begin(Fighter fighter) {
        fighter.show(CombatCue.stay(fighter.style(), "tossed"), !(fighter.body() instanceof Player));
    }

    @Override
    public void tick(Fighter fighter) {
        super.tick(fighter);
        // the blow hurts, not the ground
        fighter.body().resetFallDistance();
    }

    @Override
    public boolean isOver(Fighter fighter) {
        return age >= (fighter.body() instanceof Player ? LONGEST_PLAYER : LONGEST) || age > LEAVES && fighter.body().onGround();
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
