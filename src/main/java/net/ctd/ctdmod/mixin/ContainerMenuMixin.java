package net.ctd.ctdmod.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.ctd.ctdmod.skill.LockedSlot;
import net.minecraft.core.NonNullList;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;

/** An item that is away cannot be moved, be it by the key of its place. */
@Mixin(AbstractContainerMenu.class)
abstract class ContainerMenuMixin {
    @Shadow
    public NonNullList<Slot> slots;

    @Inject(method = "clicked", at = @At("HEAD"), cancellable = true)
    private void ctdmod$keepLocked(int slot, int button, ClickType type, Player player, CallbackInfo ci) {
        int locked = LockedSlot.of(player);
        if (locked == LockedSlot.NONE) {
            return;
        }
        Slot clicked = slot >= 0 && slot < slots.size() ? slots.get(slot) : null;
        if (type == ClickType.SWAP && button == locked || clicked != null && clicked.container == player.getInventory() && clicked.getContainerSlot() == locked) {
            ci.cancel();
        }
    }
}
