package net.ctd.ctdmod.mixin;

import net.ctd.ctdmod.client.formation.SpiritualSight;
import net.ctd.ctdmod.network.SightPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Outlines the entities that a formation shows to the player. */
@Mixin(Minecraft.class)
abstract class MinecraftMixin {

    @Inject(method = "shouldEntityAppearGlowing", at = @At("HEAD"), cancellable = true)
    private void ctdmod$highlight(Entity entity, CallbackInfoReturnable<Boolean> cir) {
        if (SpiritualSight.has(entity, SightPayload.Sight.HIGHLIGHTED)) {
            cir.setReturnValue(true);
        }
    }
}
