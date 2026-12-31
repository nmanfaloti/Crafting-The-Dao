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

/** The cut of the swords of the Heavenly Demon: a crescent of night, its edge red, and tongues of black fire that are torn off it. */
final class BlackArcShock implements WorldEffect {
    /** Ticks: its whole life, and the time it takes to be drawn. */
    private static final int LENGTH = 13;
    private static final float DRAWN = 3;
    private static final float GROWS = 0.12f;
    private static final float INNER = 0.62f;
    private static final int PARTS = 24;
    private static final int TONGUES = 11;
    private static final int RED = 0xFF1E32;
    private static final int HOT = 0xFFB08A;
    private static final float SHAKE = 0.18f;
    private static final float SHAKEN = 4;

    private final Vec3 at;
    private final Vector3f way;
    private final Vector3f aside;
    private final float size;
    private final float arc;
    private final int seed = RandomSource.create().nextInt(64);
    private int age;

    /** @param aside to which side its head is drawn, square to the way @param arc in radians */
    BlackArcShock(Vec3 at, Vector3f way, Vector3f aside, float size, float arc) {
        this.at = at;
        this.way = way;
        this.aside = aside;
        this.size = size;
        this.arc = arc;
        WorldEffects.sound(at, SoundEvents.FIRECHARGE_USE, 0.45f, 0.6f);
        WorldEffects.sound(at, SoundEvents.TRIDENT_RIPTIDE_1.value(), 0.3f + 0.08f * size, 0.7f);
    }

    private Vector3f out(float angle) {
        return new Vector3f(way).mul(Mth.cos(angle)).fma(Mth.sin(angle), aside);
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
        float time = age + partialTick;
        float drawn = Mth.clamp(time / DRAWN, 0, 1);
        float gone = Mth.clamp((time - DRAWN) / (LENGTH - DRAWN), 0, 1);
        float shown = 1 - gone * gone;
        float grown = size * (1 + GROWS * gone);
        Vector3f heart = fx.local(at);
        LightBrush light = new LightBrush(new Matrix4f());
        sheet(light, LightBrush.Light.FLAME, heart, drawn, grown * 1.08f, INNER * 0.9f, RED, 0.9f * shown);
        sheet(light, LightBrush.Light.INK, heart, drawn, grown, INNER + 0.3f * gone, RED, shown);
        Vector3f before = null;
        for (int i = 0; i <= PARTS; i++) {
            Vector3f next = new Vector3f(heart).fma(grown, out(arc * ((float) i / PARTS * drawn - 0.5f)));
            if (before != null) {
                light.line(LightBrush.Light.CUT, new Vector3f(before), new Vector3f(next), 0.10f, i % 2 == 0 ? RED : HOT, shown, i);
            }
            before = next;
        }
        for (int i = 0; i < TONGUES; i++) {
            float on = (i + 0.5f) / TONGUES;
            float since = time - on * DRAWN;
            if (since > 0) {
                float left = Mth.clamp(1 - since / (LENGTH - DRAWN), 0, 1);
                Vector3f out = out(arc * (on - 0.5f));
                Vector3f from = new Vector3f(heart).fma(grown * 0.90f, out).add(0, 0.05f * since, 0);
                Vector3f to = new Vector3f(from).fma(0.5f + 0.12f * since, out).add(0, 0.8f + 0.08f * since, 0);
                light.line(LightBrush.Light.NIGHTFIRE, from, to, 0.55f, RED, left, seed + i);
            }
        }
        light.paint();
    }

    private void sheet(LightBrush light, LightBrush.Light look, Vector3f heart, float drawn, float outer, float inner, int rgb, float shown) {
        Vector3f[] in = new Vector3f[PARTS + 1];
        Vector3f[] out = new Vector3f[PARTS + 1];
        for (int i = 0; i <= PARTS; i++) {
            float k = (float) i / PARTS;
            Vector3f there = out(arc * (k * drawn - 0.5f));
            out[i] = new Vector3f(heart).fma(outer, there);
            // thin where it began
            in[i] = new Vector3f(heart).fma(outer * Mth.lerp(k, 0.94f, inner), there);
        }
        light.trail(look, in, out, rgb, shown, seed);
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
        return 48;
    }
}
