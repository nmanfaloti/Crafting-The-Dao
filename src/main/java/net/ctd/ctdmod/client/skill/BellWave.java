package net.ctd.ctdmod.client.skill;

import org.joml.Vector3f;

import net.ctd.ctdmod.client.fx.FxBrush;
import net.ctd.ctdmod.client.fx.WorldEffect;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.Vec3;

/** The mouth of a bell that rang, that grows along the ground as far as it is heard. Walls stop it. */
final class BellWave implements WorldEffect {
    private static final float START = 1.1f;
    /** Ticks to get there, and to fade. */
    private static final float SPREADS = 7;
    private static final float FADES = 5;
    private static final float TALL = 0.62f;
    /** Directions a wall is looked for in. */
    private static final int WAYS = 72;
    private static final int PARTS = 144;
    private static final int ROWS = 6;
    private static final int PETALS = 36;
    /** Height at which walls stop it, in blocks. */
    private static final double KNEE = 0.6;
    private static final int LOBES = 12;

    private final Vec3 at;
    private final float reach;
    private final float strength;
    private final float[] stops = new float[WAYS];
    private int age;

    /** @param filled how much it gives back, 0 to 1 */
    BellWave(Entity from, float reach, float filled) {
        at = from.position();
        this.reach = reach;
        strength = 0.45f + 0.55f * filled;
        Vec3 knee = at.add(0, KNEE, 0);
        for (int i = 0; i < WAYS; i++) {
            float turn = Mth.TWO_PI * i / WAYS;
            Vec3 end = knee.add(reach * Mth.cos(turn), 0, reach * Mth.sin(turn));
            stops[i] = (float) from.level().clip(new ClipContext(knee, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, from)).getLocation().distanceTo(knee);
        }
    }

    @Override
    public void tick() {
        age++;
    }

    @Override
    public boolean isOver() {
        return age >= SPREADS + FADES;
    }

    @Override
    public Vec3 center() {
        return at;
    }

    @Override
    public double reach() {
        return 64;
    }

    /** What one frame of it needs. */
    private record Frame(Veil veil, Vector3f middle, float radius, float shown) {
    }

    private float open(float angle, float radius) {
        float way = Mth.positiveModulo(angle / Mth.TWO_PI * WAYS, WAYS);
        return radius <= stops[Math.round(way) % WAYS] + 0.15f ? 1 : 0;
    }

    @Override
    public void render(FxBrush fx, float partialTick) {
        float now = Math.min(age + partialTick, SPREADS + FADES);
        float gone = 1 - Mth.clamp(now / SPREADS, 0, 1);
        float radius = Mth.lerp(1 - gone * gone, START, reach);
        float shown = strength * Mth.clamp(1 - (now - SPREADS * 0.6f) / (SPREADS * 0.4f + FADES), 0, 1);
        Frame frame = new Frame(new Veil(fx.pose(), fx.buffers()), fx.local(at), radius, shown);
        wall(frame);
        line(frame, PARTS, 0.022f, 1, k -> new float[] {Mth.TWO_PI * k, 0});
        line(frame, PARTS, 0.07f, 0.16f, k -> new float[] {Mth.TWO_PI * k, 0});
        line(frame, PARTS, 0.007f, 0.8f, k -> new float[] {Mth.TWO_PI * k, 0.11f});
        if (frame.middle.length() < 32) {
            for (int i = 0; i < PETALS; i++) {
                float middle = Mth.TWO_PI * i / PETALS;
                for (int side = -1; side <= 1; side += 2) {
                    petal(frame, middle, side * 0.082f, 0.15f, 0.62f, 0.009f);
                    petal(frame, middle, side * 0.040f, 0.20f, 0.36f, 0.006f);
                }
            }
        }
        behind(frame, 0.80f, 0.020f, 0.55f);
        behind(frame, 0.60f, 0.012f, 0.35f);
        behind(frame, 0.42f, 0.008f, 0.20f);
    }

