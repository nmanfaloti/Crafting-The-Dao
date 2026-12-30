package net.ctd.ctdmod.season.beast;

import java.util.ArrayList;
import java.util.List;
import java.util.function.ToDoubleBiFunction;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** The body of a long beast: links that its head pulls, each held by the one before, that can only bend so much. */
public final class Spine {
    /** The most one link bends from the one before, in radians: it makes wide curves, and never folds. */
    private static final double BENDS = 14 * Mth.DEG_TO_RAD;
    /** How fast it gets straight again, and level. */
    private static final double STRAIGHTENS = 0.05;
    private static final double LEVELS = 0.05;
    /** How far from the head the links after its neck stay, and how fast they make room for it. */
    private static final double ROOM = 5;
    private static final int NECK = 7;
    private static final double YIELDS = 0.25;
    /** One that moves more than this in a tick did not fly there. */
    private static final double JUMP = 8;

    private final double start;
    private final double apart;
    private final int count;
    private final double over;
    private final ToDoubleBiFunction<Double, Double> ground;
    private Vec3 head;
    private List<Vec3> before = List.of();
    private List<Vec3> links = List.of();

    /** @param start from the head to the first link @param apart from one to the next @param over how high over the {@code ground} they stay */
    public Spine(double start, double apart, int count, double over, ToDoubleBiFunction<Double, Double> ground) {
        this.start = start;
        this.apart = apart;
        this.count = count;
        this.over = over;
        this.ground = ground;
    }

    /** To call at each tick, with where the head is and where it looks. */
    public void follow(Vec3 now, Vec3 look) {
        boolean isNew = head == null || head.distanceTo(now) > JUMP;
        Vec3 way = look.normalize().reverse();
        List<Vec3> next = new ArrayList<>(count);
        Vec3 last = now.add(way.scale(start));                              // its neck always goes on from its head
        next.add(last);
        for (int i = 1; i < count; i++) {
            Vec3 wanted = isNew ? way : pulled(i, last, now, way);
            way = bent(way, wanted, BENDS);
            Vec3 at = last.add(way.scale(apart));
            double low = ground.applyAsDouble(at.x, at.z) + over;
            if (at.y < low) {
                way = bent(way, new Vec3(at.x, low, at.z).subtract(last).normalize(), BENDS);
                at = last.add(way.scale(apart));
            }
            next.add(at);
            last = at;
        }
        before = isNew ? next : links;
        links = next;
        head = now;
    }

    /** Where this link would go from the {@code last} one, if it could bend as it wants. */
    private Vec3 pulled(int link, Vec3 last, Vec3 now, Vec3 way) {
        Vec3 was = links.get(link);
        double far = was.distanceTo(now);
        if (link >= NECK && far < ROOM) {
            was = was.add(was.subtract(now).add(0, 1.5, 0).normalize().scale((ROOM - far) * YIELDS));
        }
        Vec3 to = was.subtract(last);
        to = to.lengthSqr() < 1.0e-6 ? way : to.normalize();
        to = to.lerp(way, STRAIGHTENS);
        return new Vec3(to.x, to.y * (1 - LEVELS), to.z).normalize();
    }

    /** From one way to another, turning by no more than this. */
    private static Vec3 bent(Vec3 from, Vec3 to, double most) {
        double angle = Math.acos(Mth.clamp(from.dot(to), -1, 1));
        if (angle <= most) {
            return to;
        }
        Vec3 aside = to.subtract(from.scale(from.dot(to)));
        if (aside.lengthSqr() < 1.0e-6) {
            aside = from.cross(new Vec3(0, 1, 0.01));
        }
        return from.scale(Math.cos(most)).add(aside.normalize().scale(Math.sin(most))).normalize();
    }

    /** Where the links are, the first right behind the head. */
    public List<Vec3> links(float partialTick) {
        List<Vec3> all = new ArrayList<>(links.size());
        for (int i = 0; i < links.size(); i++) {
            all.add(before.get(i).lerp(links.get(i), partialTick));
        }
        return all;
    }
}
