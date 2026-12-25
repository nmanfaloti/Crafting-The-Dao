package net.ctd.ctdmod.combat.boon;

import net.ctd.ctdmod.combat.CombatInput;
import net.ctd.ctdmod.combat.CombatSync;
import net.ctd.ctdmod.combat.Fighter;
import net.minecraft.world.entity.player.Player;

/** Nothing moves them, and each blow they take is kept in their fists. When it ends, or as soon as they ask, one palm gives them all back. */
public final class Mountain extends Boon {
    public static final String KEY = "mountain";
    /** Ticks a creature gathers its palm for, to be seen. */
    private static final int ANNOUNCED = 10;
    /** Ticks it may wait for a movement under way before it is lost. */
    private static final int WAITS = 60;

    private final MountainProfile profile;
    private int blows;
    private boolean given;
    private int waited;

    Mountain(MountainProfile profile) {
        super(KEY, profile.ticks());
        this.profile = profile;
    }

    @Override
    public int charge() {
        return blows;
    }

    @Override
    public void struck(Fighter fighter) {
        if (left() > 0) {
            blows = Math.min(profile.most(), blows + 1);
            CombatSync.boon(fighter, this);
        }
    }

    @Override
    public float suffers() {
        return profile.suffers();
    }

    @Override
    public boolean stands() {
        return true;
    }

    /** The key that made them a mountain lets the mountain fall. */
    @Override
    public boolean takes(Fighter fighter, CombatInput input) {
        if (input != CombatInput.SECRET || left() <= 0) {
            return false;
        }
        cut(fighter);
        return true;
    }

    @Override
    protected void tick(Fighter fighter) {
        if (left() <= 0 && !given && (fighter.action() == null || fighter.action().yields(CombatInput.SECRET))) {
            given = true;
            fighter.beginTechnique(profile.finale().times(1 + profile.gives() * blows), fighter.body() instanceof Player ? 0 : ANNOUNCED);
        } else if (left() <= 0) {
            waited++;
        }
    }

    @Override
    public boolean isOver() {
        return super.isOver() && (given || waited > WAITS);
    }
}
