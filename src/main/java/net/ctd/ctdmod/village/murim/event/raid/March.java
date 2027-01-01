package net.ctd.ctdmod.village.murim.event.raid;

import java.util.Comparator;

import org.jetbrains.annotations.Nullable;

import net.ctd.ctdmod.combat.foe.WanderingCultivator;
import net.ctd.ctdmod.village.murim.folk.Newcomers;
import net.ctd.ctdmod.village.murim.folk.Village;
import net.ctd.ctdmod.village.murim.folk.VillageLife;
import net.ctd.ctdmod.village.murim.post.Posts;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.pathfinder.Path;

/** How they go to a place of a village: by a gate, if there are any, as long as they are out of it. */
final class March {
    private static final double SPEED = 0.9;
    private static final int LOOKS = 20;
    private static final int NO_WAY = 60;
    private static final int SIGHT = 96;
    /** They are at the gate from this near, in blocks. */
    private static final int THERE = 5;
    /** They give up a place they came no nearer to for so many ticks. */
    private static final int STUCK = 300;

    private final WanderingCultivator one;
    /** Not once they are in. */
    @Nullable
    private BlockPos gate;
    private boolean isIn;
    @Nullable
    private BlockPos to;
    private double nearest;
    private int since;
    private int next;

    March(WanderingCultivator one) {
        this.one = one;
    }

    /** At each tick. @return whether they can still hope to be there */
    boolean go(Village village, BlockPos place) {
        if (one.tickCount < next) {
            return true;
        }
        next = one.tickCount + LOOKS;
        if (!isIn) {
            if (gate == null) {
                gate = village.houses(Posts.GATES).min(Comparator.comparingDouble(house -> house.distance(one.blockPosition()))).map(house -> house.before(0)).orElse(null);
            }
            isIn = gate == null || one.blockPosition().closerThan(gate, THERE);
        }
        BlockPos now = isIn ? place : gate;
        double far = one.blockPosition().distSqr(now);
        if (!now.equals(to) || far < nearest - 1) {
            nearest = far;
            since = one.tickCount;
        }
        if (!now.equals(to) || one.getNavigation().isDone()) {
            to = now;
            Path path = one.getNavigation().createPath(now, 1, SIGHT);
            next = one.tickCount + (path == null || path.canReach() ? LOOKS : NO_WAY);
            one.getNavigation().moveTo(path, SPEED);
        }
        if (one.tickCount - since > STUCK) {
            // another way in, or another place
            isIn = true;
            slip(village);
            since = one.tickCount;
            to = null;
            return false;
        }
        return true;
    }

    /** The land may be closed to them: they come out by another street, if nobody sees them do it. */
    private void slip(Village village) {
        ServerLevel level = (ServerLevel) one.level();
        int unseen = VillageLife.of(level.registryAccess()).newcomers().unseen();
        if (Newcomers.isUnseen(level, one.blockPosition(), unseen)) {
            Newcomers.unseen(level, village, unseen).ifPresent(at -> one.teleportTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5));
        }
    }
}
