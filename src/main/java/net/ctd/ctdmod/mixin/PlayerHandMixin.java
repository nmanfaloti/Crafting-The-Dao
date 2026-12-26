package net.ctd.ctdmod.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.ctd.ctdmod.skill.LockedSlot;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/** What is put in a hand whose item is away goes elsewhere: it would take its place, and the item would be lost. */
@Mixin(Player.class)
abstract class PlayerHandMixin {
    @Inject(method = "setItemSlot", at = @At("HEAD"), cancellable = true)
    private void ctdmod$keepLocked(EquipmentSlot slot, ItemStack stack, CallbackInfo ci) {
        Player player = (Player) (Object) this;
        if (slot == EquipmentSlot.MAINHAND && LockedSlot.isInHand(player)) {
            if (!stack.isEmpty()) {
                player.getInventory().placeItemBackInInventory(stack);
            }
            ci.cancel();
        }
    }
}
