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
    /** Where the stroke lies, at its head and at its tail, as shares of its size. */
    private static final float INNER = 0.58f;
    private static final float OUTER = 1.42f;
    private static final float INNER_TAIL = 0.86f;
    private static final float OUTER_TAIL = 1.16f;
    private static final int PARTS = 24;
    private static final int RED = 0xFF1E32;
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
        burn(light, heart, drawn, grown, shown);
        light.paint();
    }

    /** One stroke, thin where it began. Past the edge of the blow there is only room for what burns away from it. */
    private void burn(LightBrush light, Vector3f heart, float drawn, float grown, float shown) {
        Vector3f[] in = new Vector3f[PARTS + 1];
        Vector3f[] out = new Vector3f[PARTS + 1];
        for (int i = 0; i <= PARTS; i++) {
            float k = (float) i / PARTS;
            Vector3f there = out(arc * (k * drawn - 0.5f));
            in[i] = new Vector3f(heart).fma(grown * Mth.lerp(k, INNER_TAIL, INNER), there);
            out[i] = new Vector3f(heart).fma(grown * Mth.lerp(k, OUTER_TAIL, OUTER), there);
        }
        light.trail(LightBrush.Light.NIGHTARC, in, out, RED, shown, seed);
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
