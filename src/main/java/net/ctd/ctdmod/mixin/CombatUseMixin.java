package net.ctd.ctdmod.mixin;

import net.ctd.ctdmod.client.combat.CombatControls;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Guards with the weapon in hand, once nothing that the player looks at has reacted to the click. */
@Mixin(MultiPlayerGameMode.class)
abstract class CombatUseMixin {
    @Inject(method = "useItem", at = @At("HEAD"), cancellable = true)
    private void ctdmod$guard(Player player, InteractionHand hand, CallbackInfoReturnable<InteractionResult> cir) {
        if (hand == InteractionHand.MAIN_HAND && CombatControls.guards(player)) {
            cir.setReturnValue(InteractionResult.CONSUME);
        }
    }
}
