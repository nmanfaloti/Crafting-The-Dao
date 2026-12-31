package net.ctd.ctdmod.client.skill.art.paint;

import net.ctd.ctdmod.client.forge.weapon.LightBrush.Light;
import net.ctd.ctdmod.client.skill.art.ArtLight;
import net.ctd.ctdmod.client.vfx.IronBrush.Matter;
import net.ctd.ctdmod.skill.art.score.Score;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import static net.ctd.ctdmod.client.skill.art.paint.Touches.*;

/** What the arts of the Tang are made of: needles, threads, stakes and the flowers they hide in. */
final class TangIron {
    private static final int SILVER = 0xF4EAFF;
    /** Half of the thickness of a needle for each block of its length. */
    private static final float SLENDER = 0.045f;
    /** Half of a thread and of its glow, in blocks. */
    private static final float THREAD = 0.035f;
    private static final float GLOW = 0.17f;
    private static final int PETALS = 7;
    private static final int KNOTS = 7;

    private TangIron() {
    }

    /** @param head its point @param way where it goes, of length 1 */
    static void needle(ArtLight light, Vec3 head, Vec3 way, float length, int glow, float shown) {
        Vec3 belly = head.subtract(way.scale(length * 0.62));
        light.bar(Matter.NEEDLE, head, belly, 0.004f, length * SLENDER, 4, glow, shown);
        light.bar(Matter.NEEDLE, belly, head.subtract(way.scale(length)), length * SLENDER, 0.004f, 4, glow, shown);
    }

    /** What it leaves behind it as it flies. */
    static void wake(ArtLight light, Vec3 head, Vec3 way, float length, int glow, float shown, int seed) {
        light.line(Light.SPARK, head.subtract(way.scale(length)), head, 0.13f, glow, 0.8f * shown, seed);
        light.line(Light.CUT, head.subtract(way.scale(0.7 * length)), head, 0.045f, SILVER, shown, seed);
    }

    /** A tense thread that everyone sees: a hair of silver in the colour of the art, that trembles. @param sways how far, in blocks */
    static void thread(ArtLight light, Vec3 from, Vec3 to, int glow, float sways, float time, float shown, int seed) {
        Vec3 middle = up(from.lerp(to, 0.5), sways * Mth.sin(1.9f * time + seed));
        Vec3[] line = {from, up(from.lerp(to, 0.25), 0.7 * sways * Mth.sin(1.9f * time + seed)), middle, up(from.lerp(to, 0.75), 0.7 * sways * Mth.sin(1.9f * time + seed)), to};
        light.path(Light.CUT, line, GLOW, glow, 0.65f * shown, false, seed);
        light.path(Light.CUT, line, THREAD, SILVER, shown, false, seed);
    }

    /** A thread that was cut: both halves whip back to where they are tied. @param since ticks */
    static void snapped(ArtLight light, Vec3 from, Vec3 to, int glow, float since, float lasts, int seed) {
        float left = 1 - since / lasts;
        if (since < 0 || left <= 0) {
            return;
        }
        for (int half = 0; half < 2; half++) {
            Vec3 tied = half == 0 ? from : to;
            Vec3 loose = tied.lerp(half == 0 ? to : from, 0.5 * left * left);
            Vec3 aside = aside(to.subtract(from).normalize()).scale((half == 0 ? 1 : -1) * 0.8 * (1 - left));
            Vec3[] line = {tied, tied.lerp(loose, 0.5).add(aside.scale(0.4)), up(loose, 0.9 * (1 - left)).add(aside), up(loose, 1.2 * (1 - left)).subtract(aside.scale(0.3))};
            light.path(Light.CUT, line, GLOW, glow, 0.8f * left, true, seed);
            light.path(Light.CUT, line, THREAD, SILVER, left, true, seed);
        }
    }

