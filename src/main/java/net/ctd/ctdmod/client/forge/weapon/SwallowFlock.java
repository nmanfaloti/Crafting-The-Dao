package net.ctd.ctdmod.client.forge.weapon;

import org.joml.Matrix4f;
import org.joml.Vector3f;

import net.ctd.ctdmod.client.fx.FxBrush;
import net.ctd.ctdmod.client.fx.WorldEffects;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Swallows of light that wheel around someone, and the wind they leave behind them. */
final class SwallowFlock extends BoonLight {
    private static final float NEAR = 1.7f;
    private static final float WIDER = 0.8f;
    private static final float SIZE = 0.62f;
    /** Radians per tick. */
    private static final float TURNS = 0.17f;
    private static final float FLAPS = 0.9f;
    private static final int TAIL = 9;
    private static final float BACK = 0.1f;
    /** Nearer than this to the eyes one fades, in blocks. */
    private static final float CLEAR = 1.6f;

    SwallowFlock(LivingEntity body) {
        super(body);
        WorldEffects.sound(body.position(), SoundEvents.PHANTOM_FLAP, 0.8f, 1.7f);
        WorldEffects.sound(body.position(), SoundEvents.AMETHYST_BLOCK_CHIME, 1, 1.4f);
    }

    /** Where one is, from the feet of who it turns around. */
    private Vector3f place(int i, float time) {
        float lane = Mth.frac(i * 0.618f);
        float angle = Mth.TWO_PI * i / Math.max(1, charge) + time * TURNS * (1 + 0.25f * lane);
        float far = NEAR + WIDER * lane;
        return new Vector3f(far * Mth.cos(angle), 0.45f + 1.7f * Mth.frac(i * 0.382f) + 0.25f * Mth.sin(time * 0.13f + i * 2), far * Mth.sin(angle));
    }

    @Override
    public void render(FxBrush fx, float partialTick) {
        float shown = shown(partialTick);
        float time = age + partialTick;
        Vector3f feet = fx.local(at(partialTick));
        LightBrush light = new LightBrush(new Matrix4f());
        light.ground(LightBrush.Light.SHOCK, feet.x, feet.y + 0.05f, feet.z, 2.4f + 0.15f * Mth.sin(time * 0.3f), SwallowArt.SKY, 0.5f * shown, 3);
        for (int i = 0; i < charge; i++) {
            int one = i;
            Vector3f at = place(i, time).add(feet);
            Vector3f way = new Vector3f(at).sub(place(i, time - 0.5f).add(feet)).normalize();
            float strength = shown * light.away(at, CLEAR);
            Vector3f[] wind = new Vector3f[TAIL];
            for (int k = 0; k < TAIL; k++) {
                wind[k] = place(one, time - (TAIL - 1 - k) * BACK * 10 * 0.45f).add(feet);
            }
            light.ribbon(LightBrush.Light.CUT, wind, k -> 0.05f * k, SwallowArt.SKY, k -> 0.5f * k * strength, true, i);
            SwallowArt.draw(light, at, way, SIZE, Mth.sin(time * FLAPS + i * 1.7f), SwallowArt.SKY, strength, i);
        }
        light.paint();
    }

    @Override
    public Vec3 center() {
        return body.position().add(0, 1, 0);
    }
}
