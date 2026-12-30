package net.ctd.ctdmod.skill.effect;

import java.util.Optional;
import java.util.function.Predicate;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

/** Whom someone looks at, before any wall. */
final class Sight {
    /** How far beside a body the look may be, in blocks. */
    private static final float LOOSE = 0.3f;

    private Sight() {
    }

    static Optional<LivingEntity> aimed(LivingEntity body, double range, Predicate<LivingEntity> wanted) {
        Vec3 eyes = body.getEyePosition();
        Vec3 look = body.getLookAngle().scale(range);
        Vec3 end = body.level().clip(new ClipContext(eyes, eyes.add(look), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, body)).getLocation();
        EntityHitResult hit = ProjectileUtil.getEntityHitResult(body.level(), body, eyes, end, body.getBoundingBox().expandTowards(look).inflate(1),
                other -> other instanceof LivingEntity living && other.isPickable() && !other.isSpectator() && living.isAlive() && wanted.test(living), LOOSE);
        return hit == null ? Optional.empty() : Optional.of((LivingEntity) hit.getEntity());
    }
}
