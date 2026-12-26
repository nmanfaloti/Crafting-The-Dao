package net.ctd.ctdmod.client.forge.weapon;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** The way something went, tick after tick, as a smooth line. */
final class WakeLine {
    /** Points of the line in a tick. */
    private static final int FINE = 4;

    private WakeLine() {
    }

    /**
     * @param way where it was at each tick, the last one at the end
     * @param now where it is seen, if it still is
     * @return the last point is where it is now; empty if it did not move yet
     */
    static List<Vec3> through(List<Vec3> way, Vec3 now) {
        List<Vec3> places = new ArrayList<>(way);
        if (now != null) {
            // the last place told is ahead of where it is seen
            if (!places.isEmpty()) {
                places.removeLast();
            }
            places.add(now);
        }
        if (places.size() < 2) {
            return List.of();
        }
        int last = places.size() - 1;
        List<Vec3> points = new ArrayList<>(last * FINE + 1);
        for (int i = 0; i <= last * FINE; i++) {
            int part = Math.min(last - 1, i / FINE);
            float t = (float) i / FINE - part;
            Vec3 a = places.get(Math.max(0, part - 1));
            Vec3 b = places.get(part);
            Vec3 c = places.get(part + 1);
            Vec3 d = places.get(Math.min(last, part + 2));
            points.add(new Vec3(Mth.catmullrom(t, (float) (a.x - b.x), 0, (float) (c.x - b.x), (float) (d.x - b.x)),
                    Mth.catmullrom(t, (float) (a.y - b.y), 0, (float) (c.y - b.y), (float) (d.y - b.y)),
                    Mth.catmullrom(t, (float) (a.z - b.z), 0, (float) (c.z - b.z), (float) (d.z - b.z))).add(b));
        }
        return points;
    }
}
