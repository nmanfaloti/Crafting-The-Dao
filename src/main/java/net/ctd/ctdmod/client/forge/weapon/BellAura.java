package net.ctd.ctdmod.client.forge.weapon;

import org.joml.Matrix4f;
import org.joml.Vector3f;

import net.ctd.ctdmod.client.fx.FxBrush;
import net.ctd.ctdmod.client.fx.WorldEffects;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;

/** A bell of light around someone: it shakes and sends out a ring each time it is struck. */
final class BellAura extends BoonLight {
    private static final float HIGH = 3.4f;
    private static final float WIDE = 1.7f;
    /** Seen from inside, it lets the enemy through. */
    private static final float INSIDE = 0.30f;
    private static final float RINGS = 10;
    private static final float RING_WIDE = 4.5f;
    private static final float FALLS = 5;

    private int struckAt = -100;

    BellAura(LivingEntity body) {
        super(body);
        WorldEffects.sound(body.position(), SoundEvents.BELL_BLOCK, 3, 0.5f);
        WorldEffects.sound(body.position(), SoundEvents.BELL_RESONATE, 2, 0.9f);
    }

    @Override
    protected void grows() {
        struckAt = age;
        WorldEffects.sound(body.position(), SoundEvents.BELL_BLOCK, 4, 0.45f + 0.06f * (charge % 4));
        WorldEffects.sound(body.position(), SoundEvents.ANVIL_LAND, 0.5f, 0.6f);
    }

    /** Its lip opens, its shoulders are round. */
    private static float profile(float up) {
        float lip = 0.20f * (float) Math.pow(1 - Math.min(1, up / 0.26f), 2);
        return up < 0.70f ? 0.86f + lip - 0.10f * up : 0.79f * (float) Math.sqrt(Math.max(0.004, 1 - Math.pow((up - 0.70) / 0.30, 2)));
    }

    @Override
    public void render(FxBrush fx, float partialTick) {
        float time = age + partialTick;
        float since = time - struckAt;
        float ring = Mth.clamp(1 - since / RINGS, 0, 1);
        Vector3f feet = fx.local(at(partialTick));
        float seen = Mth.sqrt(feet.x * feet.x + feet.z * feet.z) < WIDE * 1.4f ? INSIDE : 1;
        float shown = shown(partialTick);
        float shakes = 0.09f * ring * Mth.sin(since * 2.6f);
        // it comes down on them
        Vector3f foot = new Vector3f(feet).add(0, 2.2f * (float) Math.pow(1 - Math.min(1, time / FALLS), 2), 0);
        LightBrush light = new LightBrush(new Matrix4f());
        light.round(LightBrush.Light.BELL, foot, HIGH, up -> WIDE * (1 + shakes) * profile(up), up -> new Vector3f(shakes * 2 * up, 0, 0), PalmShock.GOLD, seen * shown * (0.85f + 0.15f * ring), 1);
        light.round(LightBrush.Light.BELL, foot, HIGH * 0.985f, up -> WIDE * 0.97f * (1 + shakes) * profile(up), up -> new Vector3f(shakes * 2 * up, 0, 0), PalmShock.BRIGHT, seen * shown * (0.2f + 0.8f * ring), 2);
        light.ground(LightBrush.Light.SEAL, feet.x, feet.y + 0.05f, feet.z, WIDE * 1.5f, 0.02f * time, PalmShock.GOLD, 0.8f * shown, 1);
        light.facing(LightBrush.Light.STAR, new Vector3f(foot).add(0, HIGH, 0), 0.5f + 0.7f * ring, 0, PalmShock.BRIGHT, seen * shown * (0.4f + 0.6f * ring), 1);
        if (ring > 0) {
            float far = WIDE + (RING_WIDE - WIDE) * (float) Math.sqrt(1 - ring);
            light.ground(LightBrush.Light.SHOCK, feet.x, feet.y + 0.08f, feet.z, far * 1.2f, PalmShock.BRIGHT, ring, 2);
        }
        light.paint();
    }
}
