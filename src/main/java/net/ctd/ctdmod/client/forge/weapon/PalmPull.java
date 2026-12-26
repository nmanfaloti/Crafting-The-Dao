package net.ctd.ctdmod.client.forge.weapon;

import org.joml.Matrix4f;
import org.joml.Vector3f;

import net.ctd.ctdmod.client.fx.FxBrush;
import net.ctd.ctdmod.client.fx.WorldEffect;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/** A white line draws what a palm swallows to the middle of its disc. */
public final class PalmPull implements WorldEffect {
    private static final float LENGTH = 4;
    private static final float THIN = 0.03f;
    private static final int WHITE = 0xEEF4FF;
    private static final double AHEAD = 0.75;
    private static final double BELOW = 0.45;
    /** How far it comes from, in blocks. */
    private static final double FROM = 1.6;
    /** Light nearer than this to the eyes fades, in blocks. */
    private static final float CLEAR = 1.6f;

    private final Entity caster;
    private final Vec3 from;
    private int age;

    /** @param way where it was flying */
    public PalmPull(Entity caster, Vec3 way) {
        this.caster = caster;
        from = middle(1).subtract(way.normalize().scale(FROM));
    }

    private Vec3 middle(float partialTick) {
        return caster.getEyePosition(partialTick).add(caster.getViewVector(partialTick).scale(AHEAD)).subtract(0, BELOW, 0);
    }

    @Override
    public void tick() {
        age++;
    }

    @Override
    public boolean isOver() {
        return age >= LENGTH || caster.isRemoved();
    }

    @Override
    public void render(FxBrush fx, float partialTick) {
        float gone = Math.min(1, (age + partialTick) / LENGTH);
        Vector3f to = fx.local(middle(partialTick));
        // its far end comes in too
        Vector3f start = fx.local(from).lerp(to, gone);
        LightBrush light = new LightBrush(new Matrix4f());
        Vector3f[] points = {start, new Vector3f(start).lerp(to, 0.5f), to};
        light.ribbon(LightBrush.Light.CUT, points, along -> THIN, WHITE, along -> (1 - gone) * light.away(points[Math.round(along * 2)], CLEAR), true, 0);
        light.paint();
    }

    @Override
    public Vec3 center() {
        return from;
    }

    @Override
    public double reach() {
        return 64;
    }
}
