package net.ctd.ctdmod.mixin;

import net.ctd.ctdmod.client.vfx.PerceeClient;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Retire l'ombre d'un joueur caché ou affiché ailleurs par une transition de royaume. */
@Mixin(LivingEntityRenderer.class)
abstract class LivingEntityRendererMixin {

    @Inject(method = "getShadowRadius(Lnet/minecraft/world/entity/LivingEntity;)F", at = @At("HEAD"), cancellable = true)
    private void ctdmod$ombre(LivingEntity entity, CallbackInfoReturnable<Float> cir) {
        if (PerceeClient.sansOmbre(entity)) {
            cir.setReturnValue(0F);
        }
    }
}
