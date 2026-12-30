package net.ctd.ctdmod.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.ctd.ctdmod.cultivation.flight.RealmFlight;
import net.minecraft.world.entity.player.Player;

/** Cultivators fly at their own speed. The one the game keeps for each player is left alone: it is saved with them, and other mods use it. */
@Mixin(Player.class)
abstract class FlyingSpeedMixin {
    @Inject(method = "getFlyingSpeed", at = @At("RETURN"), cancellable = true)
    private void ctdmod$fly(CallbackInfoReturnable<Float> cir) {
        cir.setReturnValue(RealmFlight.speed((Player) (Object) this, cir.getReturnValueF()));
    }
}
