package net.ctd.ctdmod.combat.foe;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;

/** Fights whoever struck them, with those who walk with them, until the other is gone: out of reach, or out of sight for as long as the game remembers, 15 s. */
final class StrikeBackGoal extends HurtByTargetGoal {
    /** Farther than this, in blocks, they let them go. */
    static final double CHASES = 32;

    private final WanderingCultivator one;

    StrikeBackGoal(WanderingCultivator one) {
        super(one);
        this.one = one;
        setAlertOthers();
    }

    @Override
    protected double getFollowDistance() {
        return CHASES;
    }

    @Override
    protected void alertOthers() {
        LivingEntity foe = one.getLastHurtByMob();
        one.level().getEntitiesOfClass(WanderingCultivator.class, one.getBoundingBox().inflate(CHASES), other -> other.walksWith(one) && other.getTarget() == null)
                // as if they had been struck themselves: they give up by the same rules
                .forEach(other -> other.setLastHurtByMob(foe));
    }
}
