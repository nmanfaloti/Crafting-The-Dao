package net.ctd.ctdmod.client.alchemy.fx;

import java.util.ArrayList;
import java.util.List;

import net.ctd.ctdmod.client.fx.FxBrush;
import net.ctd.ctdmod.client.vfx.Aura.Effect;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

/** A forked lightning bolt, drawn once and flickering out. */
public final class Bolt {
    private static final int SPLITS = 5;
    private static final int LIFE = 9;

    final int at;
    final Vec3 to;
    private final int color;
    private final float width;
    private final List<List<Vec3>> strokes = new ArrayList<>();

    /** @param at tick when it strikes */
    public Bolt(RandomSource random, int at, Vec3 from, Vec3 to, int color, float width) {
        this.at = at;
        this.to = to;
        this.color = color;
        this.width = width;
        List<Vec3> trunk = jagged(random, from, to, 0.09);
        strokes.add(trunk);
        for (int i = 0; i < 4; i++) {
            Vec3 fork = trunk.get(4 + random.nextInt(trunk.size() - 8));
            Vec3 along = to.subtract(from).scale(0.12 + 0.16 * random.nextDouble());
            double spread = along.length();
            strokes.add(jagged(random, fork, fork.add(along).add((random.nextDouble() - 0.5) * 2 * spread, 0, (random.nextDouble() - 0.5) * 2 * spread), 0.14));
        }
    }

    private static List<Vec3> jagged(RandomSource random, Vec3 from, Vec3 to, double chaos) {
        List<Vec3> points = new ArrayList<>(List.of(from, to));
        double shift = from.distanceTo(to) * chaos;
        for (int split = 0; split < SPLITS; split++) {
            for (int i = points.size() - 1; i > 0; i--) {
                Vec3 middle = points.get(i - 1).add(points.get(i)).scale(0.5);
                points.add(i, middle.add(random.nextGaussian() * shift * 0.5, random.nextGaussian() * shift * 0.25, random.nextGaussian() * shift * 0.5));
            }
            shift *= 0.55;
        }
        return points;
    }

    /** How bright it is, 0 to 1: it strikes, dims, strikes again and dies. */
    public float light(float time) {
        float t = time - at;
        if (t < 0 || t > LIFE) {
            return 0;
        }
        return t < 1.5f ? 1 : t < 2.5f ? 0.35f : t < 4 ? 0.85f : (LIFE - t) / (LIFE - 4) * 0.6f;
    }

    public void render(FxBrush brush, float time) {
        float light = light(time);
        if (light <= 0) {
            return;
        }
        for (int i = 0; i < strokes.size(); i++) {
            float thick = i == 0 ? width : width * 0.45f;
            brush.ribbon(Effect.BOLT, strokes.get(i), along -> thick * (1 - 0.35f * along), color, along -> light, i);
        }
        brush.facing(Effect.GLOW, to, width * 9, color, light, 7);
        brush.flat(Effect.WAVE, to.add(0, 0.08, 0), width * 3 * (time - at + 1), color, light * 0.8f, 8);
    }
}
