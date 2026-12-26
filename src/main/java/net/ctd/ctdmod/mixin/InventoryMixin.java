package net.ctd.ctdmod.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.ctd.ctdmod.skill.LockedSlot;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

/** The hand is empty while its item is away. */
@Mixin(Inventory.class)
abstract class InventoryMixin implements LockedSlot {
    @Shadow
    public int selected;
    @Unique
    private int ctdmod$locked = NONE;

    @Override
    public int ctdmod$lockedSlot() {
        return ctdmod$locked;
    }

    @Override
    public void ctdmod$lockSlot(int slot) {
        ctdmod$locked = slot;
    }

    @Inject(method = "getSelected", at = @At("HEAD"), cancellable = true)
    private void ctdmod$emptyHand(CallbackInfoReturnable<ItemStack> cir) {
        if (selected == ctdmod$locked) {
            cir.setReturnValue(ItemStack.EMPTY);
        }
    }
}
