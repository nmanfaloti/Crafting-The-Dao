package net.ctd.ctdmod.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.ctd.ctdmod.client.skill.TaijiDiscs;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.world.entity.Entity;

/** What a palm swallowed is drawn on its disc, and not in the world. */
@Mixin(EntityRenderDispatcher.class)
abstract class HeldProjectileMixin {
    @Inject(method = "shouldRender", at = @At("HEAD"), cancellable = true)
    private void ctdmod$hideHeld(Entity entity, Frustum frustum, double x, double y, double z, CallbackInfoReturnable<Boolean> cir) {
        if (TaijiDiscs.holds(entity)) {
            cir.setReturnValue(false);
        }
    }
}
