package net.ctd.ctdmod.skill.art.shape;

import org.jetbrains.annotations.Nullable;

import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;

/** The way of what runs along the ground: it climbs a step, goes down a slope, and stops against a wall. The same on both sides. */
public final class GroundPath {
    /** What it climbs, and how far down it follows the ground, in blocks. */
    private static final double CLIMBS = 1.2;
    private static final double GOES_DOWN = 3;
    /** How much of the way down it does in a tick: it floats over a hole. In blocks. */
    private static final double SINKS = 1;

    private GroundPath() {
    }

    /** @param at on the ground. Where it is after a step, or nothing if a wall stops it. */
    @Nullable
    public static Vec3 step(Level level, Vec3 at, Vec3 step) {
        Vec3 over = at.add(0, CLIMBS, 0);
        Vec3 next = over.add(step);
        if (clip(level, over, next).getType() != HitResult.Type.MISS) {
            return null;
        }
        BlockHitResult ground = clip(level, next, next.subtract(0, CLIMBS + GOES_DOWN, 0));
        double low = next.y - CLIMBS - SINKS;
        return ground.getType() == HitResult.Type.MISS ? new Vec3(next.x, at.y, next.z) : new Vec3(next.x, Math.max(low, ground.getLocation().y), next.z);
    }

    /** The ground right under or over a place, no farther than this in blocks; the place itself if there is none. */
    public static Vec3 ground(Level level, Vec3 at, double search) {
        for (double high : new double[] {CLIMBS, search}) {
            BlockHitResult hit = clip(level, at.add(0, high, 0), at.subtract(0, search, 0));
            if (hit.getType() != HitResult.Type.MISS && !hit.isInside()) {
                return new Vec3(at.x, hit.getLocation().y, at.z);
            }
        }
        return at;
    }

    private static BlockHitResult clip(Level level, Vec3 from, Vec3 to) {
        return level.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, CollisionContext.empty()));
    }
}
