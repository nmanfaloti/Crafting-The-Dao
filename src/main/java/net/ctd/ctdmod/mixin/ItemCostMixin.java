package net.ctd.ctdmod.mixin;

import net.ctd.ctdmod.items.GradedItemStack;
import net.ctd.ctdmod.items.ItemGrade;
import net.ctd.ctdmod.items.ore.SpiritCrystal;
import net.minecraft.core.component.DataComponentPredicate;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.trading.ItemCost;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** A price in plain spirit crystals does not take those of a higher grade, worth far more: a price cannot ask for what a stack must not have. */
@Mixin(ItemCost.class)
public abstract class ItemCostMixin {
    @Shadow
    @Final
    private DataComponentPredicate components;

    @Inject(method = "test", at = @At("RETURN"), cancellable = true)
    private void ctdmod$keepsBetterCrystals(ItemStack stack, CallbackInfoReturnable<Boolean> takes) {
        if (takes.getReturnValueZ() && stack.getItem() instanceof SpiritCrystal && components == DataComponentPredicate.EMPTY
                && ItemGrade.clamp(GradedItemStack.getGradeFromStack(stack)) > ItemGrade.min().level()) {
            takes.setReturnValue(false);
        }
    }
}
