package net.ctd.ctdmod.village.murim.event.raid;

import java.util.EnumSet;
import java.util.HashSet;
import java.util.Optional;
import java.util.Set;

import org.jetbrains.annotations.Nullable;

import net.ctd.ctdmod.combat.foe.WanderingCultivator;
import net.ctd.ctdmod.data.CTDAttachments;
import net.ctd.ctdmod.village.murim.folk.Village;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;

/** They go to what nobody has opened yet, and empty it, unless someone fights them. */
final class PlunderGoal extends Goal {
    /** From this near, in blocks. */
    private static final double REACH = 2.6;
    private static final int SWINGS = 10;
    /** No other of them goes to the same one for so long. */
    private static final int CLAIM = 1200;

    private final WanderingCultivator one;
    private final March march;
    private final Set<BlockPos> hopeless = new HashSet<>();
    @Nullable
    private RandomizableContainerBlockEntity chest;
    private int busy;
    private int takes;

    PlunderGoal(WanderingCultivator one) {
        this.one = one;
        march = new March(one);
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        if (one.getTarget() != null) {
            return false;
        }
        Optional<Raid> raid = Raids.of(one).filter(now -> !now.isOver());
        Optional<Village> village = village();
        if (raid.isEmpty() || village.isEmpty()) {
            return false;
        }
        long now = one.level().getGameTime();
        chest = raid.get().chests(one.blockPosition()).stream().filter(found -> !hopeless.contains(found.getBlockPos()) && village.get().watch().claim(found.getBlockPos(), one.getUUID(), now, now + CLAIM)).findFirst().orElse(null);
        return chest != null;
    }

    private Optional<Village> village() {
        return Raids.village((ServerLevel) one.level(), one.getData(CTDAttachments.RAIDER));
    }

    @Override
    public void start() {
        busy = 0;
        takes = Raids.of(one).flatMap(raid -> raid.rules((ServerLevel) one.level())).map(rules -> rules.end().takes()).orElse(0);
    }

    @Override
    public boolean canContinueToUse() {
        return chest != null && one.getTarget() == null && Raids.of(one).filter(raid -> !raid.isOver() && raid.chests(one.blockPosition()).contains(chest)).isPresent();
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        // whether it goes on is only asked every other tick
        if (chest == null) {
            return;
        }
        BlockPos at = chest.getBlockPos();
        if (one.position().add(0, 1, 0).distanceToSqr(at.getCenter()) > REACH * REACH) {
            if (!village().filter(village -> march.go(village, at)).isPresent()) {
                hopeless.add(at.immutable());
                chest = null;
            }
            return;
        }
        one.getNavigation().stop();
        one.getLookControl().setLookAt(at.getCenter());
        if (++busy % SWINGS == 0) {
            one.swing(InteractionHand.MAIN_HAND);
        }
        if (busy >= takes) {
            Raids.of(one).ifPresent(raid -> raid.plunder((ServerLevel) one.level(), one, chest));
            chest = null;
        }
    }

    @Override
    public void stop() {
        village().filter(village -> chest != null).ifPresent(village -> village.watch().leave(chest.getBlockPos(), one.getUUID()));
        chest = null;
        one.getNavigation().stop();
    }
}
