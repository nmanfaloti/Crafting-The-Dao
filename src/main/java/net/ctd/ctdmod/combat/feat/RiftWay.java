package net.ctd.ctdmod.combat.feat;

import org.jetbrains.annotations.Nullable;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** The way of something that runs on the ground: the same where it hurts and where it is seen. */
public final class RiftWay {
    /** Blocks it goes on at once. */
    public static final double STEP = 0.5;
    /** How far it climbs and falls from a step to the next, in blocks: a block, not a wall. */
    private static final double CLIMB = 1.05;
    private static final double DROP = 2.5;

    private RiftWay() {
    }

    /** The place on the ground after this one, or nothing before a wall or a hole. */
    @Nullable
    public static Vec3 next(Level level, Entity who, Vec3 from, Vec3 way, double far) {
        Vec3 over = from.add(0, CLIMB, 0);
        Vec3 there = over.add(way.scale(far));
        if (level.clip(of(who, over, there)).getType() != HitResult.Type.MISS) {
            return null;
        }
        HitResult ground = level.clip(of(who, there, there.subtract(0, CLIMB + DROP, 0)));
        return ground.getType() == HitResult.Type.MISS ? null : ground.getLocation();
    }

    private static ClipContext of(Entity who, Vec3 from, Vec3 to) {
        return new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, who);
    }
}
