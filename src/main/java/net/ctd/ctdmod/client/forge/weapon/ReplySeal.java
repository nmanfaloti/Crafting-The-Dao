package net.ctd.ctdmod.client.forge.weapon;

import org.joml.Matrix4f;
import org.joml.Vector3f;

import net.ctd.ctdmod.client.fx.FxBrush;
import net.ctd.ctdmod.client.fx.WorldEffects;
import net.ctd.ctdmod.client.vfx.GoldenHand;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;

/** A great hand of light stands before someone, its palm towards the enemy: whoever strikes it is answered. */
final class ReplySeal extends BoonLight {
    private static final float AHEAD = 1.15f;
    private static final float HALF = 1.05f;
    private static final float HIGH = 1.15f;
    /** As strong as it is for the others, it would hide the enemy from who holds it. */
    private static final float OWN = 0.45f;
    private static final float CLEAR = 1.4f;

    ReplySeal(LivingEntity body) {
        super(body);
        WorldEffects.sound(body.position(), SoundEvents.BELL_RESONATE, 1.2f, 1.5f);
    }

    @Override
    protected void grows() {
        WorldEffects.sound(body.position(), SoundEvents.BELL_BLOCK, 2.5f, 0.6f);
        WorldEffects.sound(body.position(), SoundEvents.ANVIL_LAND, 0.4f, 0.7f);
    }

    @Override
    public void render(FxBrush fx, float partialTick) {
        float shown = shown(partialTick);
        float yaw = body.getViewYRot(partialTick) * Mth.DEG_TO_RAD;
        Vector3f way = new Vector3f(-Mth.sin(yaw), 0, Mth.cos(yaw));
        Vector3f aside = new Vector3f(way).cross(0, 1, 0);
        Vector3f feet = fx.local(at(partialTick));
        LightBrush light = new LightBrush(new Matrix4f());
        Vector3f middle = new Vector3f(feet).fma(AHEAD, way).add(0, HIGH, 0);
        float half = HALF * (0.7f + 0.3f * shown) * (1 + 0.35f * charge);
        light.ground(LightBrush.Light.SEAL, feet.x, feet.y + 0.05f, feet.z, 1.7f * shown, 0.03f * (age + partialTick), PalmShock.GOLD, 0.8f * shown, 1);
        if (middle.length() > CLEAR) {
            GoldenHand.paint(fx, middle, way, new Vector3f(0, 1, 0), half, true, PalmShock.GOLD, shown);
        } else {
            light.quad(LightBrush.Light.PALM, middle, new Vector3f(aside).mul(half), new Vector3f(0, half, 0), PalmShock.GOLD, OWN * shown, 1);
        }
        light.paint();
    }
}
