package net.ctd.ctdmod.village.murim.post;

import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;

import org.jetbrains.annotations.Nullable;

import net.ctd.ctdmod.combat.foe.WanderingCultivator;
import net.ctd.ctdmod.data.CTDAttachments;
import net.ctd.ctdmod.village.murim.duel.Duels;
import net.ctd.ctdmod.village.murim.folk.Villages;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.pathfinder.Path;

/** When their village is attacked, disciples leave their post and run to the attackers, wherever they are. */
public final class RallyGoal extends Goal {
    private static final double SPEED = 1;
    private static final int LOOKS = 20;
    private static final int BANDS = 6;
    private static final int SIGHT = 128;
    /** The way out of a great dojo, and across a town. */
    private static final float FARTHER = 12;
    /** Ticks before they look for their way again, if they still have one. */
    private static final int WAY = 60;
    private static final int NO_WAY = 120;
    /** A way this short is looked at more often: the other one moves too. */
    private static final int NEAR = 24;
    /** How far from the end of the way the other one may be, or this part of what is left of it. */
    private static final int STRAYS = 4;

    private final WanderingCultivator one;
    private final float usual;
    @Nullable
    private LivingEntity foe;
    private int next;

    /** @param usual how far they look for their way the rest of the time */
    public RallyGoal(WanderingCultivator one, float usual) {
        this.one = one;
        this.usual = usual;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    /** They split into bands: each one goes to another attacker, among the nearest. */
    private Optional<LivingEntity> pick() {
        List<LivingEntity> foes = Villages.of(one).map(village -> village.watch().foes().stream().filter(other -> other.isAlive() && other.hasData(CTDAttachments.RAIDER)).sorted(Comparator.comparingDouble(other -> other.distanceToSqr(one))).toList()).orElse(List.of());
        return foes.isEmpty() ? Optional.empty() : Optional.of(foes.get(Math.floorMod(one.getUUID().hashCode(), Math.min(BANDS, foes.size()))));
    }

    @Override
    public boolean canUse() {
        foe = one.getTarget() != null || Duels.isBusy(one) ? null : pick().orElse(null);
        return foe != null;
    }

    @Override
    public boolean canContinueToUse() {
        return foe != null && foe.isAlive() && one.getTarget() == null;
    }

    @Override
    public void tick() {
        if (foe == null || !foe.isAlive()) {
            foe = pick().orElse(null);
        }
        if (foe != null && one.tickCount >= next && !isOnTheWay()) {
            one.getNavigation().setMaxVisitedNodesMultiplier(FARTHER);
            Path path = one.getNavigation().createPath(way(), 1, SIGHT);
            next = one.tickCount + (path == null || !path.canReach() ? NO_WAY : path.getNodeCount() < NEAR ? LOOKS : WAY);
            one.getNavigation().moveTo(path, SPEED);
            one.getNavigation().setMaxVisitedNodesMultiplier(usual);
        }
    }

    /** The way they follow still leads to about where the other one is. */
    private boolean isOnTheWay() {
        Path path = one.getNavigation().getPath();
        return path != null && !path.isDone() && path.canReach() && path.getTarget().closerThan(way(), Math.max(STRAYS, path.getTarget().distManhattan(one.blockPosition()) / STRAYS));
    }

    private BlockPos way() {
        BlockPos at = foe.blockPosition();
        return Villages.of(one).flatMap(village -> Posts.gate(village, one.blockPosition(), at)).orElse(at);
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void stop() {
        foe = null;
        one.getNavigation().stop();
    }
}
