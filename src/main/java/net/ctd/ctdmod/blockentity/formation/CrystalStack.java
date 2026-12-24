package net.ctd.ctdmod.blockentity.formation;

import net.ctd.ctdmod.formation.FormationFuel;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.ItemStackHandler;

/** One stack of crystals, of a single grade. */
final class CrystalStack extends ItemStackHandler {
    private final Runnable onChanged;

    CrystalStack(Runnable onChanged) {
        this.onChanged = onChanged;
    }

    @Override
    public boolean isItemValid(int slot, ItemStack stack) {
        return FormationFuel.isFuel(stack);
    }

    @Override
    protected void onContentsChanged(int slot) {
        onChanged.run();
    }
}
