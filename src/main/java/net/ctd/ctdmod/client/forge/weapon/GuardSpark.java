package net.ctd.ctdmod.client.forge.weapon;

import org.joml.Matrix4f;
import org.joml.Vector3f;

import net.ctd.ctdmod.client.combat.anim.BodyPose;
import net.ctd.ctdmod.client.combat.anim.CombatAnimator;
import net.ctd.ctdmod.client.combat.anim.FirstPersonFight;
import net.ctd.ctdmod.client.fx.FxBrush;
import net.ctd.ctdmod.client.fx.WorldEffect;
import net.ctd.ctdmod.client.fx.WorldEffects;
import net.minecraft.client.Minecraft;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** The guard of a blade against the mouth of its scabbard: a click, and a spark for the blink of an eye. */
public final class GuardSpark implements WorldEffect {
    private static final int LENGTH = 4;
    /** From the middle of the fist to the guard, in blocks. */
    private static final float GUARD = 0.22f;
    private static final int WARM = 0xFFE2B0;
    private static final int RAYS = 5;

    private final LivingEntity body;
    private final float size;
    private int age;

    public GuardSpark(LivingEntity body, float size) {
        this.body = body;
        this.size = size;
        WorldEffects.sound(center(), SoundEvents.CHAIN_PLACE, 0.7f, 1.9f);
    }

    @Override
    public void tick() {
        age++;
    }

    @Override
    public boolean isOver() {
        return age >= LENGTH || body.isRemoved();
    }

    @Override
    public void render(FxBrush fx, float partialTick) {
        float time = (age + partialTick) / LENGTH;
        Matrix4f frame = new Matrix4f();
        Vector3f at;
        if (CombatAnimator.isOnlyHands(body)) {
            if (FirstPersonFight.seen().isEmpty()) {
                return;
            }
            FirstPersonFight.Seen hand = FirstPersonFight.seen().getFirst();
            at = BladeTrail.eyes().transformPosition(new Vector3f(hand.hand()).fma(GUARD, hand.way()));
            frame.rotate(Minecraft.getInstance().gameRenderer.getMainCamera().rotation());
        } else {
            BodyPose pose = CombatAnimator.shown(body);
            if (pose == null) {
                return;
            }
            at = BladeTrail.body(body, fx.camera(), partialTick).mul(pose.weapon(false)).transformPosition(new Vector3f(0, GUARD, 0));
        }
        LightBrush light = new LightBrush(frame);
        float strength = Math.min(1, 1.5f * (1 - time));
        light.facing(LightBrush.Light.STAR, at, size * (0.6f + 0.4f * time), 0.5f, WARM, strength, 5);
        for (int i = 0; i < RAYS; i++) {
            float angle = 2.4f * i + 0.7f;
            Vector3f way = new Vector3f(Mth.cos(angle), Mth.sin(angle), 0.4f * Mth.sin(3.1f * i));
            Vector3f from = new Vector3f(at).fma(size * 0.5f * time, way);
            light.line(LightBrush.Light.SPARK, from, new Vector3f(from).fma(size * (0.35f + 0.3f * time), way), 0.02f * size, WARM, strength, i);
        }
        light.paint();
    }

    @Override
    public Vec3 center() {
        return body.position().add(0, body.getBbHeight() * 0.5, 0);
    }

    @Override
    public double reach() {
        return 32;
    }
}
