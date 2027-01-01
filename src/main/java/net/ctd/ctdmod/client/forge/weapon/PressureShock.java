package net.ctd.ctdmod.client.forge.weapon;

import org.joml.Matrix4f;
import org.joml.Vector3f;

import net.ctd.ctdmod.client.fx.FxBrush;
import net.ctd.ctdmod.client.fx.WorldEffect;
import net.ctd.ctdmod.client.fx.WorldEffects;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** The presence of an emperor: the sky comes down around them, one sheet after the other. */
final class PressureShock implements WorldEffect {
    private static final int SHEETS = 4;
    /** Ticks a sheet takes to come down, and from one to the next. */
    private static final float DOWN = 7;
    private static final float NEXT = 4;
    private static final float HIGH = 6;
    private static final float SHAKE = 0.12f;

    private final Vec3 foot;
    private final float size;
    private int age;

    PressureShock(Vec3 foot, float size) {
        this.foot = foot;
        this.size = size;
        WorldEffects.sound(foot, SoundEvents.WARDEN_HEARTBEAT, 2, 0.6f);
        WorldEffects.sound(foot, SoundEvents.BEACON_POWER_SELECT, 1, 0.6f);
    }

    @Override
    public void tick() {
        age++;
    }

    private static float length() {
        return NEXT * (SHEETS - 1) + DOWN + 5;
    }

    @Override
    public boolean isOver() {
        return age >= length();
    }

    @Override
    public void render(FxBrush fx, float partialTick) {
        float time = age + partialTick;
        Vector3f at = fx.local(foot);
        LightBrush light = new LightBrush(new Matrix4f());
        float whole = Math.min(1, time / 3) * Mth.clamp((length() - time) / 6, 0, 1);
        light.ground(LightBrush.Light.SIGIL, at.x, at.y + 0.06f, at.z, size * 1.05f, 0.03f * time, SkyBladeShock.AZURE, whole, 3);
        light.round(LightBrush.Light.PILLAR, new Vector3f(at), HIGH * 0.7f, up -> size, up -> new Vector3f(), SkyBladeShock.AZURE, 0.35f * whole, 2);
        for (int i = 0; i < SHEETS; i++) {
            float on = (time - NEXT * i) / DOWN;
            if (on <= 0) {
                continue;
            }
            float high = HIGH * Math.max(0, 1 - on * on);
            float lands = Math.max(0, on - 1) * DOWN / 5;
            float shown = Math.min(1, on * 2) * Math.max(0, 1 - lands);
            light.ground(LightBrush.Light.SHOCK, at.x, at.y + high + 0.08f, at.z, size * (1.1f + 0.25f * lands), i % 2 == 0 ? SkyBladeShock.PALE : SkyBladeShock.AZURE, shown, i);
            light.ground(LightBrush.Light.GROUND, at.x, at.y + high + 0.05f, at.z, size, SkyBladeShock.AZURE, 0.5f * shown, i + 8);
        }
        light.paint();
    }

    @Override
    public float shake(float partialTick) {
        float beat = Mth.frac((age + partialTick - DOWN) / NEXT);
        return age + partialTick < DOWN ? 0 : SHAKE * (1 - beat) * Mth.clamp((length() - age) / 8, 0, 1);
    }

    @Override
    public Vec3 center() {
        return foot;
    }

    @Override
    public double reach() {
        return 40;
    }
}
