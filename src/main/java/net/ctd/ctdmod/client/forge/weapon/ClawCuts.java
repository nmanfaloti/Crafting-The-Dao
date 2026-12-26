package net.ctd.ctdmod.client.forge.weapon;

import java.util.List;

import org.joml.Matrix4f;
import org.joml.Vector3f;

import net.ctd.ctdmod.client.fx.FxBrush;
import net.ctd.ctdmod.client.fx.WorldEffect;
import net.ctd.ctdmod.client.fx.WorldEffects;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Cuts that open on someone at the same instant: each is three lines side by side, as a claw leaves. */
public final class ClawCuts implements WorldEffect {
    private static final int WHITE = 0xFFFFFF;
    /** Ticks. */
    private static final int LENGTH = 11;
    private static final float OPEN = 2;
    private static final int LINES = 3;
    /** Between two lines, in blocks, and how much shorter those of the sides are. */
    private static final float APART = 0.17f;
    private static final float SHORTER = 0.24f;
    private static final float WIDE = 0.05f;
    /** Where they are on a body, as a share of its height, and how far they pass from each other. */
    private static final float MIDDLE = 0.6f;
    private static final float ASTRAY = 0.12f;
    /** How steep the two cuts of blades torn out are. */
    private static final float STEEP = 0.55f;
    private static final float SHAKE = 0.12f;
    private static final float SHAKEN = 7;

    private final Vec3 at;
    private final List<Vector3f> ways;
    private final float size;
    private final int rgb;
    private int age;

    /** @param ways where each cut goes, in the world */
    ClawCuts(Entity target, List<Vector3f> ways, float size, int rgb) {
        at = target.position().add(0, target.getBbHeight() * MIDDLE, 0);
        this.ways = ways;
        this.size = size;
        this.rgb = rgb;
        WorldEffects.sound(at, SoundEvents.TRIDENT_HIT, 0.5f + 0.08f * ways.size(), 1.5f);
        WorldEffects.sound(at, SoundEvents.PLAYER_ATTACK_CRIT, 0.9f, 0.8f);
    }

    /** Both blades go out, one at each side of who holds them. */
    public static void tear(Level level, int target, int striker, float size) {
        Entity torn = level.getEntity(target);
        if (torn != null && level.getEntity(striker) instanceof LivingEntity body) {
            float yaw = body.getYHeadRot() * Mth.DEG_TO_RAD;
            Vector3f right = new Vector3f(-Mth.cos(yaw), 0, -Mth.sin(yaw));
            Vector3f left = new Vector3f(right).negate();
            WorldEffects.add(new ClawCuts(torn, List.of(right.add(0, STEEP, 0).normalize(), left.add(0, STEEP, 0).normalize()), size, BladeTrail.light(body)));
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
        float time = age + partialTick;
        Vector3f middle = fx.local(at);
        if (middle.lengthSquared() < 0.05f) {
            return;
        }
        // nearer than the body they are on
        middle.mul(1 - Math.min(0.4f, 0.45f / middle.length()));
        Vector3f back = new Vector3f(middle).negate().normalize();
        float open = 1 - Mth.square(1 - Math.min(1, time / OPEN));
        float left = Mth.square(1 - Math.min(1, time / LENGTH));
        LightBrush light = new LightBrush(new Matrix4f());
        for (int i = 0; i < ways.size(); i++) {
            Vector3f way = ways.get(i);
            Vector3f side = new Vector3f(way).cross(back);
            if (side.lengthSquared() < 1e-3f) {
                continue;                                                               // straight to the eyes
            }
            side.normalize();
            Vector3f through = new Vector3f(middle).fma(ASTRAY * size * (i % 3 - 1), side);
            for (int line = 0; line < LINES; line++) {
                int off = line - LINES / 2;
                float half = size * (1 - SHORTER * Math.abs(off));
                Vector3f from = new Vector3f(through).fma(off * APART * size, side).fma(-half, way);
                Vector3f to = new Vector3f(from).fma(2 * half * open, way);
                float wide = WIDE * size * (0.25f + 0.75f * left);
                light.line(LightBrush.Light.CUT, from, to, 2.2f * wide, rgb, 0.55f * left, 7 * i + line);
                light.line(LightBrush.Light.CUT, from, to, wide, WHITE, left, 7 * i + line);
            }
        }
        light.paint();
    }

    @Override
    public float shake(float partialTick) {
        return SHAKE * Math.min(5, ways.size()) * Math.max(0, 1 - (age + partialTick) / SHAKEN);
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
