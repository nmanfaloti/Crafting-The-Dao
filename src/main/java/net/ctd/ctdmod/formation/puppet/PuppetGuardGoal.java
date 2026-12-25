package net.ctd.ctdmod.formation.puppet;

import java.util.EnumSet;
import java.util.Optional;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;

/** What a puppet does all the time: goes after its target, comes back, and walks around when there is none. */
final class PuppetGuardGoal extends Goal {
    private static final double CHASE_SPEED = 1.1;
    private static final double PATROL_SPEED = 0.7;
    private static final int TICKS_BETWEEN_HITS = 20;
    /** Ticks between two looks for a way to a target that moves. */
    private static final int PATH_INTERVAL = 10;
    /** Ticks between two looks at how far it went, and the least it must have done. */
    private static final int PROGRESS_INTERVAL = 20;
    private static final double PROGRESS = 0.5;
    /** After this many times without moving, it gives up. */
    private static final int MOST_FAILURES = 5;
    private static final int MOST_FAILED_WALKS = 4;
    private static final int SHORTEST_REST = 60;
    private static final int MORE_REST = 100;
    private static final float TURN_SPEED = 30;

    private final StonePuppet puppet;
    private int untilHit;
    private int untilPath;
    private int untilProgress;
    private int rest;
    private Vec3 lastPlace = Vec3.ZERO;
    private int failures;
    /** Walks in a row that led nowhere, when it has no target. */
    private int failedWalks;

    PuppetGuardGoal(StonePuppet puppet) {
        this.puppet = puppet;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        return true;
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        untilHit--;
        untilPath--;
        LivingEntity target = puppet.getTarget();
        if (target != null) {
            rest = 0;
            fight(target);
        } else if (!puppet.army().isInZones(puppet)) {
            comeBack();
        } else {
            patrol();
        }
    }

    private void fight(LivingEntity target) {
        puppet.getLookControl().setLookAt(target, TURN_SPEED, TURN_SPEED);
        if (puppet.canHit(target)) {
            puppet.getNavigation().stop();
            failures = 0;
            if (untilHit <= 0) {
                untilHit = TICKS_BETWEEN_HITS;
                puppet.swing();
            }
            return;
        }
        if (untilPath <= 0) {
            untilPath = PATH_INTERVAL;
            puppet.getNavigation().moveTo(target, CHASE_SPEED);
        }
        if (isStuck()) {
            puppet.ignore(target);
        }
    }

    private void comeBack() {
        if (untilPath <= 0) {
            untilPath = PATH_INTERVAL;
            Vec3 core = puppet.army().core().getCenter();
            puppet.getNavigation().moveTo(core.x, core.y, core.z, CHASE_SPEED);
        }
        if (isStuck()) {
            puppet.goHome();
        }
    }

    private void patrol() {
        if (!puppet.getNavigation().isDone()) {
            if (isStuck()) { // Someone may stand in its way
                puppet.getNavigation().stop();
                rest = 0;
                failWalk();
            } else if (failures == 0) {
                failedWalks = 0;
            }
            return;
        }
        if (--rest > 0) {
            return;
        }
        rest = SHORTEST_REST + puppet.getRandom().nextInt(MORE_REST);
        failures = 0;
        Optional<Vec3> place = puppet.army().placeToPatrol((ServerLevel) puppet.level(), puppet);
        boolean walks = place.isPresent() && puppet.getNavigation().moveTo(place.get().x, place.get().y,
                place.get().z, PATROL_SPEED) && puppet.getNavigation().getPath().getNodeCount() > 1;
        if (walks) {
            untilProgress = PROGRESS_INTERVAL;
            lastPlace = puppet.position();
        } else {
            failWalk();
        }
    }

    /** It tries other ways first, then goes into the ground: it may be in a hole. */
    private void failWalk() {
        failedWalks++;
        if (failedWalks >= MOST_FAILED_WALKS) {
            failedWalks = 0;
            puppet.goHome();
        }
    }

    /** Whether it has not moved for a while, though it should have. */
    private boolean isStuck() {
        if (--untilProgress > 0) {
            return false;
        }
        untilProgress = PROGRESS_INTERVAL;
        boolean moved = !puppet.position().closerThan(lastPlace, PROGRESS);
        lastPlace = puppet.position();
        failures = moved ? 0 : failures + 1;
        if (failures < MOST_FAILURES) {
            return false;
        }
        failures = 0;
        return true;
    }
}
