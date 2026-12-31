package net.ctd.ctdmod.client.forge.weapon;

import net.ctd.ctdmod.client.combat.anim.Shock;
import net.ctd.ctdmod.client.fx.FxBrush;
import net.ctd.ctdmod.client.fx.WorldEffect;
import net.ctd.ctdmod.client.fx.WorldEffects;
import net.ctd.ctdmod.combat.feat.PalmFeat;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** A spear of light goes on where the point of a spear stops: one straight line, and the air it opens. It may wait beside the body before it leaves. */
final class PikeShock implements WorldEffect {
    static final int CRIMSON = 0xF0322E;
    static final int PALE = 0xFFD9CC;
    /** Ticks to get there, and to vanish. */
    static final int GLOWS = 0xFF8A66;
    /** The bright crescent in the red one, as a share of it. */
    static final float WITHIN = 0.86f;
    private static final float GOES = PalmFeat.GOES;
    private static final float FADES = 7;
    /** Ticks for one that waits to be drawn in the air. */
    private static final float DRAWN = 3;
    private static final float TICKS = 20;
    /** Half of its length and of its width, for a size of 1, in blocks. */
    private static final float LONG = 1.5f;
    private static final float WIDE = 0.34f;
    private static final float LINE = 0.17f;
    private static final int RINGS = 3;
    private static final float RING = 1.15f;
    private static final float OPENS = 6;
    private static final float CLEAR = 1.4f;
    private static final float SHAKE = 0.14f;
    private static final float BREATHES = 0.05f;

    private final LivingEntity body;
    private final Vector3f way;
    private final Vector3f aside;
    private final Vector3f up;
    private final float size;
    private final float far;
    private final float waits;
    /** From the feet of the body to its middle. */
    private final Vec3 shift;
    private Vec3 from;
    private int age;

    /** @param way straight ahead of the body, of length 1 */
    PikeShock(LivingEntity body, Vector3f way, Shock shock) {
        this.body = body;
        this.way = way;
        size = shock.size();
        far = shock.far();
        waits = shock.delay() * TICKS;
        aside = new Vector3f(way).cross(0, 1, 0).normalize();
        up = new Vector3f(aside).cross(way);
        shift = new Vec3(new Vector3f(way).mul(shock.ahead()).fma(shock.roll(), aside).add(0, shock.up(), 0));
        from = body.position().add(shift);
        if (waits > 0) {
            WorldEffects.sound(from, SoundEvents.AMETHYST_BLOCK_CHIME, 0.7f, 1.2f + 0.1f * shock.roll());
        } else {
            leaves();
        }
    }

    private void leaves() {
        WorldEffects.sound(from, SoundEvents.TRIDENT_THROW.value(), 0.5f + 0.5f * size, 1.25f - 0.2f * size);
    }

    @Override
    public void tick() {
        age++;
        if (age <= waits) {
            from = body.position().add(shift);
            if (age + 1 > waits) {
                leaves();
            }
        }
    }

    @Override
    public boolean isOver() {
        return age >= waits + GOES + FADES;
    }

    @Override
    public void render(FxBrush fx, float partialTick) {
        float time = age + partialTick;
        LightBrush light = new LightBrush(new Matrix4f());
        if (time < waits) {
            float shown = Math.min(1, time / DRAWN);
            Vector3f middle = fx.local(body.getPosition(partialTick).add(shift)).add(0, BREATHES * Mth.sin(0.6f * time), 0);
            spear(light, middle, shown * shown, shown);
            light.facing(LightBrush.Light.STAR, new Vector3f(middle).fma(LONG * size * 0.8f, way), 0.5f * size * (1 - shown), 0, PALE, 1 - shown, 1);
        } else {
            flies(light, fx.local(from), time - waits);
        }
        light.paint();
    }

    private void flies(LightBrush light, Vector3f start, float time) {
        float left = 1 - Mth.clamp(time / GOES, 0, 1);
        float gone = Mth.clamp((time - GOES) / FADES, 0, 1);
        float went = far * (1 - left * left);
        Vector3f middle = new Vector3f(start).fma(went + far * 0.08f * gone, way);
        // the line stays when the spear is gone, and closes from where it left
        Vector3f tail = new Vector3f(start).fma(went * gone * gone, way);
        Vector3f tip = new Vector3f(middle).fma(LONG * size, way);
        float stays = 1 - gone * gone;
        light.line(LightBrush.Light.CUT, tail, tip, LINE * 2.4f * size * (1 - 0.6f * gone), CRIMSON, 0.75f * stays, 2);
        light.line(LightBrush.Light.CUT, tail, tip, LINE * size * (1 - gone), PALE, stays, 3);
        spear(light, middle, 1, 1 - gone);
        for (int i = 0; i < RINGS; i++) {
            float place = (i + 0.6f) / RINGS;
            float own = (time - GOES * (1 - Mth.sqrt(1 - place))) / OPENS;
            if (own > 0 && own < 1) {
                float half = RING * size * (1.15f - 0.25f * i) * (1 - (1 - own) * (1 - own) * (1 - own));
                Vector3f at = new Vector3f(start).fma(far * place, way);
                light.quad(LightBrush.Light.SHOCK, at, new Vector3f(aside).mul(half), new Vector3f(up).mul(half), i == 0 ? GLOWS : CRIMSON, (1 - own) * light.away(at, CLEAR), i);
            }
        }
    }

    private void spear(LightBrush light, Vector3f middle, float whole, float shown) {
        Vector3f half = new Vector3f(way).mul(LONG * size * whole);
        light.line(LightBrush.Light.SPEAR, new Vector3f(middle).sub(half), new Vector3f(middle).add(half), WIDE * size, CRIMSON, shown, 0);
    }

    @Override
    public float shake(float partialTick) {
        float time = age + partialTick - waits;
        return time < 0 ? 0 : SHAKE * size * Math.max(0, 1 - time / GOES);
    }

    @Override
    public Vec3 center() {
        return from;
    }

    @Override
    public double reach() {
        return 48;
    }
}
