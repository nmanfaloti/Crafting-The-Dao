package net.ctd.ctdmod.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import net.ctd.ctdmod.client.vfx.MeditationClient;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Un joueur en méditation a les mains jointes : ce qu'il tient n'est pas affiché. */
@Mixin(ItemInHandLayer.class)
abstract class ItemInHandLayerMixin {

    @Inject(method = "render(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;ILnet/minecraft/world/entity/LivingEntity;FFFFFF)V",
        at = @At("HEAD"), cancellable = true)
    private void ctdmod$mainsVides(PoseStack pile, MultiBufferSource source, int lumiere, LivingEntity entity, float limbSwing, float limbSwingAmount,
                                   float partiel, float age, float lacetTete, float tangageTete, CallbackInfo ci) {
        if (MeditationClient.assise(entity) > .5F) {
            ci.cancel();
        }
    }
}
