package net.ctd.ctdmod.client.skill;

import java.util.ArrayList;
import java.util.List;

import org.joml.Vector2f;
import org.joml.Vector3f;

import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;

/** A bell split into plates that part, more and more near the blow that was too much. */
final class BellCracks {
    private static final int PLATES = 46;
    /** Around the bell, an angle is worth this many blocks. */
    private static final float AROUND = 0.9f;
    /** Points on each side of a plate. */
    private static final int SIDES = 5;

    /** @param edge all around it @param off where it goes, in blocks once it is all broken */
    record Plate(Vector2f middle, List<Vector2f> edge, Vector3f off) {
    }

    private final List<Plate> plates = new ArrayList<>();

    /** @param angle where the blow fell */
    BellCracks(float angle, float height, RandomSource random) {
        Vector2f[] middles = new Vector2f[PLATES];
        for (int i = 0; i < PLATES; i++) {
            float far = (float) Math.pow(random.nextFloat(), 0.72);
            float turn = random.nextFloat() * Mth.TWO_PI;
            middles[i] = new Vector2f(angle + far * Mth.PI * Mth.cos(turn), Mth.clamp(height + far * 0.62f * Mth.sin(turn), 0.02f, 0.97f));
        }
        for (int i = 0; i < PLATES; i++) {
            List<Vector2f> edge = edge(middles, i);
            if (edge.size() > 2) {
                float away = (float) Math.hypot(Math.IEEEremainder(middles[i].x - angle, Mth.TWO_PI), (middles[i].y - height) * 2.4f);
                float far = 0.03f + 0.55f * (float) Math.exp(-(away / 0.7f) * (away / 0.7f));
                Vector3f off = BellShape.normal(middles[i].x, middles[i].y).mul(far * Mth.lerp(random.nextFloat(), 0.6f, 1.25f))
                        .add(new Vector3f(random.nextFloat() * 2 - 1, random.nextFloat() * 1.6f - 1.2f, random.nextFloat() * 2 - 1).mul(far * 0.35f));
                plates.add(new Plate(middles[i], fine(edge), off));
            }
        }
    }

    List<Plate> plates() {
        return plates;
    }

    /** Which plate a place of the bell is on. */
    int on(Vector2f place) {
        int nearest = 0;
        float least = Float.MAX_VALUE;
        for (int i = 0; i < plates.size(); i++) {
            float x = (float) Math.IEEEremainder(place.x - plates.get(i).middle.x, Mth.TWO_PI) * AROUND;
            float y = (place.y - plates.get(i).middle.y) * BellShape.TALL;
            if (x * x + y * y < least) {
                least = x * x + y * y;
                nearest = i;
            }
        }
        return nearest;
    }

    /** What is nearer to this middle than to any other. */
    private static List<Vector2f> edge(Vector2f[] middles, int own) {
        Vector2f me = middles[own];
        float tall = BellShape.TALL;
        List<Vector2f> shape = List.of(new Vector2f(-1.4f, -me.y * tall), new Vector2f(1.4f, -me.y * tall), new Vector2f(1.4f, (1 - me.y) * tall), new Vector2f(-1.4f, (1 - me.y) * tall));
        for (int j = 0; j < middles.length; j++) {
            for (int turn = -1; turn <= 1; turn++) {
                float x = (middles[j].x - me.x + turn * Mth.TWO_PI) * AROUND;
                float y = (middles[j].y - me.y) * tall;
                if ((j != own || turn != 0) && Math.abs(x) <= 2.9f) {
                    shape = cut(shape, x, y);
                }
            }
        }
        return shape.stream().map(p -> new Vector2f(me.x + p.x / AROUND * 0.985f, me.y + p.y / tall * 0.985f)).toList();
    }

    /** Keeps what is on this side of the middle of the way to a point. */
    private static List<Vector2f> cut(List<Vector2f> shape, float x, float y) {
        List<Vector2f> left = new ArrayList<>();
        for (int i = 0; i < shape.size(); i++) {
            Vector2f a = shape.get(i);
            Vector2f b = shape.get((i + 1) % shape.size());
            float from = (a.x - x / 2) * x + (a.y - y / 2) * y;
            float to = (b.x - x / 2) * x + (b.y - y / 2) * y;
            if (from <= 0) {
                left.add(a);
            }
            if (from * to < 0) {
                left.add(new Vector2f(a).lerp(b, from / (from - to)));
            }
        }
        return left;
    }

    private static List<Vector2f> fine(List<Vector2f> edge) {
        List<Vector2f> all = new ArrayList<>();
        for (int i = 0; i < edge.size(); i++) {
            for (int k = 0; k < SIDES; k++) {
                all.add(new Vector2f(edge.get(i)).lerp(edge.get((i + 1) % edge.size()), (float) k / SIDES));
            }
        }
        return all;
    }
}
