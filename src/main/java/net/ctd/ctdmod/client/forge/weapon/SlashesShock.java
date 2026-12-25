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

/** Cuts too fast to be seen, that only show once the blade is gone: long lines that cross each other, one after the other, then all burst. */
public final class SlashesShock implements WorldEffect {
    private static final float PER_BLOCK = 4;
    /** Ticks between the first cut and the last, that each one stays, and in all. */
    private static final float SPREAD = 5;
    private static final float STAY = 8;
    private static final int LENGTH = Mth.ceil(SPREAD + STAY);
    private static final float OPEN = 2;
    private static final float WIDE = 0.17f;
    /** How far from the middle they may pass, as a share of the size. */
    private static final float ASTRAY = 0.22f;
    /** How steep they may be, in radians. */
    private static final float STEEP = 1.1f;
    private static final float SHAKE = 0.5f;
    private static final float SHAKEN = 8;

    private final Vec3 at;
    private final float size;
    private final int rgb;
    private final int seed = RandomSource.create().nextInt();
    private int age;

    public SlashesShock(Vec3 at, float size, int rgb) {
        this.at = at;
        this.size = size;
        this.rgb = rgb;
        WorldEffects.sound(at, SoundEvents.TRIDENT_HIT, 0.9f, 1.3f);
        WorldEffects.sound(at, SoundEvents.PLAYER_ATTACK_CRIT, 1, 0.7f);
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
        Vector3f middle = fx.local(at);
        RandomSource random = RandomSource.create(seed);
        LightBrush light = new LightBrush(new Matrix4f());
        int count = Math.round(PER_BLOCK * size);
        for (int i = 0; i < count; i++) {
            float heading = random.nextFloat() * Mth.TWO_PI;
            float climb = (random.nextFloat() * 2 - 1) * STEEP;
            Vector3f way = new Vector3f(Mth.cos(heading) * Mth.cos(climb), Mth.sin(climb), Mth.sin(heading) * Mth.cos(climb));
            Vector3f through = new Vector3f(middle).add(astray(random), astray(random) * 0.6f, astray(random));
            float half = size * (0.65f + 0.35f * random.nextFloat());
            float own = time - SPREAD * i / count;
            if (own <= 0 || own >= STAY) {
                continue;
            }
            float open = Math.min(1, own / OPEN);
            float left = 1 - own / STAY;
            Vector3f from = new Vector3f(through).fma(-half, way);
            light.line(LightBrush.Light.CUT, from, new Vector3f(from).fma(2 * half * open, way), WIDE * (0.25f + 0.75f * left), rgb, Math.min(1, 1.6f * left), i);
        }
        light.facing(LightBrush.Light.STAR, middle, 0.5f * size, 0, rgb, Math.max(0, 1 - time / SPREAD), 5);
        light.paint();
    }

    private float astray(RandomSource random) {
        return (random.nextFloat() * 2 - 1) * ASTRAY * size;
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
        return 40;
    }
}
