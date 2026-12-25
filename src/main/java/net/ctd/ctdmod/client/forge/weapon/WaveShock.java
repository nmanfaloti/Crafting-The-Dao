package net.ctd.ctdmod.client.forge.weapon;

import org.joml.Matrix4f;
import org.joml.Vector3f;

import net.ctd.ctdmod.client.fx.FxBrush;
import net.ctd.ctdmod.client.fx.WorldEffect;
import net.ctd.ctdmod.client.fx.WorldEffects;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

/** The air a blow pushes before it: rings that open one before the other, and thin lines flung with them. */
public final class WaveShock implements WorldEffect {
    /** Ticks. */
    private static final int LENGTH = 9;
    private static final int RINGS = 3;
    /** A ring is late on the one before, as a share of the whole time. */
    private static final float LATE = 0.13f;
    private static final float SMALLER = 0.24f;
    /** How far they go, as a share of the size. */
    private static final float GO = 1.25f;
    private static final int LINES = 16;
    private static final float LINE_WIDE = 0.035f;
    private static final float SHAKE = 0.32f;
    private static final float SHAKEN = 5;
    /** Light nearer than this to the eyes fades, in blocks. */
    private static final float CLEAR = 1.2f;

    private final Vec3 at;
    private final Vector3f way;
    private final Vector3f right;
    private final Vector3f up;
    private final float size;
    private final int rgb;
    private final int seed = RandomSource.create().nextInt();
    private int age;

    /** @param way where it goes, of length 1 and never straight up */
    public WaveShock(Vec3 at, Vector3f way, float size, int rgb) {
        this.at = at;
        this.way = way;
        this.size = size;
        this.rgb = rgb;
        right = new Vector3f(way).cross(0, 1, 0).normalize();
        up = new Vector3f(right).cross(way).normalize();
        WorldEffects.sound(at, SoundEvents.WIND_CHARGE_BURST.value(), 0.7f, 0.8f);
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
        for (int i = RINGS - 1; i >= 0; i--) {
            float own = Mth.clamp((time - LATE * i) / (1 - LATE * RINGS), 0, 1);
            if (own > 0 && own < 1) {
                float open = 1 - (1 - own) * (1 - own) * (1 - own);
                float half = size * (1 - SMALLER * i) * (0.2f + 0.8f * open);
                Vector3f place = new Vector3f(middle).fma(size * GO * open * (1 - SMALLER * i), way);
                light.quad(LightBrush.Light.SHOCK, place, new Vector3f(right).mul(half), new Vector3f(up).mul(half), rgb, (1 - own * own) * light.away(place, CLEAR), seed + i);
            }
        }
        RandomSource random = RandomSource.create(seed);
        float open = 1 - (1 - time) * (1 - time);
        for (int i = 0; i < LINES; i++) {
            float angle = Mth.TWO_PI * (i + random.nextFloat()) / LINES;
            Vector3f aside = new Vector3f(right).mul(Mth.cos(angle)).fma(Mth.sin(angle), up);
            float reach = size * GO * (0.7f + 0.6f * random.nextFloat());
            float wide = size * (0.35f + 0.55f * random.nextFloat());
            Vector3f tip = new Vector3f(middle).fma(reach * open, way).fma(wide * open, aside);
            Vector3f tail = new Vector3f(middle).fma(reach * open * open * 0.75f, way).fma(wide * open * open * 0.75f, aside);
            light.line(LightBrush.Light.CUT, tail, tip, LINE_WIDE * (1 - 0.6f * time), rgb, (1 - time * time) * light.away(tip, CLEAR), i);
        }
        if (time < 0.5f) {
            light.facing(LightBrush.Light.STAR, middle, 0.55f * size * (1 - time), 0, rgb, 1 - 2 * time, 5);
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
