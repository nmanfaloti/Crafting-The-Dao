package net.ctd.ctdmod.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.mojang.blaze3d.vertex.PoseStack;

import net.ctd.ctdmod.client.skill.DiamondShell;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.world.entity.HumanoidArm;

/** What covers the body also covers the arm that players see with their own eyes. */
@Mixin(PlayerRenderer.class)
abstract class PlayerRendererMixin {
    @Inject(method = "renderHand", at = @At("TAIL"))
    private void ctdmod$cover(PoseStack stack, MultiBufferSource buffers, int light, AbstractClientPlayer player, ModelPart arm, ModelPart sleeve, CallbackInfo ci) {
        boolean right = arm == ((PlayerRenderer) (Object) this).getModel().rightArm;
        DiamondShell.onArm(stack, buffers, player, arm, right ? HumanoidArm.RIGHT : HumanoidArm.LEFT);
    }
}
