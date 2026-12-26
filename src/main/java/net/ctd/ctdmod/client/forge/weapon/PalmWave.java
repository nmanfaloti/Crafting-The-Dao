package net.ctd.ctdmod.client.forge.weapon;

import org.joml.Matrix4f;
import org.joml.Vector3f;

import net.ctd.ctdmod.client.fx.FxBrush;
import net.ctd.ctdmod.client.fx.WorldEffect;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

/** The air that a palm of Qi pushes: rings as thin as threads that open one before the other, and lines flung with them. */
final class PalmWave implements WorldEffect {
    /** Ticks. */
    private static final int LENGTH = 9;
    private static final int RINGS = 3;
    /** A ring is late on the one before, as a share of the whole time, and smaller. */
    private static final float LATE = 0.12f;
    private static final float SMALLER = 0.25f;
    private static final int AROUND = 48;
    /** Turns that a ring makes: the light is thin at both ends, that lie on each other. */
    private static final float TURNS = 1.3f;
    private static final float THREAD = 0.05f;
    private static final int LINES = 22;
    private static final float LINE = 0.03f;
    private static final float SHAKE = 0.3f;
    private static final float SHAKEN = 5;
    /** Light nearer than this to the eyes fades, in blocks. */
    private static final float CLEAR = 1.2f;

    private final Vec3 at;
    private final Vector3f way;
    private final Vector3f right;
    private final Vector3f up;
    private final float size;
    private final int rgb;
    private int age;

    /** @param way where it goes, of length 1 and level */
    PalmWave(Vec3 at, Vector3f way, float size, int rgb) {
        this.at = at;
        this.way = way;
        this.size = size;
        this.rgb = rgb;
        right = new Vector3f(way).cross(0, 1, 0).normalize();
        up = new Vector3f(right).cross(way).normalize();
    }

    /** A circle as thin as a thread. @param u and v from its middle to its edge */
    static void ring(LightBrush light, Vector3f middle, Vector3f u, Vector3f v, float wide, int rgb, float strength) {
        Vector3f[] edge = new Vector3f[AROUND + 1];
        for (int i = 0; i <= AROUND; i++) {
            float angle = Mth.TWO_PI * TURNS * i / AROUND;
            edge[i] = new Vector3f(middle).fma(Mth.cos(angle), u).fma(Mth.sin(angle), v);
        }
        light.ribbon(LightBrush.Light.CUT, edge, along -> wide, rgb, along -> strength, true, 0);
    }

    @Override
    public void tick() {
        age++;
    }

    @Override
    public boolean isOver() {
        return age >= LENGTH;
    }

    @Override
    public void render(FxBrush fx, float partialTick) {
        float time = Math.min(1, (age + partialTick) / LENGTH);
        Vector3f middle = fx.local(at);
        LightBrush light = new LightBrush(new Matrix4f());
        for (int i = 0; i < RINGS; i++) {
            float own = Mth.clamp((time - LATE * i) / (1 - LATE * RINGS), 0, 1);
            if (own > 0 && own < 1) {
                float open = 1 - (1 - own) * (1 - own);
                float half = size * (1 - SMALLER * i) * (0.25f + 0.75f * open);
                Vector3f place = new Vector3f(middle).fma(size * open * (1 - SMALLER * i), way);
                ring(light, place, new Vector3f(right).mul(half), new Vector3f(up).mul(half), THREAD * (1 - 0.5f * own), rgb, (1 - own * own) * light.away(place, CLEAR));
            }
        }
        RandomSource random = RandomSource.create(LINES);
        float open = 1 - (1 - time) * (1 - time);
        for (int i = 0; i < LINES; i++) {
            float angle = Mth.TWO_PI * (i + random.nextFloat()) / LINES;
            Vector3f aside = new Vector3f(right).mul(Mth.cos(angle)).fma(Mth.sin(angle), up);
            float reach = size * (0.7f + 0.8f * random.nextFloat());
            float wide = size * (0.2f + 0.6f * random.nextFloat());
            Vector3f tip = new Vector3f(middle).fma(reach * open, way).fma(wide * open, aside);
            Vector3f tail = new Vector3f(middle).fma(reach * time * open * 0.8f, way).fma(wide * time * open * 0.8f, aside);
            light.line(LightBrush.Light.CUT, tail, tip, LINE * (1 - 0.6f * time), rgb, (1 - time * time) * light.away(tip, CLEAR), i);
        }
        if (time < 0.5f) {
            light.facing(LightBrush.Light.STAR, middle, 0.6f * size * (1 - time), 0, rgb, 1 - 2 * time, 5);
        }
        light.paint();
    }

    @Override
    public float shake(float partialTick) {
        return SHAKE * Math.max(0, 1 - (age + partialTick) / SHAKEN);
    }

    @Override
    public Vec3 center() {
        return at;
    }

    @Override
    public double reach() {
        return 32;
    }
}
