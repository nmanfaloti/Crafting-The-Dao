package net.ctd.ctdmod.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import net.ctd.ctdmod.client.combat.anim.BodyPose;
import net.ctd.ctdmod.client.combat.anim.CombatAnimator;
import net.ctd.ctdmod.client.combat.anim.BowCarry;
import net.ctd.ctdmod.client.combat.anim.CombatBodyLayer;
import net.ctd.ctdmod.client.forge.weapon.Scabbard;
import net.ctd.ctdmod.client.forge.weapon.ThrownWeapon;
import net.ctd.ctdmod.client.forge.weapon.WeaponHold;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.ctd.ctdmod.client.vfx.MeditationClient;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Un joueur en méditation a les mains jointes : ce qu'il tient n'est pas affiché. Un joueur qui combat le tient à sa façon. */
@Mixin(ItemInHandLayer.class)
abstract class ItemInHandLayerMixin {

    @Shadow
    @Final
    private ItemInHandRenderer itemInHandRenderer;

    @Inject(method = "render(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;ILnet/minecraft/world/entity/LivingEntity;FFFFFF)V",
        at = @At("HEAD"), cancellable = true)
    private void ctdmod$mainsVides(PoseStack pile, MultiBufferSource source, int lumiere, LivingEntity entity, float limbSwing, float limbSwingAmount,
                                   float partiel, float age, float lacetTete, float tangageTete, CallbackInfo ci) {
        if (MeditationClient.assise(entity) > .5F) {
            ci.cancel();
        }
    }

    /** Who fights turns their wrist: what they hold is not simply at the end of a straight arm. */
    @Inject(method = "renderArmWithItem", at = @At("HEAD"), cancellable = true)
    private void ctdmod$holdInFight(LivingEntity entity, ItemStack stack, ItemDisplayContext context, HumanoidArm arm, PoseStack pose,
                                    MultiBufferSource buffers, int light, CallbackInfo ci) {
        BodyPose body = stack.isEmpty() ? null : CombatAnimator.shown(entity);
        if (body != null) {
            pose.pushPose();
            CombatBodyLayer.hold(pose, entity, body, arm, stack);
            if (arm != entity.getMainArm() || !ThrownWeapon.isAway(entity)) {
                Scabbard.holding(stack, body.sheath(), () -> itemInHandRenderer.renderItem(entity, stack, context, arm == HumanoidArm.LEFT, pose, buffers, light));
            }
            pose.popPose();
            ci.cancel();
        } else if (arm == HumanoidArm.RIGHT && WeaponHold.isBow(stack) && stack == entity.getMainHandItem()) {
            pose.pushPose();
            BowCarry.toLeftHand(((RenderLayer<?, ?>) (Object) this).getParentModel(), pose);
            itemInHandRenderer.renderItem(entity, stack, context, false, pose, buffers, light);
            pose.popPose();
            ci.cancel();
        }
    }
}
