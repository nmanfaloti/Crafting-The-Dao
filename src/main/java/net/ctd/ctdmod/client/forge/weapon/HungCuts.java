package net.ctd.ctdmod.client.forge.weapon;

import org.joml.Matrix4f;
import org.joml.Vector3f;

import net.ctd.ctdmod.client.fx.FxBrush;
import net.ctd.ctdmod.client.fx.WorldEffect;
import net.ctd.ctdmod.client.fx.WorldEffects;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** Where a blade of Dongying went, three cuts stay in the air, thin as hairs, and tremble. Then all three open at once, each as tall as a house. */
final class HungCuts implements WorldEffect {
    private static final int CUTS = 3;
    /** Which way each goes, in degrees: a cross, and one level across it. */
    private static final float[] ROLLS = {48, 132, 4};
    private static final float OPENS = 9;
    private static final float DRAWN = 3;
    /** How much longer one is once it is open. */
    private static final float GROWS = 1.5f;
    private static final int WHITE = 0xFFFFFF;
    private static final int DEEP = 0x2E6BE8;
    private static final float SHAKE = 0.35f;

    private final Vec3 at;
    private final Vector3f way;
    private final Vector3f aside;
    private final float size;
    private final float far;
    private final float waits;
    private int age;
    private boolean open;

    /** @param size half of the length of one that waits @param far how many blocks ahead the last one is @param waits ticks */
    HungCuts(Vec3 at, Vector3f way, float size, float far, float waits) {
        this.at = at;
        this.way = way;
        this.aside = new Vector3f(way).cross(0, 1, 0).normalize();
        this.size = size;
        this.far = far;
        this.waits = waits;
        WorldEffects.sound(at, SoundEvents.AMETHYST_BLOCK_RESONATE, 1.2f, 1.7f);
    }

    @Override
    public void tick() {
        age++;
        if (!open && age >= waits) {
            open = true;
            Vec3 middle = center();
            WorldEffects.sound(middle, SoundEvents.AMETHYST_CLUSTER_BREAK, 1.8f, 1.1f);
            WorldEffects.sound(middle, SoundEvents.PLAYER_ATTACK_SWEEP, 1.6f, 0.6f);
            WorldEffects.sound(middle, SoundEvents.TRIDENT_THUNDER.value(), 0.6f, 1.6f);
        }
    }

    @Override
    public boolean isOver() {
        return age > waits + OPENS;
    }

    @Override
    public void render(FxBrush fx, float partialTick) {
        float time = age + partialTick;
        float since = time - waits;
        LightBrush light = new LightBrush(new Matrix4f());
        Vector3f foot = fx.local(at);
        for (int i = 0; i < CUTS; i++) {
            float roll = ROLLS[i] * Mth.DEG_TO_RAD;
            Vector3f along = new Vector3f(aside).mul(Mth.cos(roll)).add(0, Mth.sin(roll), 0);
            Vector3f middle = new Vector3f(foot).fma(far * (i + 0.6f) / CUTS, way);
            if (since < 0) {
                float drawn = Mth.clamp((time - i) / DRAWN, 0, 1);
                float trembles = 0.05f * Mth.sin(time * 2.7f + i * 2) * time / waits;
                middle.add(0, trembles, 0);
                line(light, middle, along, size * drawn, 0.08f, WHITE, drawn, i);
                line(light, middle, along, size * drawn, 0.42f, DEEP, 0.9f * drawn, i);
            } else {
                float shown = 1 - Mth.clamp(since / OPENS, 0, 1);
                float half = size * Mth.lerp(Mth.clamp(since / 2, 0, 1), 1, GROWS);
                line(light, middle, along, half, 1.5f * shown, DEEP, shown, i);
                line(light, middle, along, half, 0.55f * shown + 0.04f, WHITE, shown, i);
            }
        }
        light.paint();
    }

    private static void line(LightBrush light, Vector3f at, Vector3f along, float half, float wide, int rgb, float shown, int seed) {
        light.line(LightBrush.Light.CUT, new Vector3f(at).fma(-half, along), new Vector3f(at).fma(half, along), wide, rgb, shown, seed);
    }

    @Override
    public float shake(float partialTick) {
        return open ? SHAKE * Math.max(0, 1 - (age - waits + partialTick) / 5) : 0;
    }

    @Override
    public Vec3 center() {
        return at.add(way.x * far / 2, 0, way.z * far / 2);
    }

    @Override
    public double reach() {
        return 48;
    }
}
