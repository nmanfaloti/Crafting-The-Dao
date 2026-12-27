package net.ctd.ctdmod.skill.art.score;

import java.util.List;

import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * Something of an art that goes through the world: one place on the ground for each tick.
 *
 * @param from ticks after it left when it starts
 * @param size half of its width
 */
public record Track(int step, int index, int from, List<Vec3> points, Vec3 way, float size) {
    public int until() {
        return from + points.size() - 1;
    }

    /** @param time since the art left, in ticks */
    public Vec3 at(float time) {
        float on = Mth.clamp(time - from, 0, points.size() - 1);
        int before = Math.min((int) on, points.size() - 1);
        return points.get(before).lerp(points.get(Math.min(before + 1, points.size() - 1)), on - before);
    }
}
