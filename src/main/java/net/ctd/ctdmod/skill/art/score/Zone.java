package net.ctd.ctdmod.skill.art.score;

import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** A place that an art strikes. Its foot is on the ground. */
public interface Zone {
    /** How far under its foot someone is still touched, in blocks: the ground is not flat. */
    double UNDER = 1.5;

    boolean touches(AABB body);

    /** All of it, and maybe more. */
    AABB bounds();

    private static boolean isLevel(AABB body, double foot, double high) {
        return body.minY <= foot + high && body.maxY >= foot - UNDER;
    }

    private static double thickness(AABB body) {
        return (body.getXsize() + body.getZsize()) / 4;
    }

    private static AABB box(Vec3 centre, double reach, double high) {
        return new AABB(centre.x - reach, centre.y - UNDER, centre.z - reach, centre.x + reach, centre.y + high, centre.z + reach);
    }

    /** A pillar. */
    record Disc(Vec3 centre, double radius, double high) implements Zone {
        @Override
        public boolean touches(AABB body) {
            Vec3 at = body.getCenter();
            return isLevel(body, centre.y, high) && Mth.length(at.x - centre.x, at.z - centre.z) <= radius + thickness(body);
        }

        @Override
        public AABB bounds() {
            return box(centre, radius + 2, high);
        }
    }

    /** What lies between two circles: whoever jumps over it is spared if it is low. */
    record Rim(Vec3 centre, double inner, double outer, double high) implements Zone {
        @Override
        public boolean touches(AABB body) {
            Vec3 at = body.getCenter();
            double far = Mth.length(at.x - centre.x, at.z - centre.z);
            return isLevel(body, centre.y, high) && far <= outer + thickness(body) && far >= inner - thickness(body);
        }

        @Override
        public AABB bounds() {
            return box(centre, outer + 2, high);
        }
    }

    /** A wall. @param way level, of length 1 @param half of its width */
    record Strip(Vec3 from, Vec3 way, double length, double half, double high) implements Zone {
        @Override
        public boolean touches(AABB body) {
            Vec3 off = body.getCenter().subtract(from);
            double along = off.x * way.x + off.z * way.z;
            double aside = Math.abs(off.x * way.z - off.z * way.x);
            double thick = thickness(body);
            return isLevel(body, from.y, high) && along >= -thick && along <= length + thick && aside <= half + thick;
        }

        @Override
        public AABB bounds() {
            return new AABB(from, from.add(way.scale(length))).inflate(half + 2, 0, half + 2).expandTowards(0, high, 0).expandTowards(0, -UNDER, 0);
        }
    }
}
