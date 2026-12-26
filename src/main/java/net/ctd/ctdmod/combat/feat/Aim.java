package net.ctd.ctdmod.combat.feat;

import org.jetbrains.annotations.Nullable;

import net.ctd.ctdmod.combat.Blows;
import net.ctd.ctdmod.combat.Fighter;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.Vec3;

/** Where someone shoots. On the server only. */
final class Aim {
    /** Arrows leave a little below the eyes, in blocks. */
    private static final double BELOW = 0.15;
    /** With nobody there, how far ahead the ground is aimed at, and how far below it is looked for, in blocks. */
    private static final double AHEAD = 9;
    private static final double DEEP = 24;

    private Aim() {
    }

    static Vec3 from(LivingEntity body) {
        return body.getEyePosition().subtract(0, BELOW, 0);
    }

    /** Whom they shoot at: the one a creature fights, the one a player threw in the air, or looks at. */
    @Nullable
    static LivingEntity target(Fighter fighter, float range) {
        LivingEntity body = fighter.body();
        LivingEntity target = body instanceof Mob mob ? mob.getTarget() : fighter.flight().target() != null ? fighter.flight().target() : Blows.aimed(body, range);
        return target != null && target.isAlive() && target.level() == body.level() && body.distanceTo(target) <= range ? target : null;
    }

    /** Straight to where a player looks, or to the middle of whom they mean. */
    static Vec3 way(Fighter fighter, float range) {
        LivingEntity body = fighter.body();
        LivingEntity target = body instanceof Player && fighter.flight().target() == null ? null : target(fighter, range);
        Vec3 at = target == null ? body.getEyePosition().add(body.getLookAngle().scale(range)) : middle(target);
        return at.subtract(from(body)).normalize();
    }

    /** The place on the ground that they mean, under someone or not. */
    static Vec3 ground(Fighter fighter, float range) {
        LivingEntity body = fighter.body();
        LivingEntity target = target(fighter, range);
        target = target == null ? fighter.sighted(range) : target;
        if (target != null) {
            return floor(target, target.position().add(0, 0.5, 0));
        }
        Vec3 eyes = body.getEyePosition();
        Vec3 look = body.getLookAngle();
        Vec3 end = look.y < -0.12 ? eyes.add(look.scale(range)) : eyes.add(fighter.ahead().scale(Math.min(AHEAD, range)));
        Vec3 seen = body.level().clip(new ClipContext(eyes, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, body)).getLocation();
        return floor(body, seen.subtract(end.subtract(eyes).normalize().scale(0.1)));
    }

    /** The ground under a place. */
    static Vec3 floor(LivingEntity body, Vec3 at) {
        return body.level().clip(new ClipContext(at, at.subtract(0, DEEP, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, body)).getLocation();
    }

    private static Vec3 middle(LivingEntity target) {
        return target.position().add(0, target.getBbHeight() * 0.6, 0);
    }
}
