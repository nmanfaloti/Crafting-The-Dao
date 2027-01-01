package net.ctd.ctdmod.village.murim.post;

import java.util.EnumSet;
import java.util.Optional;

import org.jetbrains.annotations.Nullable;

import net.ctd.ctdmod.combat.foe.WanderingCultivator;
import net.ctd.ctdmod.village.murim.duel.Duels;
import net.ctd.ctdmod.village.murim.folk.Villages;
import net.ctd.ctdmod.village.murim.talk.Talks;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.pathfinder.Path;

/** A disciple goes to their {@link Post} and holds it, unless they have someone to fight. */
public final class OnDutyGoal extends Goal {
    private static final double SPEED = 0.7;
    /** Their post is looked at again after this many ticks. */
    private static final int LOOKS = 20;
    private static final int AGAIN = 100;
    private static final int SIGHT = 48;
    /** On the flat, and in height. */
    private static final double THERE = 1.5;
    private static final double LEVEL = 2;

    private final WanderingCultivator one;
    @Nullable
    private Posts.Turn turn;
    @Nullable
    private BlockPos place;
    private int next;
    /** When there is no way, it is not looked for again before this. */
    private int again;
    /** Two people fight where their place is. */
    private boolean isAside;

    public OnDutyGoal(WanderingCultivator one) {
        this.one = one;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        return one.getTarget() == null && !Duels.isBusy(one) && Villages.of(one).isPresent();
    }

    @Override
    public void start() {
        next = 0;
    }

    @Override
    public void tick() {
        if (Talks.isTalking(one)) {
            return;
        }
        if (one.tickCount >= next) {
            next = one.tickCount + LOOKS;
            look();
        }
        if (turn != null && place != null && isThere()) {
            one.getNavigation().stop();
            if (!isAside) {
                turn.post().hold(turn.station());
            }
        }
    }

    private void look() {
        Posts.Turn before = turn;
        turn = Villages.of(one).flatMap(village -> Posts.of((ServerLevel) one.level(), village, one)).orElse(null);
        Optional<BlockPos> own = turn == null ? Optional.empty() : turn.post().place(turn.station());
        Optional<BlockPos> aside = own.flatMap(at -> Duels.aside(turn.station().village(), at));
        isAside = aside.isPresent();
        Optional<BlockPos> now = aside.or(() -> own);
        if (before != null && (turn == null || turn.post() != before.post() || !now.equals(Optional.ofNullable(place)))) {
            before.post().leave(one);
        }
        boolean isElsewhere = !now.equals(Optional.ofNullable(place));
        place = now.orElse(null);
        if (place != null && (isElsewhere || one.getNavigation().isDone() && one.tickCount >= again) && !isThere() && !one.isPassenger() && !one.isSleeping()) {
            walk();
        }
    }

    /** As far as they can see: the game would only look as far as they notice a foe. */
    private void walk() {
        Path path = one.getNavigation().createPath(place, 0, SIGHT);
        again = path == null || path.canReach() ? 0 : one.tickCount + AGAIN;
        one.getNavigation().moveTo(path, SPEED);
    }

    /** Those who sit or lie are where they should be. */
    private boolean isThere() {
        double x = one.getX() - place.getX() - 0.5;
        double z = one.getZ() - place.getZ() - 0.5;
        return one.isPassenger() || one.isSleeping() || x * x + z * z < THERE * THERE && Math.abs(one.getY() - place.getY()) < LEVEL;
    }

    @Override
    public void stop() {
        if (turn != null) {
            turn.post().leave(one);
        }
        turn = null;
        place = null;
        one.getNavigation().stop();
    }
}
