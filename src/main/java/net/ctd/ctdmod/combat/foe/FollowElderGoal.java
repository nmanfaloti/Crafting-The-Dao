package net.ctd.ctdmod.combat.foe;

import java.util.EnumSet;

import org.jetbrains.annotations.Nullable;

import net.minecraft.world.entity.ai.goal.Goal;

/** A disciple stays near the one they walk with. */
final class FollowElderGoal extends Goal {
    /** They set off when farther than {@code FAR}, and stop when nearer than {@code NEAR}, in blocks. */
    private static final double FAR = 6;
    private static final double NEAR = 3;
    private static final int PATH = 10;

    private final WanderingCultivator disciple;
    private final double speed;
    @Nullable
    private WanderingCultivator elder;

    FollowElderGoal(WanderingCultivator disciple, double speed) {
        this.disciple = disciple;
        this.speed = speed;
        setFlags(EnumSet.of(Flag.MOVE));
    }

    @Override
    public boolean canUse() {
        elder = disciple.getTarget() == null ? disciple.elder() : null;
        return elder != null && disciple.distanceTo(elder) > FAR;
    }

    @Override
    public boolean canContinueToUse() {
        return disciple.getTarget() == null && elder != null && elder.isAlive() && disciple.distanceTo(elder) > NEAR;
    }

    @Override
    public void tick() {
        if (disciple.tickCount % PATH < 2) {
            disciple.getNavigation().moveTo(elder, speed);
        }
    }

    @Override
    public void stop() {
        disciple.getNavigation().stop();
    }
}
