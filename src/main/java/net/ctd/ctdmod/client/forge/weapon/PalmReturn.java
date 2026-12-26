package net.ctd.ctdmod.client.forge.weapon;

import java.util.ArrayList;
import java.util.List;

import org.joml.Matrix4f;
import org.joml.Vector3f;

import net.ctd.ctdmod.client.fx.FxBrush;
import net.ctd.ctdmod.client.fx.WorldEffect;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/** Two palms push: two thin rings, and behind each thing they give back, a white line and a black one. */
public final class PalmReturn implements WorldEffect {
    private static final int LENGTH = 16;
    /** Ticks of the rings. */
    private static final float RINGS = 7;
    private static final float WIDE = 0.55f;
    private static final float THREAD = 0.035f;
    /** Ticks that a line remembers. */
    private static final int LINE = 5;
    private static final double MOVED = 0.01;
    private static final float THIN = 0.03f;
    private static final float ASIDE = 0.06f;
    private static final int WHITE = 0xEEF4FF;
    private static final int BLACK = 0x08080E;
    private static final double AHEAD = 0.9;
    private static final double BELOW = 0.35;
    /** Light nearer than this to the eyes fades, in blocks. */
    private static final float CLEAR = 1.2f;
    /** The same for the lines, that go away from them. */
    private static final float LINE_CLEAR = 4;

    /** @param places where it was, the last one first */
    private record Line(Entity thrown, List<Vec3> places) {
    }

    private final Vec3 palms;
    private final Vector3f way;
    private final List<Line> lines;
    private int age;

    public PalmReturn(Entity caster, List<Entity> given) {
        way = caster.getLookAngle().toVector3f();
        palms = caster.getEyePosition().add(caster.getLookAngle().scale(AHEAD)).subtract(0, BELOW, 0);
        lines = given.stream().map(thrown -> new Line(thrown, new ArrayList<>())).toList();
    }

    @Override
    public void tick() {
        age++;
        for (Line line : lines) {
            Vec3 now = line.thrown.position();
            // it is first where the disc held it, then flies
            if (!line.thrown.isRemoved() && (line.places.isEmpty() || now.distanceToSqr(line.places.getFirst()) > MOVED)) {
                line.places.addFirst(now);
            }
            if (line.places.size() > LINE || age > LENGTH - LINE && line.places.size() > 1) {
                line.places.removeLast();
            }
        }
    }

    @Override
    public boolean isOver() {
        return age >= LENGTH;
    }

    @Override
    public void render(FxBrush fx, float partialTick) {
        float now = age + partialTick;
        LightBrush light = new LightBrush(new Matrix4f());
        Vector3f right = new Vector3f(way).cross(0, 1, 0);
        if (right.lengthSquared() < 1e-4f) {
            right.set(1, 0, 0);
        }
        right.normalize();
        Vector3f up = new Vector3f(right).cross(way).normalize();
        float gone = Math.min(1, now / RINGS);
        for (int i = 0; i < 2 && gone < 1; i++) {
            float open = 1 - (1 - gone) * (1 - gone);
            float half = WIDE * (0.5f + open) * (1 + 0.35f * i);
            Vector3f middle = fx.local(palms).fma(open * (0.7f + 0.8f * i), way);
            PalmWave.ring(light, middle, new Vector3f(right).mul(half), new Vector3f(up).mul(half), THREAD / (1 + i), WHITE, (1 - gone) * light.away(middle, CLEAR));
        }
        float strength = Mth.clamp((LENGTH - now) / LINE, 0, 1);
        for (Line line : lines) {
            line(light, fx, line, new Vector3f(right).mul(ASIDE), LightBrush.Light.CUT, WHITE, strength, partialTick);
            line(light, fx, line, new Vector3f(right).mul(-ASIDE), LightBrush.Light.NIGHT, BLACK, strength, partialTick);
        }
        light.paint();
    }

    private static void line(LightBrush light, FxBrush fx, Line line, Vector3f aside, LightBrush.Light kind, int rgb, float strength, float partialTick) {
        if (line.places.size() < 2) {
            return;
        }
        Vector3f[] points = new Vector3f[line.places.size()];
        for (int i = 0; i < points.length; i++) {
            points[points.length - 1 - i] = fx.local(line.places.get(i)).add(aside);
        }
        int last = points.length - 1;
        light.ribbon(kind, points, along -> THIN, rgb, along -> {
            float near = light.away(points[Math.round(along * last)], LINE_CLEAR);
            return strength * near * near * along;
        }, true, 0);
    }

    @Override
    public Vec3 center() {
        return palms;
    }

    @Override
    public double reach() {
        return 64;
    }
}
