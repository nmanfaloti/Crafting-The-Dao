package net.ctd.ctdmod.formation.storage;

import java.util.List;
import java.util.stream.IntStream;

import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.IItemHandler;

/** A slot of a linked chest. */
record StoragePlace(IItemHandler chest, int slot) {
    static List<StoragePlace> of(IItemHandler chest) {
        return IntStream.range(0, chest.getSlots()).mapToObj(slot -> new StoragePlace(chest, slot)).toList();
    }

    ItemStack stack() {
        return chest.getStackInSlot(slot);
    }

    boolean isEmpty() {
        return stack().isEmpty();
    }

    boolean holds(ItemStack item) {
        return holds(chest, slot, item);
    }

    static boolean holds(IItemHandler chest, int slot, ItemStack item) {
        ItemStack stack = chest.getStackInSlot(slot);
        return !stack.isEmpty() && ItemStack.isSameItemSameComponents(stack, item);
    }

    /** Moves as much as another place accepts. Returns whether something moved. */
    boolean moveTo(StoragePlace other) {
        ItemStack stack = stack();
        int accepted = stack.getCount() - other.chest.insertItem(other.slot, stack.copy(), true).getCount();
        if (accepted == 0) {
            return false;
        }
        ItemStack taken = chest.extractItem(slot, accepted, false);
        ItemStack left = other.chest.insertItem(other.slot, taken, false);
        if (!left.isEmpty()) {
            chest.insertItem(slot, left, false);
        }
        return left.getCount() < taken.getCount();
    }
}
