package net.ctd.ctdmod.formation.storage;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.ToIntFunction;

import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.IItemHandler;

/** Tidies chests: fills the stacks, then gathers each item in the chest that has the most of it. */
public final class StorageSorter {
    /** What moves frees room for the others: it is looked at again, but not for ever. */
    private static final int MAX_PASSES = 5;

    private StorageSorter() {
    }

    /** Returns whether something moved. What does not fit anywhere better stays where it is. */
    public static boolean sort(List<IItemHandler> chests) {
        boolean moved = false;
        for (int pass = 0; pass < MAX_PASSES && sortOnce(chests); pass++) {
            moved = true;
        }
        return moved;
    }

    private static boolean sortOnce(List<IItemHandler> chests) {
        Map<ItemStack, List<StoragePlace>> byItem = StorageContents.byItem();
        for (IItemHandler chest : chests) {
            for (StoragePlace place : StoragePlace.of(chest)) {
                if (!place.isEmpty()) {
                    byItem.computeIfAbsent(place.stack().copyWithCount(1), item -> new ArrayList<>()).add(place);
                }
            }
        }
        boolean moved = false;
        for (List<StoragePlace> places : byItem.values()) {
            Map<IItemHandler, Integer> counts = new IdentityHashMap<>();
            places.forEach(place -> counts.merge(place.chest(), place.stack().getCount(), Integer::sum));
            moved |= fillStacks(places, counts::get);
            moved |= gather(places, counts::get);
        }
        return moved;
    }

    /** Empties the last stacks of an item into the first ones, those of the chests that have the most. */
    private static boolean fillStacks(List<StoragePlace> places, ToIntFunction<IItemHandler> countIn) {
        places.sort(Comparator.<StoragePlace>comparingInt(place -> -countIn.applyAsInt(place.chest()))
                .thenComparingInt(place -> -place.stack().getCount()));
        boolean moved = false;
        int to = 0;
        int from = places.size() - 1;
        while (to < from) {
            if (places.get(from).isEmpty()) {
                from--;
            } else if (places.get(from).moveTo(places.get(to))) {
                moved = true;
            } else {
                to++;
            }
        }
        return moved;
    }

    /** Moves whole stacks of an item from the chests that have the least to the free slots of the others. */
    private static boolean gather(List<StoragePlace> places, ToIntFunction<IItemHandler> countIn) {
        List<IItemHandler> chests = places.stream().map(StoragePlace::chest).distinct()
                .sorted(Comparator.comparingInt(chest -> -countIn.applyAsInt(chest))).toList();
        boolean moved = false;
        int to = 0;
        List<StoragePlace> free = freeIn(chests.getFirst());
        for (int from = chests.size() - 1; from > to; from--) {
            IItemHandler source = chests.get(from);
            for (StoragePlace place : places) {
                if (place.chest() != source || place.isEmpty()) {
                    continue;
                }
                while (free.isEmpty() && to + 1 < from) {
                    free = freeIn(chests.get(++to));
                }
                if (free.isEmpty()) {
                    return moved;
                }
                moved |= place.moveTo(free.removeFirst());
            }
        }
        return moved;
    }

    private static List<StoragePlace> freeIn(IItemHandler chest) {
        return new ArrayList<>(StoragePlace.of(chest).stream().filter(StoragePlace::isEmpty).toList());
    }
}
