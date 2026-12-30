package net.ctd.ctdmod.client.skill;

import org.joml.Matrix4f;
import org.joml.Vector3f;

import net.ctd.ctdmod.client.combat.anim.BodyPose;
import net.ctd.ctdmod.client.combat.anim.CombatAnimator;
import net.ctd.ctdmod.client.combat.anim.SkillFingers;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Where the hands of someone are in the world, in the pose they are seen in. */
final class Hands {
    static final int RIGHT = -1;
    private static final float MODEL_SCALE = 0.9375f;
    private static final float MODEL_TOP = 1.501f;
    private static final Matrix4f MODEL = new Matrix4f().scale(-MODEL_SCALE, -MODEL_SCALE, MODEL_SCALE).translate(0, -MODEL_TOP, 0);
    /** The angle that the hands of the player of this game are seen with, whatever their settings. */
    private static final float OWN_VIEW = 70;
    /** Where a hand is on someone who has no such pose: aside, up and ahead. */
    private static final Vec3 USUAL = new Vec3(0.3, -0.35, 0.55);

    private Hands() {
    }

    private static float half(float angle) {
        return (float) Math.tan(angle / 2 * Mth.DEG_TO_RAD);
    }

    static Vec3 at(LivingEntity body, int side, float partialTick) {
        if (CombatAnimator.isOnlyHands(body)) {
            Vec3 look = body.getViewVector(partialTick);
            Vec3 right = Vec3.directionFromRotation(0, body.getViewYRot(partialTick) + 90);
            Vector3f own = SkillFingers.own();
            float wide = half(Minecraft.getInstance().options.fov().get()) / half(OWN_VIEW);
            return body.getEyePosition(partialTick).add(right.scale(own.x * wide)).add(right.cross(look).scale(own.y * wide)).add(look.scale(-own.z));
        }
        float yaw = Mth.rotLerp(partialTick, body.yBodyRotO, body.yBodyRot);
        BodyPose pose = CombatAnimator.shown(body);
        if (pose != null) {
            boolean slim = body instanceof AbstractClientPlayer player && player.getSkin().model() == PlayerSkin.Model.SLIM;
            Vector3f hand = MODEL.transformPosition(pose.fistAt(side, slim)).rotateY((180 - yaw) * Mth.DEG_TO_RAD);
            return body.getPosition(partialTick).add(hand.x, hand.y, hand.z);
        }
        return body.getEyePosition(partialTick).add(Vec3.directionFromRotation(0, yaw + 90).scale(-side * USUAL.x)).add(0, USUAL.y, 0).add(Vec3.directionFromRotation(0, yaw).scale(USUAL.z));
    }
}
