package net.ctd.ctdmod.skill.effect;

import java.util.List;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * How far a body can go in a straight line, faster than it could walk: through creatures, but not through what stops it when it walks.
 *
 * @param climb how high a step it goes up, in blocks
 * @param drop  how deep a hole it goes down into: before a deeper one, it stops
 */
record Stride(double climb, double drop) {
    /** The way is looked at this often, in blocks: less than the width of any body. */
    private static final double STEP = 0.25;
    private static final double CLOSE = 1e-4;

    /** Where it gets, from a place towards another one, whose height does not matter. @param flies whether it goes over holes */
    Vec3 walk(LivingEntity body, Vec3 from, Vec3 to, boolean flies) {
        Vec3 way = to.subtract(from).multiply(1, 0, 1);
        int steps = (int) Math.ceil(way.length() / STEP);
        Vec3 step = steps == 0 ? Vec3.ZERO : way.scale(1.0 / steps);
        Vec3 at = from;
        for (int i = 0; i < steps; i++) {
            Vec3 next = step(body, at, step, flies);
            if (next == null) {
                return at;
            }
            at = next;
        }
        return at;
    }

    private Vec3 step(LivingEntity body, Vec3 at, Vec3 step, boolean flies) {
        AABB box = body.getBoundingBox().move(at.subtract(body.position()));
        double up = 0;
        if (!isFree(body, box, step)) {
            up = slide(body, box, new Vec3(0, climb, 0)).y;
            if (!isFree(body, box.move(0, up, 0), step)) {
                return null;
            }
        }
        Vec3 there = at.add(step).add(0, up, 0);
        if (flies && up == 0) {
            return there;
        }
        double deep = up + drop;
        double down = slide(body, box.move(step).move(0, up, 0), new Vec3(0, -deep - STEP, 0)).y;
        if (down < -deep - CLOSE) {
            return flies ? there : null;
        }
        return there.add(0, down, 0);
    }

    private static boolean isFree(LivingEntity body, AABB box, Vec3 step) {
        return slide(body, box, step).distanceToSqr(step) < CLOSE * CLOSE;
    }

    /** As the game moves it: blocks, the border of the world, and the walls that only hold this body. */
    private static Vec3 slide(LivingEntity body, AABB box, Vec3 step) {
        return Entity.collideBoundingBox(body, step, box, body.level(), List.of());
    }
}
