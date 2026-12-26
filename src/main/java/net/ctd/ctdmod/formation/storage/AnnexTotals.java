package net.ctd.ctdmod.formation.storage;

import it.unimi.dsi.fastutil.objects.Object2IntMap;
import net.minecraft.world.item.ItemStack;

/** What is in all the annexes of a Storage together, as far as they were read. */
final class AnnexTotals {
    private final Object2IntMap<ItemStack> counts = StorageContents.newCounts();
    private int chests;
    private int freeSlots;
    /** Whether something changed since {@link #takeChanged}. */
    private boolean changed;

    void add(ItemStack item, int count) {
        int total = counts.getInt(item) + count;
        if (total == 0) {
            counts.removeInt(item);
        } else {
            counts.put(item, total);
        }
        changed = true;
    }

    void addChests(int count, int free) {
        chests += count;
        freeSlots += free;
        changed |= count != 0 || free != 0;
    }

    boolean takeChanged() {
        boolean before = changed;
        changed = false;
        return before;
    }

    Object2IntMap<ItemStack> counts() {
        return counts;
    }

    int chests() {
        return chests;
    }

    int freeSlots() {
        return freeSlots;
    }
}
