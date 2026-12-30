package net.ctd.ctdmod.client.forge.weapon;

import org.joml.Matrix4f;
import org.joml.Vector3f;

import net.ctd.ctdmod.client.combat.anim.Shock;
import net.ctd.ctdmod.client.fx.FxBrush;
import net.ctd.ctdmod.client.fx.WorldEffect;
import net.ctd.ctdmod.client.fx.WorldEffects;
import net.ctd.ctdmod.client.vfx.GoldenHand;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Hands of light open as a fan behind someone, then leave one after the other and strike before them: right, left, right... */
final class HandsShock implements WorldEffect {
    /** All of the eighteen but the last one, that is struck with both hands. */
    private static final int HANDS = 17;
    /** Ticks to open, to go, and to vanish where they struck. */
    private static final float OPENS = 4;
    private static final float GOES = 3;
    private static final float FADES = 3;
    private static final float BEHIND = 0.55f;
    private static final float HALF = 0.50f;
    private static final float STRUCK = 1.10f;
    /** The fan goes from beside a hip to the other one, over the head, in two rows. */
    private static final float SPREAD = 115 * Mth.DEG_TO_RAD;
    private static final float ROW = 0.55f;
    /** How far from the middle they strike, in blocks. */
    private static final float SCATTER = 0.75f;
    private static final float GOLDEN = 2.4f;
    /** One that passes this near to the eyes fades, in blocks. */
    private static final float CLEAR = 1.3f;
    private static final int TICKS = 20;

    private final LivingEntity body;
    private final Vec3 start;
    private final Shock shock;
    private int age;

    HandsShock(LivingEntity body, Shock shock) {
        this.body = body;
        this.shock = shock;
        start = body.position();
        WorldEffects.sound(start, SoundEvents.BELL_RESONATE, 1.5f, 1.2f);
    }

    /** When this one leaves, in ticks. */
    private float leaves(int hand) {
        return (shock.delay() + hand * shock.beat()) * TICKS;
    }

    @Override
    public void tick() {
        age++;
        for (int i = 0; i < HANDS; i++) {
            if (age == Math.round(leaves(i) + GOES)) {
                WorldEffects.sound(body.position(), SoundEvents.PLAYER_ATTACK_STRONG, 0.7f, 0.9f + 0.04f * i);
                WorldEffects.sound(body.position(), SoundEvents.NOTE_BLOCK_BELL.value(), 0.5f, 0.6f + 0.05f * i);
            }
        }
    }

    @Override
    public boolean isOver() {
        return body.isRemoved() || age >= leaves(HANDS - 1) + GOES + FADES;
    }

    @Override
    public void render(FxBrush fx, float partialTick) {
        float time = age + partialTick;
        float yaw = body.getViewYRot(partialTick) * Mth.DEG_TO_RAD;
        Vector3f way = new Vector3f(-Mth.sin(yaw), 0, Mth.cos(yaw));
        Vector3f aside = new Vector3f(way).cross(0, 1, 0);
        Vector3f middle = fx.local(body.getPosition(partialTick)).add(0, shock.up(), 0);
        float open = Mth.clamp(time / OPENS, 0, 1);
        LightBrush light = new LightBrush(new Matrix4f());
        for (int i = 0; i < HANDS; i++) {
            float gone = (time - leaves(i)) / GOES;
            float fade = Mth.clamp((gone - 1) * GOES / FADES, 0, 1);
            if (fade >= 1) {
                continue;
            }
            // the right ones leave with the right hand: they are laid out from the hips to the top
            int side = i % 2 == 0 ? 1 : -1;
            float angle = side * SPREAD * (1 - (float) i / HANDS) * open;
            float far = shock.size() * (1 - ROW * (i % 4 / 2) * 0.6f) * (0.4f + 0.6f * open);
            Vector3f fingers = new Vector3f(aside).mul(Mth.sin(angle)).add(0, Mth.cos(angle), 0);
            Vector3f place = new Vector3f(middle).fma(-BEHIND, way).fma(far, fingers);
            float go = Mth.clamp(gone, 0, 1);
            go *= go;
            Vector3f target = new Vector3f(middle).fma(shock.far(), way).fma(SCATTER * Mth.cos(i * GOLDEN), aside).add(0, SCATTER * Mth.sin(i * GOLDEN) - 0.2f, 0);
            place.lerp(target, go);
            fingers.lerp(new Vector3f(0, 1, 0), go).normalize();
            float shown = open * (1 - fade) * Math.min(1, place.length() / CLEAR);
            GoldenHand.paint(fx, place, way, fingers, Mth.lerp(go, HALF, STRUCK), side > 0, PalmShock.GOLD, shown);
            light.facing(LightBrush.Light.STAR, place, 0.9f * (1 - Math.abs(2 * Mth.clamp(gone - 0.5f, 0, 1) - 1)), 0, PalmShock.BRIGHT, shown, i);
        }
        light.paint();
    }

    @Override
    public Vec3 center() {
        return start;
    }

    @Override
    public double reach() {
        return 48;
    }
}
