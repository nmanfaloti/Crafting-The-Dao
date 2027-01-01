package net.ctd.ctdmod.mixin;

import com.mojang.blaze3d.vertex.PoseStack;

import net.ctd.ctdmod.client.sect.WornOutfit;
import net.minecraft.client.model.Model;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Lets outfits be drawn together, at the end: the game asks for a buffer for each piece of armour, which sends at once the body it is on. */
@Mixin(HumanoidArmorLayer.class)
abstract class OutfitLayerMixin {
    @Inject(method = "renderModel(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;ILnet/minecraft/client/model/Model;ILnet/minecraft/resources/ResourceLocation;)V", at = @At("HEAD"), cancellable = true)
    private void ctdmod$drawTogether(PoseStack stack, MultiBufferSource buffers, int light, Model model, int color, ResourceLocation texture, CallbackInfo info) {
        if (WornOutfit.draw(model, stack, buffers, light, OverlayTexture.NO_OVERLAY, color)) {
            info.cancel();
        }
    }
}
