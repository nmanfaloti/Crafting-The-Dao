package net.ctd.ctdmod.client.forge.weapon;

import org.joml.Matrix4f;
import org.joml.Vector3f;

import net.ctd.ctdmod.client.fx.FxBrush;
import net.ctd.ctdmod.client.fx.WorldEffects;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** The smoke that a fist drew out of the ground. It stays where it was born; the body that was in it is somewhere else. */
final class SmokeVeil extends BoonLight {
    private static final int PUFFS = 18;
    /** Ticks it hangs once nobody hides in it any more. */
    private static final int HANGS = 14;
    private static final float WIDE = 1.5f;
    private static final float HIGH = 2.0f;
    private static final int NIGHT = 0x3A2A55;

    private final Vec3 born;
    private int since;

    SmokeVeil(LivingEntity body) {
        super(body);
        born = body.position();
        WorldEffects.sound(born, SoundEvents.FIRE_EXTINGUISH, 1.2f, 0.7f);
        WorldEffects.sound(born, SoundEvents.FIREWORK_ROCKET_BLAST, 1, 0.6f);
    }

    @Override
    boolean hides() {
        return isOn(body);
    }

    @Override
    public void tick() {
        super.tick();
        since += isOn(body) ? 0 : 1;
    }

    @Override
    public boolean isOver() {
        return since >= HANGS || body.isRemoved();
    }

    @Override
    public void render(FxBrush fx, float partialTick) {
        float time = age + partialTick;
        float open = 1 - (float) Math.pow(1 - Math.min(1, time / 6), 3);
        float shown = 1 - Mth.clamp((since > 0 ? since + partialTick : 0) / HANGS, 0, 1);
        LightBrush light = new LightBrush(new Matrix4f());
        Vector3f middle = fx.local(born);
        light.ground(LightBrush.Light.SHOCK, middle.x, middle.y + 0.05f, middle.z, 0.6f + 2.6f * open, HiddenBlade.COLOR.bright(), Math.max(0, 1 - time / 8), 2);
        for (int i = 0; i < PUFFS; i++) {
            float angle = i * 2.4f + 0.03f * time;
            float far = WIDE * open * Mth.sqrt((i + 0.5f) / PUFFS);
            float up = HIGH * Mth.frac(i * 0.618f) * open + 0.02f * time;
            Vector3f puff = new Vector3f(middle).add(far * Mth.cos(angle), 0.35f + up, far * Mth.sin(angle));
            int rgb = i % 3 == 0 ? HiddenBlade.COLOR.deep() : i % 3 == 1 ? HiddenBlade.COLOR.bright() : NIGHT;
            light.facing(LightBrush.Light.SMOKE, puff, 0.8f + 0.7f * open, i, rgb, 0.9f * shown * light.away(puff, 2), i);
        }
        light.paint();
    }

    @Override
    public Vec3 center() {
        return born;
    }
}