    /** A stake of black steel, its point up. @param out 0 to 1, how far out of the ground it is @param leans where to, in blocks at its top */
    static void stake(ArtLight light, Vec3 foot, Vec3 leans, float high, float half, float out, int glow, float shown) {
        Vec3 low = up(foot, -0.2 - high * (1 - out));
        Vec3 top = low.add(leans).add(0, high + 0.2, 0);
        Vec3 neck = low.lerp(top, 0.68);
        light.bar(Matter.IRON, low, neck, half * 0.75f, half, 5, glow, shown);
        light.bar(Matter.IRON, neck, up(neck, 0.10), half * 1.6f, half * 1.6f, 5, glow, shown);
        light.bar(Matter.NEEDLE, up(neck, 0.10), top, half * 0.95f, 0.005f, 4, glow, shown);
    }

    /**
     * The flower that opens at night and hides needles: long petals that curl back, and stamens tipped with poison.
     *
     * @param heart where the petals meet @param axis where it looks, of length 1 @param size length of a petal, in blocks @param open 0 to 1
     */
    static void flower(ArtLight light, Vec3 heart, Vec3 axis, float size, float open, float turn, int petal, int poison, float shown) {
        Vec3 side = Math.abs(axis.y) > 0.9 ? new Vec3(1, 0, 0) : axis.cross(UP).normalize();
        Vec3 other = axis.cross(side);
        for (int i = 0; i < PETALS && shown > 0.01f; i++) {
            float angle = turn + Mth.TWO_PI * i / PETALS;
            Vec3 out = side.scale(Mth.cos(angle)).add(other.scale(Mth.sin(angle)));
            Vec3 across = axis.cross(out);
            Vec3[] left = new Vec3[KNOTS];
            Vec3[] right = new Vec3[KNOTS];
            Vec3 at = heart;
            for (int k = 0; k < KNOTS; k++) {
                float on = (float) k / (KNOTS - 1);
                // shut, it goes straight along the axis; open, it leaves it and curls back
                float bend = open * (0.35f + 2.3f * on);
                double half = 0.17 * size * Mth.sin(Mth.PI * (0.12f + 0.88f * on));
                left[k] = at.subtract(across.scale(half));
                right[k] = at.add(across.scale(half));
                at = at.add(axis.scale(Mth.cos(bend)).add(out.scale(Mth.sin(bend))).scale(size / (KNOTS - 1)));
            }
            light.leaf(Matter.PETAL, left, right, petal, shown);
            Vec3 stem = axis.scale(0.8).add(out.scale(0.55 * open)).normalize();
            Vec3 tip = heart.add(stem.scale(0.75 * size * open));
            light.bar(Matter.NEEDLE, heart, tip, 0.012f * size, 0.006f * size, 3, poison, shown);
            light.facing(Light.STAR, tip, 0.13f * size, turn + i, poison, 0.9f * shown * open, i);
        }
        light.facing(Light.STAR, heart.add(axis.scale(0.15 * size)), 0.5f * size * open, turn, poison, 0.6f * shown, 3);
    }

    /** An arc on the ground. @param middle the way of its middle @param half how much of a turn it covers on each side, in degrees */
    static Vec3[] arc(Vec3 centre, Vec3 middle, float radius, float half, int parts) {
        Vec3[] line = new Vec3[parts + 1];
        for (int i = 0; i <= parts; i++) {
            line[i] = centre.add(Score.turned(middle, half * (2f * i / parts - 1)).scale(radius));
        }
        return line;
    }

    /** Poison that creeps over the ground. */
    static void mist(ArtLight light, Vec3 at, float size, int count, int rgb, float time, float shown) {
        for (int i = 0; i < count; i++) {
            float way = Mth.frac(time * 0.016f + i * 0.31f);
            float angle = i * 2.4f + 0.01f * time;
            float far = size * Mth.sqrt((i + 0.5f) / count);
            light.facing(Light.SMOKE, at.add(far * Mth.cos(angle), 0.25 + 1.1 * way, far * Mth.sin(angle)), 1.1f + 0.7f * way, i, rgb, shown * Mth.sin(way * Mth.PI), i);
        }
    }
}