    private static Vector3f place(Frame frame, float angle, float up) {
        float lobe = 1 - (float) Math.pow(Math.abs(Mth.cos(LOBES * angle)), 1.5);
        float out = frame.radius - 0.34f * (float) Math.pow(up, 0.7);
        return new Vector3f(Mth.cos(angle) * out, 0.03f + 0.07f * lobe * (1 - up) * (1 - up) * (1 - up) + TALL * up, Mth.sin(angle) * out).add(frame.middle);
    }

    private static Vector3f normal(float angle) {
        return new Vector3f(Mth.cos(angle), 0.45f, Mth.sin(angle)).normalize();
    }

    private void wall(Frame frame) {
        for (int j = 0; j < ROWS; j++) {
            float low = (float) j / ROWS;
            float high = (float) (j + 1) / ROWS;
            for (int i = 0; i < PARTS; i++) {
                float a = Mth.TWO_PI * i / PARTS;
                float b = Mth.TWO_PI * (i + 1) / PARTS;
                veilPoint(frame, a, low, b, low, b, high, a, high);
            }
        }
    }

    private void veilPoint(Frame frame, float... corners) {
        Vector3f[] p = new Vector3f[4];
        int[] paint = new int[4];
        for (int i = 0; i < 4; i++) {
            float angle = corners[2 * i];
            float up = corners[2 * i + 1];
            p[i] = place(frame, angle, up);
            paint[i] = Veil.paint(Veil.mix(BellOfQi.IVORY, BellOfQi.BRONZE, 0.55f * up), 0.5f * frame.shown * (float) Math.pow(1 - up, 1.3) * open(angle, frame.radius));
        }
        frame.veil.quad(p[0], paint[0], p[1], paint[1], p[2], paint[2], p[3], paint[3]);
    }

    private interface Way {
        /** Angle and height, for a share of the line. */
        float[] at(float along);
    }

    private void line(Frame frame, int parts, float width, float light, Way way) {
        Vector3f[] points = new Vector3f[parts + 1];
        Vector3f[] normals = new Vector3f[parts + 1];
        int[] paints = new int[parts + 1];
        for (int i = 0; i <= parts; i++) {
            float[] at = way.at((float) i / parts);
            normals[i] = normal(at[0]);
            points[i] = place(frame, at[0], at[1]).fma(0.01f, normals[i]);
            paints[i] = Veil.paint(BellOfQi.IVORY, light * frame.shown * open(at[0], frame.radius) * (1 - 0.75f * at[1]));
        }
        frame.veil.lying(points, normals, width, paints);
    }

    private void petal(Frame frame, float middle, float wide, float from, float tall, float width) {
        line(frame, 10, width, 0.9f, k -> new float[] {middle + wide * (float) Math.pow(Math.max(0, Mth.sin(Mth.PI * k)), 0.75) * (1 - 0.25f * k), from + tall * k});
    }

    /** What it leaves on the ground. */
    private void behind(Frame frame, float share, float width, float light) {
        int parts = 96;
        Vector3f[] points = new Vector3f[parts + 1];
        Vector3f[] normals = new Vector3f[parts + 1];
        int[] paints = new int[parts + 1];
        for (int i = 0; i <= parts; i++) {
            float angle = Mth.TWO_PI * i / parts;
            float radius = frame.radius * share;
            normals[i] = new Vector3f(0, 1, 0);
            points[i] = new Vector3f(radius * Mth.cos(angle), 0.02f, radius * Mth.sin(angle)).add(frame.middle);
            paints[i] = Veil.paint(BellOfQi.IVORY, light * frame.shown * open(angle, radius));
        }
        frame.veil.lying(points, normals, width, paints);
    }

    @Override
    public float shake(float partialTick) {
        return Minecraft.getInstance().options.getCameraType().isFirstPerson() ? 0.12f * strength * Math.max(0, 1 - (age + partialTick) / SPREADS) : 0;
    }
}
