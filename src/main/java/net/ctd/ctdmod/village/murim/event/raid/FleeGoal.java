package net.ctd.ctdmod.village.murim.event.raid;

import java.util.EnumSet;

import net.ctd.ctdmod.combat.foe.WanderingCultivator;
import net.ctd.ctdmod.data.CTDAttachments;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.phys.Vec3;

/** It is over: they run away, whoever strikes them. */
final class FleeGoal extends Goal {
    private static final double SPEED = 1.15;
    private static final int LOOKS = 10;
    private static final int FAR = 24;
    private static final int HIGH = 8;

    private final WanderingCultivator one;

    FleeGoal(WanderingCultivator one) {
        this.one = one;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        return Raids.of(one).filter(Raid::isOver).isPresent();
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        one.setTarget(null);
        if (one.tickCount % LOOKS == 0 && one.getNavigation().isDone()) {
            Raids.village((ServerLevel) one.level(), one.getData(CTDAttachments.RAIDER)).flatMap(village -> village.bounds()).ifPresent(box -> {
                BlockPos middle = box.getCenter();
                Vec3 away = DefaultRandomPos.getPosAway(one, FAR, HIGH, middle.getBottomCenter().with(net.minecraft.core.Direction.Axis.Y, one.getY()));
                if (away != null) {
                    one.getNavigation().moveTo(away.x, away.y, away.z, SPEED);
                }
            });
        }
    }
}
