package net.ctd.ctdmod.mixin;

import net.ctd.ctdmod.client.formation.SpiritualSight;
import net.ctd.ctdmod.network.SightPayload;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Lets a player see the invisible entities that a formation reveals to them. Only on the client. */
@Mixin(Entity.class)
abstract class EntityMixin {

    @Inject(method = "isInvisibleTo", at = @At("HEAD"), cancellable = true)
    private void ctdmod$reveal(Player player, CallbackInfoReturnable<Boolean> cir) {
        if (SpiritualSight.has((Entity) (Object) this, SightPayload.Sight.REVEALED)) {
            cir.setReturnValue(false);
        }
    }
}
