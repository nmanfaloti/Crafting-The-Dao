package net.ctd.ctdmod.season.beast;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import net.minecraft.world.phys.Vec3;

/** Where the head of a long beast went: its body goes through the same places. */
public final class Trail {
    private static final double STEP = 0.4;
    /** Its body makes room for its head: how close to it, but for the neck, and how fast. */
    private static final double ROOM = 4.5;
    private static final int NECK = 11;
    private static final double YIELDS = 0.2;
    /** How fast its sharp turns get round. */
    private static final double ROUNDS = 0.4;
    /** One that moves more than this in a tick did not fly there. */
    private static final double JUMP = 8;

    private final double length;
    /** From the last to the first. */
    private final Deque<Vec3> past = new ArrayDeque<>();

    public Trail(double length) {
        this.length = length;
    }

    /** To call at each tick, with where the head was before it and where it looks. */
    public void follow(Vec3 before, Vec3 now, Vec3 way) {
        if (past.isEmpty() || before.distanceTo(now) > JUMP || past.getFirst().distanceTo(before) > JUMP) {
            past.clear();
            for (double far = length; far >= STEP; far -= STEP) {
                past.addFirst(now.subtract(way.scale(far)));
            }
            return;
        }
        bend(now);
        if (past.getFirst().distanceTo(before) >= STEP) {
            past.addFirst(before);
            while (past.size() * STEP > length * 1.2) {
                past.removeLast();
            }
        }
    }

    /** Sharp turns get round, and when it turns back on itself the body bends away from the head instead of going through it. */
    private void bend(Vec3 head) {
        List<Vec3> was = new ArrayList<>(past);
        past.clear();
        for (int i = 0; i < was.size(); i++) {
            Vec3 place = was.get(i);
            if (i > 0 && i < was.size() - 1) {
                place = place.lerp(was.get(i - 1).lerp(was.get(i + 1), 0.5), ROUNDS);
            }
            double far = place.distanceTo(head);
            if (i >= NECK && far < ROOM) {
                place = place.add(place.subtract(head).add(0, 0.6, 0).normalize().scale((ROOM - far) * YIELDS));
            }
            past.addLast(place);
        }
    }

    /** Places of the body, the first at {@code start} behind the head, the others {@code apart} from each other. */
    public List<Vec3> places(Vec3 head, double start, double apart, int count) {
        List<Vec3> places = new ArrayList<>(count);
        Vec3 at = head;
        Vec3 way = new Vec3(0, 1, 0);
        double left = start;
        for (Vec3 next : past) {
            double far = at.distanceTo(next);
            if (far < 1.0e-4) {
                continue;
            }
            way = next.subtract(at).scale(1 / far);
            while (far >= left) {
                at = at.add(way.scale(left));
                far -= left;
                left = apart;
                places.add(at);
                if (places.size() == count) {
                    return places;
                }
            }
            left -= far;
            at = next;
        }
        while (places.size() < count) {
            at = at.add(way.scale(left));
            left = apart;
            places.add(at);
        }
        return places;
    }
}
