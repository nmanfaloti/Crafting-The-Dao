package net.ctd.ctdmod.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.mojang.blaze3d.vertex.PoseStack;

import net.ctd.ctdmod.combat.foe.WanderingCultivator;
import net.ctd.ctdmod.village.murim.furniture.Seat;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.world.entity.LivingEntity;

/** A cultivator who sits or sleeps has put their weapon away. */
@Mixin(ItemInHandLayer.class)
abstract class RestingHandMixin {
    @Inject(method = "render(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;ILnet/minecraft/world/entity/LivingEntity;FFFFFF)V", at = @At("HEAD"), cancellable = true)
    private void ctdmod$putAway(PoseStack stack, MultiBufferSource buffers, int light, LivingEntity one, float swing, float swingAmount, float partialTick, float age, float yaw, float pitch, CallbackInfo done) {
        if (one instanceof WanderingCultivator && (one.isSleeping() || one.getVehicle() instanceof Seat)) {
            done.cancel();
        }
    }
}
