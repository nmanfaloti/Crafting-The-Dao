package net.ctd.ctdmod.client.forge.weapon;

import java.util.HashMap;
import java.util.Map;

import org.joml.Matrix4f;
import org.joml.Vector3f;

import net.ctd.ctdmod.client.fx.FxBrush;
import net.ctd.ctdmod.client.fx.WorldEffect;
import net.ctd.ctdmod.client.fx.WorldEffects;
import net.ctd.ctdmod.network.SealedCutPayload;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** The cuts that wait on someone: hairs of light across their body, one more for each. When they open, each is a blade of light far wider than them, and water flies. */
public final class SealedCutLines implements WorldEffect {
    private static final int WHITE = 0xFFFFFF;
    private static final int DEEP = 0x2E6BE8;
    private static final int PALE = 0xA9CBFF;
    /** Ticks that they take to open, all of them. */
    private static final float OPENS = 9;
    /** Half of the length of a hair, for one of the height of the body, and of what it becomes, in blocks. */
    private static final float HAIR = 0.42f;
    private static final float WIDE = 2.6f;
    private static final float BREAST = 0.58f;
    private static final float SHAKE = 0.10f;

    /** Those on each, by who left them. */
    private static final Map<Long, SealedCutLines> WAITING = new HashMap<>();

    private final Entity target;
    private int count;
    private int left;
    private int age;
    private int opened = -1;

    private SealedCutLines(Entity target) {
        this.target = target;
    }

    public static void tell(Level level, SealedCutPayload told) {
        long key = (long) told.author() << 32 | told.target() & 0xFFFFFFFFL;
        Entity target = level.getEntity(told.target());
        SealedCutLines lines = WAITING.get(key);
        if (target == null) {
            WAITING.remove(key);
            return;
        }
        if (lines == null || lines.isOver() || lines.target != target) {
            lines = new SealedCutLines(target);
            WAITING.put(key, lines);
            WorldEffects.add(lines);
        }
        lines.count = told.count();
        lines.left = told.left();
        if (told.left() > 0) {
            WorldEffects.sound(target.position(), SoundEvents.AMETHYST_BLOCK_RESONATE, 0.7f, 1.6f + 0.05f * told.count());
        } else {
            lines.opened = lines.age;
            WAITING.remove(key);
            WorldEffects.sound(target.position(), SoundEvents.AMETHYST_CLUSTER_BREAK, 1.4f, 1.3f);
            WorldEffects.sound(target.position(), SoundEvents.PLAYER_ATTACK_CRIT, 1.2f, 0.7f);
            WorldEffects.sound(target.position(), SoundEvents.PLAYER_SPLASH, 0.8f, 1.5f);
        }
    }

    @Override
    public void tick() {
        age++;
        left--;
    }

    @Override
    public boolean isOver() {
        return target.isRemoved() && opened < 0 || (opened >= 0 ? age - opened > OPENS : left < -OPENS);
    }

    @Override
    public void render(FxBrush fx, float partialTick) {
        float time = age + partialTick;
        Vector3f heart = fx.local(target.getPosition(partialTick).add(0, target.getBbHeight() * BREAST, 0));
        Vector3f toEye = new Vector3f(heart).negate();
        if (toEye.lengthSquared() < 1e-4f) {
            return;
        }
        toEye.normalize();
        Vector3f right = new Vector3f(toEye).cross(0, 1, 0).normalize();
        Vector3f above = new Vector3f(right).cross(toEye);
        heart.fma(target.getBbWidth() / 2 + 0.1f, toEye);
        LightBrush light = new LightBrush(new Matrix4f());
        for (int i = 0; i < count; i++) {
            float turn = i * 2.4f + 0.5f;
            Vector3f along = new Vector3f(right).mul(Mth.cos(turn)).fma(Mth.sin(turn), above);
            Vector3f at = new Vector3f(heart).fma(0.16f * Mth.sin(i * 4.1f) * target.getBbHeight(), above);
            if (opened < 0) {
                float half = HAIR * target.getBbHeight() * Mth.clamp((time + 1) / 3, 0, 1);
                float beats = 0.7f + 0.3f * Mth.sin(time * 0.4f + i);
                line(light, at, along, half, 0.035f, WHITE, beats, i);
                line(light, at, along, half, 0.12f, PALE, 0.4f * beats, i);
            } else {
                float since = time - opened - 0.5f * i;
                float shown = since < 0 ? 0 : Mth.clamp(1 - since / (OPENS - 4), 0, 1);
                float half = WIDE * (0.5f + 0.5f * Mth.clamp(since / 2, 0, 1));
                line(light, at, along, half, 0.42f * shown + 0.05f, DEEP, shown, i);
                line(light, at, along, half, 0.12f, WHITE, shown, i);
            }
        }
        if (opened >= 0) {
            float gone = Mth.clamp((time - opened) / OPENS, 0, 1);
            light.facing(LightBrush.Light.SHOCK, heart, 0.5f + 0.35f * count * gone, 0, PALE, 1 - gone, 3);
            light.facing(LightBrush.Light.STAR, heart, 1.2f, 0, WHITE, Math.max(0, 1 - 3 * gone), 4);
        }
        light.paint();
    }

    private static void line(LightBrush light, Vector3f at, Vector3f along, float half, float wide, int rgb, float shown, int seed) {
        light.line(LightBrush.Light.CUT, new Vector3f(at).fma(-half, along), new Vector3f(at).fma(half, along), wide, rgb, shown, seed);
    }

    @Override
    public float shake(float partialTick) {
        return opened < 0 ? 0 : SHAKE * Math.min(4, count) * Math.max(0, 1 - (age - opened + partialTick) / 5);
    }

    @Override
    public Vec3 center() {
        return target.position();
    }

    @Override
    public double reach() {
        return 48;
    }
}
