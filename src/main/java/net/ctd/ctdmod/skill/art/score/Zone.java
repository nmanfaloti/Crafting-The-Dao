package net.ctd.ctdmod.skill.art.score;

import java.util.List;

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

    static boolean isLevel(AABB body, double foot, double high) {
        return body.minY <= foot + high && body.maxY >= foot - UNDER;
    }

    private static double thickness(AABB body) {
        return (body.getXsize() + body.getZsize()) / 4;
    }

    static AABB box(Vec3 centre, double reach, double high) {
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

    /** A thread between two places. */
    record Thread(Vec3 from, Vec3 to) {
        /** How far from it a place is, seen from above. */
        public double away(Vec3 at) {
            Vec3 line = to.subtract(from).multiply(1, 0, 1);
            Vec3 off = at.subtract(from).multiply(1, 0, 1);
            double along = line.lengthSqr() < 1e-6 ? 0 : Mth.clamp(off.dot(line) / line.lengthSqr(), 0, 1);
            return off.subtract(line.scale(along)).length();
        }
    }

    /** Threads tense over the ground: one jumps over them if they are low. @param foot how high the ground is @param half of what a thread reaches aside of it */
    record Threads(List<Thread> all, double foot, double half, double high) implements Zone {
        @Override
        public boolean touches(AABB body) {
            Vec3 at = body.getCenter();
            return isLevel(body, foot, high) && all.stream().anyMatch(thread -> thread.away(at) <= half + thickness(body));
        }

        @Override
        public AABB bounds() {
            AABB whole = null;
            for (Thread thread : all) {
                AABB own = new AABB(thread.from, thread.to);
                whole = whole == null ? own : whole.minmax(own);
            }
            return whole == null ? new AABB(0, 0, 0, 0, 0, 0) : new AABB(whole.minX, foot - UNDER, whole.minZ, whole.maxX, foot + high, whole.maxZ).inflate(half + 2, 0, half + 2);
        }
    }

    /** What lies between two circles, but for one straight way through. @param way where it is from the middle, level, of length 1 @param half of its width: a whole body has to be in it */
    record Breached(Rim rim, Vec3 way, double half) implements Zone {
        @Override
        public boolean touches(AABB body) {
            Vec3 off = body.getCenter().subtract(rim.centre);
            boolean passes = off.x * way.x + off.z * way.z > 0 && Math.abs(off.x * way.z - off.z * way.x) + thickness(body) <= half;
            return !passes && rim.touches(body);
        }

        @Override
        public AABB bounds() {
            return rim.bounds();
        }
    }

    /** A zone that spares whoever is no higher than a place, as someone who crouches. */
    record Over(Zone open, double from) implements Zone {
        @Override
        public boolean touches(AABB body) {
            return body.maxY > from && open.touches(body);
        }

        @Override
        public AABB bounds() {
            return open.bounds();
        }
    }

    /** A zone that spares whoever has the middle of their body in one of these shelters. */
    record Sheltered(Zone open, List<Zone> shelters) implements Zone {
        @Override
        public boolean touches(AABB body) {
            Vec3 at = body.getCenter();
            AABB heart = new AABB(at, at);
            return open.touches(body) && shelters.stream().noneMatch(shelter -> shelter.touches(heart));
        }

        @Override
        public AABB bounds() {
            return open.bounds();
        }
    }
}
