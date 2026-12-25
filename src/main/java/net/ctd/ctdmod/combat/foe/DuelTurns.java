package net.ctd.ctdmod.combat.foe;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

import org.jetbrains.annotations.Nullable;

import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;

/** Whose turn it is to attack, among those who fight the same opponent. On the server only. */
final class DuelTurns {
    private static final Map<LivingEntity, DuelTurns> ALL = new WeakHashMap<>();
    /** From so many on, two attack at once. */
    private static final int MANY = 4;
    /** Ticks someone has to come and strike, before it is the turn of another. */
    private static final int PATIENCE = 80;
    /** Those nearer to each other than this share of an even circle go apart. */
    private static final float APART = 0.7f;

    /** From who waits for the longest to who has just attacked. */
    private final List<Mob> waiting = new ArrayList<>();
    private final Set<Mob> attacking = new HashSet<>();
    private final Set<Mob> ready = new HashSet<>();
    /** Whose turn it was at the last look, and since when. */
    @Nullable
    private Mob called;
    private long since;

    private DuelTurns() {
    }

    static DuelTurns of(LivingEntity target) {
        return ALL.computeIfAbsent(target, one -> new DuelTurns());
    }

    /** @param rested whether they would attack now. Tells whether they may. */
    boolean ask(Mob mob, LivingEntity target, boolean rested) {
        waiting.removeIf(one -> one.isRemoved() || !one.isAlive() || one.getTarget() != target);
        attacking.retainAll(waiting);
        ready.retainAll(waiting);
        if (!waiting.contains(mob)) {
            waiting.add(mob);
        }
        if (rested) {
            ready.add(mob);
        } else {
            ready.remove(mob);
        }
        if (attacking.contains(mob)) {
            return true;
        }
        if (!rested || attacking.size() >= (waiting.size() >= MANY ? 2 : 1) || waiting.stream().filter(one -> ready.contains(one) && !attacking.contains(one)).findFirst().orElse(null) != mob) {
            return false;
        }
        long now = mob.level().getGameTime();
        if (called != mob) {
            called = mob;
            since = now;
        } else if (now - since > PATIENCE && ready.size() > 1) {
            pass(mob);
            return false;
        }
        return true;
    }

    void attack(Mob mob) {
        attacking.add(mob);
    }

    /** They are done: the others come first. */
    void pass(Mob mob) {
        attacking.remove(mob);
        if (called == mob) {
            called = null;
        }
        if (waiting.remove(mob)) {
            waiting.add(mob);
        }
    }

    /** Which way to circle not to stand next to another one: 1, -1, or 0 if they are well where they are. */
    int spread(Mob mob, LivingEntity target) {
        float mine = around(mob, target);
        float nearest = Mth.PI;
        for (Mob other : waiting) {
            float gap = other == mob ? Mth.PI : wrap(around(other, target) - mine);
            nearest = Math.abs(gap) < Math.abs(nearest) ? gap : nearest;
        }
        return Math.abs(nearest) >= APART * Mth.TWO_PI / Math.max(2, waiting.size()) ? 0 : nearest > 0 ? -1 : 1;
    }

    private static float around(Mob mob, LivingEntity target) {
        return (float) Mth.atan2(mob.getZ() - target.getZ(), mob.getX() - target.getX());
    }

    private static float wrap(float angle) {
        return Mth.wrapDegrees(angle * Mth.RAD_TO_DEG) * Mth.DEG_TO_RAD;
    }
}
