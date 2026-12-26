package net.ctd.ctdmod.client.combat.anim;

import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;

import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/** The second weapon of a pair, that is one item: the game only draws the one of the right hand. */
final class HeldPair {
    /** The middle of the left fist from the place where the game holds things, in pixels. */
    private static final float ASIDE = 1;
    private static final float DOWN = 9;

    private HeldPair() {
    }

    /** Whether the left hand is free to hold it: a torch or a shield takes its place. */
    static boolean isShown(LivingEntity holder) {
        return holder.getOffhandItem().isEmpty() && holder.getMainArm() == HumanoidArm.RIGHT;
    }

    /** @param pose how the body fights, or nothing if it does not */
    static void left(PoseStack stack, MultiBufferSource buffers, int light, LivingEntity holder, ItemStack pair, PlayerModel<?> model, @Nullable BodyPose pose, boolean slim) {
        if (!isShown(holder)) {
            return;
        }
        stack.pushPose();
        if (pose != null) {
            stack.mulPose(pose.weapon(FirstPersonFight.LEFT, slim));
        } else {
            model.leftArm.translateAndRotate(stack);
            stack.translate((slim ? ASIDE / 2 : ASIDE) / 16, DOWN / 16, 0);
            stack.mulPose(BodyPose.carriedLeft(CombatBodyLayer.lean(holder, pair)));
        }
        draw(stack, buffers, light, holder, pair, CombatBodyLayer.fromFist(holder, pair));
        stack.popPose();
    }

    /** One of the two, from the frame of its blade. */
    static void draw(PoseStack stack, MultiBufferSource buffers, int light, LivingEntity holder, ItemStack pair, Matrix4f place) {
        stack.pushPose();
        stack.mulPose(place);
        Minecraft.getInstance().getEntityRenderDispatcher().getItemInHandRenderer().renderItem(holder, pair, ItemDisplayContext.THIRD_PERSON_RIGHT_HAND, false, stack, buffers, light);
        stack.popPose();
    }
}
