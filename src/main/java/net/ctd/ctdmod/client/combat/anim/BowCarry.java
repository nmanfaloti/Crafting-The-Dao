package net.ctd.ctdmod.client.combat.anim;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import net.minecraft.client.model.ArmedModel;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;

/** Someone who only carries a bow: low at their left side. The game holds everything in the right hand. */
public final class BowCarry {
    /** How the game raises the arm that holds something, and how much of its swing is left. */
    private static final float RAISED = Mth.PI / 10;
    private static final float SWINGS = 0.5f;
    private static final float CROUCHES = 0.4f;
    /** Where the upper limb goes, in degrees above the way ahead, whatever the arm does. */
    private static final float SLOPE = 24;
    private static final float STEADY = 0.7f;

    private BowCarry() {
    }

    /** Gives the raised arm to the other side. Tells the wrist, in degrees. */
    public static float pose(LivingEntity entity, PlayerModel<?> model) {
        if (model.rightArmPose == HumanoidModel.ArmPose.ITEM && model.attackTime <= 0) {
            float crouch = model.crouching ? CROUCHES : 0;
            float right = model.rightArm.xRot - crouch;
            float left = model.leftArm.xRot - crouch;
            model.rightArm.xRot = (right + RAISED) / SWINGS + crouch;
            model.leftArm.xRot = left * SWINGS - RAISED + crouch;
        }
        return -SLOPE - STEADY * model.leftArm.xRot * Mth.RAD_TO_DEG;
    }

    /** As the game does for what the left hand holds. */
    public static void toLeftHand(Object model, PoseStack pose) {
        ((ArmedModel) model).translateToHand(HumanoidArm.LEFT, pose);
        pose.mulPose(Axis.XP.rotationDegrees(-90));
        pose.mulPose(Axis.YP.rotationDegrees(180));
        pose.translate(-1 / 16f, 0.125f, -0.625f);
    }
}
