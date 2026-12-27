package net.ctd.ctdmod.combat.action;

import net.ctd.ctdmod.combat.CombatInput;
import net.ctd.ctdmod.combat.Fighter;
import net.ctd.ctdmod.combat.Reappear;
import net.ctd.ctdmod.combat.boon.Vanished;
import net.ctd.ctdmod.combat.CombatCue;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** They are gone, and there again beside someone an instant after. The blow that follows is another action: there is time to turn round. */
public final class VanishAction extends CombatAction {
    private static final int TICKS = 9;
    /** How far from them they come out, in blocks. */
    private static final double BESIDE = 2.2;

    private final LivingEntity target;
    private final boolean behind;

    /** @param behind rather than before their eyes */
    public VanishAction(LivingEntity target, boolean behind) {
        this.target = target;
        this.behind = behind;
    }

    @Override
    public void begin(Fighter fighter) {
        fighter.show(CombatCue.rest(fighter.style()), false);
        fighter.grant(new Vanished(TICKS));
    }

    @Override
    public void tick(Fighter fighter) {
        super.tick(fighter);
        if (age == TICKS && target.isAlive() && target.level() == fighter.body().level()) {
            Vec3 way = Vec3.directionFromRotation(0, target.getYRot()).scale(behind ? -BESIDE : BESIDE);
            Reappear.near(fighter.body(), target.position().add(way), target.position(), way.reverse());
        }
    }

    @Override
    public boolean isOver(Fighter fighter) {
        return age > TICKS;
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
    public float pace() {
        return 0;
    }
}
