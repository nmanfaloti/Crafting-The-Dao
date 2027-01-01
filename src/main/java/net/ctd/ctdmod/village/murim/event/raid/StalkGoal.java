package net.ctd.ctdmod.village.murim.event.raid;

import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import org.jetbrains.annotations.Nullable;

import net.ctd.ctdmod.combat.foe.WanderingCultivator;
import net.ctd.ctdmod.data.CTDAttachments;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;

/** They go to whom they came for, when nothing is left to take. */
final class StalkGoal extends Goal {
    private final WanderingCultivator one;
    private final March march;
    /** Those they could not come to: they try again once nobody else is left. */
    private final Set<UUID> hopeless = new HashSet<>();
    @Nullable
    private LivingEntity prey;

    StalkGoal(WanderingCultivator one) {
        this.one = one;
        march = new March(one);
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        if (one.getTarget() != null) {
            return false;
        }
        List<LivingEntity> all = HuntGoal.prey(one);
        prey = all.stream().filter(other -> !hopeless.contains(other.getUUID())).findFirst().orElse(null);
        if (prey == null) {
            hopeless.clear();
        }
        return prey != null;
    }

    @Override
    public boolean canContinueToUse() {
        return prey != null && prey.isAlive() && one.getTarget() == null && Raids.of(one).filter(raid -> !raid.isOver()).isPresent();
    }

    @Override
    public void tick() {
        // whether it goes on is only asked every other tick
        if (prey != null && Raids.village((ServerLevel) one.level(), one.getData(CTDAttachments.RAIDER)).filter(village -> march.go(village, prey.blockPosition())).isEmpty()) {
            hopeless.add(prey.getUUID());
            prey = null;
        }
    }

    @Override
    public void stop() {
        prey = null;
        one.getNavigation().stop();
    }
}
