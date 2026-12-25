package net.ctd.ctdmod.client.forge.weapon;

import org.joml.Matrix4f;
import org.joml.Vector3f;

import net.ctd.ctdmod.client.ClientConfig;
import net.ctd.ctdmod.client.fx.FxBrush;
import net.ctd.ctdmod.client.fx.WorldEffect;
import net.ctd.ctdmod.client.fx.WorldEffects;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

/**
 * Two blades that meet as they should: a clear star of eight thin rays, four long and four short, that opens at once and is gone. Neither the
 * cross nor the ring of a {@link SignalGlint}, nor the gash of a {@link SlashMark}.
 */
public final class DeflectFlash implements WorldEffect {
    /** Ticks. */
    private static final int LENGTH = 5;
    private static final int RAYS = 8;
    private static final float LONG = 0.62f;
    private static final float SHORT = 0.3f;
    private static final float WIDE = 0.07f;
    /** Never more than this, for each block that parts it from the eyes: it must not hide the next blow. */
    private static final float SEEN = 0.3f;
    private static final float LEAN = 0.5f;
    /** Brought this near to the eyes, in blocks, as a share of the way at most: before the body of who deflects, seen from behind. */
    private static final float BEFORE = 1.1f;
    private static final float NEAREST = 0.35f;

    private final Vec3 at;
    private final int color = ClientConfig.rgb(ClientConfig.DEFLECTED_COLOR);
    private final float lean = (RandomSource.create().nextFloat() * 2 - 1) * LEAN;
    private int age;

    private DeflectFlash(Vec3 at) {
        this.at = at;
    }

    public static void show(Vec3 at) {
        if (ClientConfig.DEFLECT_FLASH.get()) {
            WorldEffects.add(new DeflectFlash(at));
        }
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
        Vector3f middle = at.subtract(fx.camera()).toVector3f();
        float far = middle.length();
        if (far < 0.1f) {
            return;
        }
        // someone else's eyes, or one's own from behind
        if (far > 2) {
            middle.mul(1 - Math.min(NEAREST, BEFORE / far));
            far = middle.length();
        }
        float time = Math.min(1, (age + partialTick) / LENGTH);
        float open = 1 - (1 - time) * (1 - time) * (1 - time);
        float strength = 1 - time * time;
        float size = Math.min(LONG, SEEN * far) / LONG;
        Vector3f right = new Vector3f(middle).negate().cross(new Vector3f(0, 1, 0)).normalize();
        Vector3f up = new Vector3f(right).cross(middle).normalize();
        LightBrush light = new LightBrush(new Matrix4f());
        for (int i = 0; i < RAYS; i++) {
            float angle = lean + Mth.TWO_PI * i / RAYS;
            Vector3f way = new Vector3f(right).mul(Mth.cos(angle)).fma(Mth.sin(angle), up);
            float reach = (i % 2 == 0 ? LONG : SHORT) * size * (0.45f + 0.55f * open);
            // the rays leave the middle: they are flung, not drawn
            Vector3f from = new Vector3f(middle).fma(reach * 0.75f * time, way);
            light.line(LightBrush.Light.CUT, from, new Vector3f(middle).fma(reach, way), WIDE * size * (1 - 0.7f * time), color, strength, i);
        }
        light.facing(LightBrush.Light.STAR, middle, SHORT * size * (1 - 0.5f * time), lean, color, strength, 7);
        light.paint();
    }

    @Override
    public Vec3 center() {
        return at;
    }

    @Override
    public double reach() {
        return 32;
    }
}
