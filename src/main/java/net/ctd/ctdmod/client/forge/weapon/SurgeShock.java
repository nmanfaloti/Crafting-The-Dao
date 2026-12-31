package net.ctd.ctdmod.client.forge.weapon;

import net.ctd.ctdmod.client.fx.FxBrush;
import net.ctd.ctdmod.client.fx.WorldEffect;
import net.ctd.ctdmod.client.fx.WorldEffects;
import net.ctd.ctdmod.client.vfx.InkBrush;
import net.ctd.ctdmod.combat.boon.Circle;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** A wave of ink that opens around a place: what the {@link Circle} gives back. */
final class SurgeShock implements WorldEffect {
    private static final float FADES = 5;
    private static final float HIGH = 1.1f;
    private static final float HIGHER = 0.16f;

    private final Vec3 at;
    private final float size;
    private final int taken;
    private int age;

    SurgeShock(Vec3 at, float size, int taken) {
        this.at = at;
        this.size = size;
        this.taken = taken;
        WorldEffects.sound(at, SoundEvents.TRIDENT_RIPTIDE_3.value(), 1.6f + 0.2f * taken, 0.6f);
        WorldEffects.sound(at, SoundEvents.PLAYER_SPLASH_HIGH_SPEED, 1.6f, 0.5f);
    }

    @Override
    public void tick() {
        age++;
    }

    @Override
    public boolean isOver() {
        return age > size / Circle.SPEED + FADES;
    }

    @Override
    public void render(FxBrush fx, float partialTick) {
        float time = age + partialTick;
        float runs = size / Circle.SPEED;
        float far = Math.min(size, 0.6f + time * Circle.SPEED);
        float left = 1 - Mth.clamp((time - runs) / FADES, 0, 1);
        float high = (HIGH + HIGHER * taken) * Mth.sqrt(Math.min(1, time / 3)) * (0.35f + 0.65f * left);
        InkBrush ink = new InkBrush(fx);
        ink.ripples(at, size * 1.25f, Math.min(1, time / (runs + FADES)), 1);
        ink.surge(at, far, 0.55f * high, high, InkBrush.BLACK, left, taken);
        ink.paint();
    }

    @Override
    public float shake(float partialTick) {
        return Math.min(0.9f, 0.3f + 0.08f * taken) * Math.max(0, 1 - (age + partialTick) / 10);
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
