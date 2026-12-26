package net.ctd.ctdmod.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.ctd.ctdmod.combat.SwordOnBack;
import net.ctd.ctdmod.skill.LockedSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/** A sword that flies is not on the back as well. */
@Mixin(value = SwordOnBack.class, remap = false)
abstract class SwordOnBackMixin {
    @Inject(method = "of", at = @At("HEAD"), cancellable = true)
    private static void ctdmod$away(Player player, CallbackInfoReturnable<ItemStack> cir) {
        if (LockedSlot.of(player) != LockedSlot.NONE) {
            cir.setReturnValue(ItemStack.EMPTY);
        }
    }
}
