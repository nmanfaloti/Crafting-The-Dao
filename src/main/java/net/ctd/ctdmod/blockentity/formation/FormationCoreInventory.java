package net.ctd.ctdmod.blockentity.formation;

import net.ctd.ctdmod.formation.FormationFuel;
import net.ctd.ctdmod.items.formation.FormationPlanItem;
import net.minecraft.core.BlockPos;
import net.minecraft.world.Containers;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.items.ItemStackHandler;

/**
 * Contents of a formation core: one plan and one stack of fuel. Fuels of different grades do not
 * stack, so the core holds a single grade at a time.
 */
public class FormationCoreInventory extends ItemStackHandler {
    public static final int PLAN = 0;
    public static final int FUEL = 1;

    private final Runnable onChanged;

    public FormationCoreInventory(Runnable onChanged) {
        super(2);
        this.onChanged = onChanged;
    }

    @Override
    public boolean isItemValid(int slot, ItemStack stack) {
        return slot == PLAN ? FormationPlanItem.isPlan(stack) : FormationFuel.isFuel(stack);
    }

    @Override
    public int getSlotLimit(int slot) {
        return slot == PLAN ? 1 : super.getSlotLimit(slot);
    }

    @Override
    protected void onContentsChanged(int slot) {
        onChanged.run();
    }

    public ItemStack plan() {
        return getStackInSlot(PLAN);
    }

    public ItemStack fuel() {
        return getStackInSlot(FUEL);
    }

    /** Takes a whole slot out. */
    public ItemStack takeAll(int slot) {
        return extractItem(slot, getStackInSlot(slot).getCount(), false);
    }

    /** Uses up one fuel item and returns how long it burns, in ticks, or 0 if there is none left. */
    public int consumeFuel() {
        return FormationFuel.durationOf(extractItem(FUEL, 1, false));
    }

    public void dropAll(Level level, BlockPos pos) {
        for (int slot = 0; slot < getSlots(); slot++) {
            Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), takeAll(slot));
        }
    }
}
