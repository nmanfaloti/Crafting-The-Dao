package net.ctd.ctdmod.client.forge.weapon;

import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import net.ctd.ctdmod.client.fx.FxBrush;
import net.ctd.ctdmod.client.fx.WorldEffect;
import net.ctd.ctdmod.client.fx.WorldEffects;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/** What a blade leaves on whoever it cuts, for an instant: a white gash, crossed by a second one if the blow is a great one, and red splinters. */
public final class SlashMark implements WorldEffect {
    private static final int WHITE = 0xFFFFFF;
    private static final int RED = 0xE01822;
    /** Ticks. */
    private static final int LENGTH = 7;
    private static final float HALF = 0.95f;
    private static final float WIDE = 0.075f;
    private static final float GREAT = 1.45f;
    private static final int SPLINTERS = 9;
    private static final float FLY = 1.15f;
    private static final float SPLINTER = 0.2f;

    private final Vec3 at;
    private final boolean strong;
    private final float tilt;
    private final int seed;
    private int age;

    private SlashMark(Entity target, boolean strong) {
        at = target.position().add(0, target.getBbHeight() * 0.62, 0);
        this.strong = strong;
        RandomSource random = RandomSource.create();
        tilt = (random.nextBoolean() ? 1 : -1) * (0.5f + 0.5f * random.nextFloat());
        seed = random.nextInt();
    }

    public static void show(@Nullable Entity target, boolean strong) {
        if (target != null) {
            WorldEffects.add(new SlashMark(target, strong));
        }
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
        Vector3f middle = at.subtract(fx.camera()).toVector3f();
        if (middle.lengthSquared() < 0.05f) {
            return;
        }
        // nearer than the body it cuts
        middle.mul(1 - Math.min(0.5f, 0.5f / middle.length()));
        Vector3f right = new Vector3f(middle).negate().cross(new Vector3f(0, 1, 0)).normalize();
        Vector3f up = new Vector3f(right).cross(middle).normalize();
        float size = strong ? GREAT : 1;
        float open = 1 - (1 - Math.min(1, time * 3)) * (1 - Math.min(1, time * 3));
        float strength = 1 - time * time;
        LightBrush light = new LightBrush(new Matrix4f());
        for (int side = 1; side >= (strong ? -1 : 1); side -= 2) {
            Vector3f way = around(right, up, tilt * side).mul(HALF * size * open);
            light.line(LightBrush.Light.CUT, new Vector3f(middle).sub(way), new Vector3f(middle).add(way), WIDE * size * (1 - 0.8f * time), WHITE, strength, 5);
        }
        RandomSource random = RandomSource.create(seed);
        for (int i = 0; i < SPLINTERS; i++) {
            Vector3f way = around(right, up, Mth.TWO_PI * (i + random.nextFloat()) / SPLINTERS);
            float far = size * FLY * (0.35f + 0.65f * random.nextFloat()) * open;
            Vector3f tip = new Vector3f(middle).fma(far, way);
            light.line(LightBrush.Light.CUT, new Vector3f(tip).fma(-SPLINTER * size * (1 - time), way), tip, WIDE * 0.45f, RED, strength, i);
        }
        light.paint();
    }

    private static Vector3f around(Vector3f right, Vector3f up, float angle) {
        return new Vector3f(right).mul(Mth.cos(angle)).fma(Mth.sin(angle), up);
    }

    @Override
    public Vec3 center() {
        return at;
    }

    @Override
    public double reach() {
        return 48;
    }
}
