package net.ctd.ctdmod.client.forge.weapon;

import org.joml.Matrix4f;
import org.joml.Vector3f;

import net.ctd.ctdmod.client.combat.anim.CombatAnimator;
import net.ctd.ctdmod.client.fx.FxBrush;
import net.ctd.ctdmod.client.fx.WorldEffect;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * A huge pale moon that hangs behind someone who waits, from wherever they are seen; through their own eyes, it hangs before them. It is there as long as
 * they make the movement it was born with. Cut, its halves slide off each other and it goes out.
 */
public final class StillMoon implements WorldEffect {
    private static final int PALE = 0xDCE8FF;
    /** Ticks to come and to go. */
    private static final float RISES = 5;
    private static final float SETS = 6;
    private static final int FALLS = 24;
    /** From the body, as shares of its size. */
    private static final float BEHIND = 1.9f;
    private static final float HIGH = 0.72f;
    /** The way it is cut, in radians, and how far its halves go. */
    private static final float SLANT = 0.55f;
    private static final float SLIDE = 0.42f;
    private static final float APART = 0.10f;
    private static final float SHOWN = 0.85f;

    private final LivingEntity body;
    private final float size;
    private final String movement;
    private final boolean cut;
    private int age;
    /** When it started to go out, or -1. */
    private int over = -1;

    public StillMoon(LivingEntity body, float size, boolean cut) {
        this.body = body;
        this.size = size;
        this.cut = cut;
        movement = CombatAnimator.making(body);
    }

    @Override
    public void tick() {
        age++;
        if (over < 0 && !cut && !movement.equals(CombatAnimator.making(body))) {
            over = age;
        }
    }

    @Override
    public boolean isOver() {
        return body.isRemoved() || cut && age >= FALLS || over >= 0 && age - over >= SETS;
    }

    /** From the body towards the side where the moon is, flat. */
    private Vector3f away(float partialTick) {
        if (CombatAnimator.isOnlyHands(body)) {
            float yaw = body.getViewYRot(partialTick) * Mth.DEG_TO_RAD;
            return new Vector3f(-Mth.sin(yaw), 0, Mth.cos(yaw));
        }
        Vec3 from = body.getPosition(partialTick).subtract(Minecraft.getInstance().gameRenderer.getMainCamera().getPosition());
        Vector3f way = new Vector3f((float) from.x, 0, (float) from.z);
        return way.lengthSquared() < 1e-4f ? way.set(0, 0, 1) : way.normalize();
    }

    @Override
    public void render(FxBrush fx, float partialTick) {
        float time = age + partialTick;
        float strength = SHOWN * (cut ? 1 - Mth.square(Math.min(1, time / FALLS)) : (float) Mth.smoothstep(Math.min(1, time / RISES)));
        if (over >= 0) {
            strength *= Math.max(0, 1 - (time - over) / SETS);
        }
        Vector3f at = fx.local(body.getPosition(partialTick)).fma(BEHIND * size, away(partialTick)).add(0, HIGH * size, 0);
        Vector3f back = new Vector3f(at).normalize();
        Vector3f right = new Vector3f(back).cross(0, 1, 0).normalize();
        Vector3f up = new Vector3f(right).cross(back);
        Vector3f along = new Vector3f(right).mul(Mth.cos(SLANT)).fma(Mth.sin(SLANT), up);
        Vector3f across = new Vector3f(right).mul(-Mth.sin(SLANT)).fma(Mth.cos(SLANT), up);
        float gone = cut ? 1 - Mth.square(1 - Math.min(1, time / FALLS)) : 0;
        LightBrush light = new LightBrush(new Matrix4f());
        for (int half = 0; half < 2; half++) {
            float side = 1 - 2 * half;
            Vector3f middle = new Vector3f(at).fma(side * SLIDE * size * gone, along).fma(side * APART * size * gone, across);
            light.quad(LightBrush.Light.HALF_MOON, middle, new Vector3f(along).mul(side * size), new Vector3f(across).mul(side * size), PALE, strength, half * 2 + (cut ? 1 : 0));
        }
        if (cut) {
            Vector3f reach = new Vector3f(along).mul(1.5f * size);
            light.line(LightBrush.Light.CUT, new Vector3f(at).sub(reach), new Vector3f(at).add(reach), 0.05f * size, 0xFFFFFF, Math.max(0, 1 - time / 9), 5);
        }
        light.paint();
    }

    @Override
    public Vec3 center() {
        return body.position().add(0, 1, 0);
    }

    @Override
    public double reach() {
        return 64;
    }
}
