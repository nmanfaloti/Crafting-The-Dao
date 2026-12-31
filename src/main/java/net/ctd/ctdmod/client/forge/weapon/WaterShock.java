package net.ctd.ctdmod.client.forge.weapon;

import net.ctd.ctdmod.client.fx.FxBrush;
import net.ctd.ctdmod.client.fx.WorldEffect;
import net.ctd.ctdmod.client.fx.WorldEffects;
import net.ctd.ctdmod.client.vfx.InkBrush;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

/** The ground answers a blow as a lake would: rings run on it, and jets of both inks stand up in a circle. */
final class WaterShock implements WorldEffect {
    private static final int LENGTH = 16;
    private static final int PER_BLOCK = 2;
    /** Ticks a jet lives, and ticks between the first ones and the last. */
    private static final float LIVES = 10;
    private static final float SPREAD = 3;

    private final Vec3 at;
    private final float size;
    private final int seed = RandomSource.create().nextInt(64);
    private int age;

    /** @param size how far the rings go, in blocks */
    WaterShock(Vec3 at, float size) {
        this.at = at;
        this.size = size;
        WorldEffects.sound(at, SoundEvents.PLAYER_SPLASH_HIGH_SPEED, 0.4f + 0.12f * size, 1.15f - 0.07f * size);
        WorldEffects.sound(at, SoundEvents.GENERIC_SPLASH, 0.3f + 0.1f * size, 0.8f);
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
        InkBrush ink = new InkBrush(fx);
        ink.ripples(at, size * 1.15f, Math.min(1, time / LENGTH), 1);
        int jets = Math.round(PER_BLOCK * size) + 2;
        for (int i = 0; i < jets; i++) {
            float draw = Mth.frac(i * 0.618f + seed * 0.13f);
            float angle = Mth.TWO_PI * (i + 0.8f * draw) / jets;
            float far = size * (0.55f + 0.25f * draw);
            Vec3 out = new Vec3(Mth.cos(angle), 0, Mth.sin(angle));
            Vec3 way = out.yRot(1.4f * (Mth.frac(draw * 3.1f) - 0.5f));
            float high = (0.45f + 0.28f * size) * (0.55f + 0.7f * Mth.frac(draw * 7.3f));
            ink.curl(at.add(out.scale(far)), way, high, high * (0.7f + 0.6f * draw), 0.07f + 0.11f * high, i % 3 == 0 ? InkBrush.WHITE : InkBrush.BLACK, (time - SPREAD * draw) / LIVES, 1, seed + i);
        }
        ink.paint();
    }

    @Override
    public float shake(float partialTick) {
        return Math.min(0.5f, 0.09f * size) * Math.max(0, 1 - (age + partialTick) / 6);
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
