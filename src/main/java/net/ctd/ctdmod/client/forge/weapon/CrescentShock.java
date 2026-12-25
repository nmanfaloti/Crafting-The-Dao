package net.ctd.ctdmod.client.forge.weapon;

import org.joml.Matrix4f;
import org.joml.Vector3f;

import net.ctd.ctdmod.client.fx.FxBrush;
import net.ctd.ctdmod.client.fx.WorldEffect;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** The cut of a great blow, much wider than its blade: an arc that is drawn at once around who strikes, then goes on ahead and fades. */
public final class CrescentShock implements WorldEffect {
    /** Ticks. */
    private static final int LENGTH = 9;
    /** Share of the time it takes to be drawn. */
    private static final float DRAWN = 0.35f;
    private static final float INNER = 0.5f;
    /** Painted one over the other: the light of a single one is too thin in full day. */
    private static final int LAYERS = 2;
    /** How far it goes on, and how much it grows meanwhile, as shares of its size. */
    private static final float GO = 0.7f;
    private static final float GROW = 0.25f;
    private static final float SHAKE = 0.18f;
    private static final float SHAKEN = 4;
    /** From here on an arc is a ring: it opens where it is instead of going ahead. */
    private static final float RING = Mth.TWO_PI * 0.9f;

    private final Vec3 at;
    private final Vector3f way;
    private final Vector3f aside;
    private final float size;
    private final float arc;
    private final int rgb;
    private int age;

    /**
     * @param way   where it goes, of length 1
     * @param aside to which side its head is drawn, square to the way
     * @param arc   in radians
     */
    public CrescentShock(Vec3 at, Vector3f way, Vector3f aside, float size, float arc, int rgb) {
        this.at = at;
        this.way = way;
        this.aside = aside;
        this.size = size;
        this.arc = arc;
        this.rgb = rgb;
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
        float time = Math.min(1, (age + partialTick) / LENGTH);
        float drawn = Math.min(1, time / DRAWN);
        float gone = Mth.clamp((time - DRAWN * 0.6f) / (1 - DRAWN * 0.6f), 0, 1);
        float eased = 1 - (1 - gone) * (1 - gone);
        float outer = size * (1 + GROW * eased);
        Vector3f middle = fx.local(at);
        if (arc < RING) {
            middle.fma(size * GO * eased, way);
        }
        LightBrush light = new LightBrush(new Matrix4f());
        for (int i = 0; i < LAYERS; i++) {
            light.sweep(middle, way, aside, outer * Mth.lerp(eased, INNER, 0.8f), outer, -arc / 2, arc * (drawn - 0.5f), rgb, 1 - gone * gone, i);
        }
        light.paint();
    }

    @Override
    public float shake(float partialTick) {
        return SHAKE * Math.max(0, 1 - (age + partialTick) / SHAKEN);
    }

    @Override
    public Vec3 center() {
        return at;
    }

    @Override
    public double reach() {
        return 40;
    }
}
