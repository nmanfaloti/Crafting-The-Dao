package net.ctd.ctdmod.combat;

import java.util.Comparator;

import org.jetbrains.annotations.Nullable;

import net.ctd.ctdmod.combat.action.ExecutionAction;
import net.ctd.ctdmod.combat.style.CombatStyle;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Who can be executed, by whom, and what it does to them. */
public final class Executions {
    /** Cosine of how far aside of where one looks the victim may be. */
    private static final double AHEAD = 0.4;
    /** A player is left with this much health: half a heart. */
    private static final float LEFT = 1;

    private Executions() {
    }

    /** The nearest one that stands broken before someone, or nothing. A client asks for what it shows, the server for what it does. */
    @Nullable
    public static Fighter victim(Fighter striker) {
        CombatStyle rules = striker.rules();
        if (rules == null) {
            return null;
        }
        LivingEntity body = striker.body();
        float reach = rules.execution().reach();
        return body.level().getEntitiesOfClass(LivingEntity.class, body.getBoundingBox().inflate(reach), other -> other != body && isOpen(other) && isAhead(body, other)
                && body.distanceTo(other) <= reach && Blows.mayHit(body, other) && body.hasLineOfSight(other)).stream()
                .min(Comparator.comparingDouble(body::distanceToSqr)).map(Fighter::of).orElse(null);
    }

    private static boolean isOpen(LivingEntity other) {
        Fighter fighter = Fighter.of(other);
        return fighter != null && other.isAlive() && fighter.isOpen();
    }

    private static boolean isAhead(LivingEntity body, LivingEntity other) {
        Vec3 way = other.position().subtract(body.position()).multiply(1, 0, 1).normalize();
        return way.dot(Vec3.directionFromRotation(0, body.getYRot())) > AHEAD;
    }

    /** The execution whose weapon is going through this one right now. */
    @Nullable
    static ExecutionAction under(@Nullable Fighter striker, LivingEntity victim) {
        return striker != null && striker.landing() != null && striker.action() instanceof ExecutionAction execution && execution.victim() == victim ? execution : null;
    }

    /** Between players nobody dies of it. */
    static float spare(LivingEntity victim, float damage) {
        return Math.min(damage, Math.max(0, victim.getHealth() - LEFT));
    }
}
