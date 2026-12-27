package net.ctd.ctdmod.client.forge.weapon;

import org.joml.Matrix4f;
import org.joml.Vector3f;

import net.ctd.ctdmod.client.fx.FxBrush;
import net.ctd.ctdmod.client.fx.WorldEffect;
import net.ctd.ctdmod.client.fx.WorldEffects;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** The air torn open by the claws of a beast much greater than the blade: three curved wounds side by side, black inside, that stay a moment before they close. */
public final class GashShock implements WorldEffect {
    private static final int HEART = 0xFFE3B8;
    /** Ticks: to be drawn, to stay, to close. */
    private static final float DRAWN = 2.5f;
    private static final int STAY = 7;
    private static final float CLOSE = 7;
    private static final int CLAWS = 3;
    private static final int KNOTS = 12;
    /** As shares of its size: between two claws, how wide one is, how much shorter those of the sides are, how far the middle of it is ahead. */
    private static final float APART = 0.34f;
    private static final float WIDE = 0.19f;
    private static final float SHORTER = 0.20f;
    private static final float BULGE = 0.45f;
    private static final float SHAKE = 0.09f;

    private final Vec3 at;
    private final Vector3f way;
    private final Vector3f along;
    private final Vector3f across;
    private final float size;
    private int age;

    /** @param along where the claws go, square to the way @param size half of the length of the longest, in blocks */
    GashShock(Vec3 at, Vector3f way, Vector3f along, float size) {
        this.at = at;
        this.way = way;
        this.along = along;
        this.size = size;
        across = new Vector3f(along).cross(way).normalize();
        WorldEffects.sound(at, SoundEvents.RAVAGER_ATTACK, 0.5f + 0.12f * size, 1.25f - 0.12f * size);
        WorldEffects.sound(at, SoundEvents.TRIDENT_RIPTIDE_1.value(), 0.4f, 0.7f);
    }

    @Override
    public void tick() {
        age++;
    }

    @Override
    public boolean isOver() {
        return age >= DRAWN + STAY + CLOSE;
    }

    @Override
    public void render(FxBrush fx, float partialTick) {
        float time = age + partialTick;
        float drawn = Mth.clamp(time / DRAWN, 0, 1);
        float closed = Mth.clamp((time - DRAWN - STAY) / CLOSE, 0, 1);
        float flash = Math.max(0, 1 - time / (DRAWN + 2));
        Vector3f middle = fx.local(at);
        LightBrush light = new LightBrush(new Matrix4f());
        for (int claw = 0; claw < CLAWS; claw++) {
            int off = claw - CLAWS / 2;
            float half = size * (1 - SHORTER * Math.abs(off));
            // the outer claws start a little later: it is a paw, not a comb
            float own = Mth.clamp(drawn * 1.3f - 0.15f * Math.abs(off), 0.05f, 1);
            Vector3f[] knots = new Vector3f[KNOTS + 1];
            for (int i = 0; i <= KNOTS; i++) {
                float k = own * 2 * i / KNOTS - 1;
                knots[i] = new Vector3f(middle).fma(k * half, along).fma(size * (off * APART * (1 - 0.18f * k) + 0.10f * (1 - k * k)), across).fma(size * BULGE * (1 - k * k), way);
            }
            float wide = size * WIDE * (1 - 0.25f * Math.abs(off)) * (1 - closed);
            light.ribbon(LightBrush.Light.RIFT, knots, along -> wide, RiftShock.EMBER, along -> 1 - closed * closed, true, claw);
            light.ribbon(LightBrush.Light.CUT, knots, along -> 0.5f * wide + 0.02f, HEART, along -> flash, true, claw);
        }
        light.paint();
    }

    @Override
    public float shake(float partialTick) {
        return SHAKE * size * Math.max(0, 1 - (age + partialTick) / 6);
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
