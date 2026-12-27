package net.ctd.ctdmod.skill.effect;

import java.util.Comparator;
import java.util.Optional;
import java.util.function.Predicate;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Whom someone looks at: the hand of a skill does not have to be as sure as a blade. */
final class Aim {
    /** How far from the middle of the view a body can be, in degrees; near ones are wider than that. */
    private static final double WIDE = 9;

    private Aim() {
    }

    /** The one nearest to the middle of their view, that no wall hides. */
    static Optional<LivingEntity> at(ServerPlayer caster, double reach, Predicate<LivingEntity> wanted) {
        Vec3 eyes = caster.getEyePosition();
        return caster.level().getEntitiesOfClass(LivingEntity.class, caster.getBoundingBox().inflate(reach),
                        other -> other != caster && other.isAlive() && !other.isSpectator() && !(other instanceof LightningImage) && wanted.test(other)
                                && other.getBoundingBox().distanceToSqr(eyes) <= reach * reach && aside(caster, eyes, other) <= WIDE && caster.hasLineOfSight(other))
                .stream().min(Comparator.comparingDouble(other -> aside(caster, eyes, other)));
    }

    /** Degrees between where they look and the side of a body. */
    private static double aside(ServerPlayer caster, Vec3 eyes, LivingEntity other) {
        Vec3 look = caster.getLookAngle();
        Vec3 way = other.getBoundingBox().getCenter().subtract(eyes);
        double far = Math.max(way.length(), 0.01);
        double angle = Math.acos(Mth.clamp(look.dot(way) / far, -1, 1));
        double half = Math.atan2(Math.max(other.getBbWidth(), other.getBbHeight()) / 2, far);
        return Math.max(0, angle - half) * Mth.RAD_TO_DEG;
    }
}
