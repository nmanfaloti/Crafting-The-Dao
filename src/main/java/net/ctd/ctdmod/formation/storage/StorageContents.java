package net.ctd.ctdmod.formation.storage;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.List;
import java.util.Map;

import it.unimi.dsi.fastutil.Hash;
import it.unimi.dsi.fastutil.objects.Object2IntMap;
import it.unimi.dsi.fastutil.objects.Object2IntOpenCustomHashMap;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenCustomHashMap;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackLinkedSet;
import net.neoforged.neoforge.items.IItemHandler;

/**
 * The items of several chests, used as one. They always stay in the chests.
 * <p>
 * Make a new one for each action of a player: it does not see what others change in the chests.
 */
public final class StorageContents {
    private record Place(IItemHandler chest, int slot) {
        ItemStack stack() {
            return chest.getStackInSlot(slot);
        }
    }

    /**
     * Same items as {@link ItemStackLinkedSet#TYPE_AND_TAG}, but much faster for those without changed components: the
     * game would look at all the default components of the item each time.
     */
    private static final Hash.Strategy<ItemStack> SAME_ITEM = new Hash.Strategy<>() {
        @Override
        public int hashCode(ItemStack stack) {
            return stack.isComponentsPatchEmpty() ? stack.getItem().hashCode()
                    : ItemStack.hashItemAndComponents(stack);
        }

        @Override
        public boolean equals(ItemStack stack, ItemStack other) {
            return ItemStackLinkedSet.TYPE_AND_TAG.equals(stack, other);
        }
    };

    private final List<IItemHandler> chests;
    /** The places taken from so far, smallest stacks first. */
    private final Map<ItemStack, Deque<Place>> sources = byItem();

    /** @param chests nearest to the centre first */
    public StorageContents(List<IItemHandler> chests) {
        this.chests = chests;
    }

    private static <V> Map<ItemStack, V> byItem() {
        return new Object2ObjectOpenCustomHashMap<>(SAME_ITEM);
    }

    /** An empty map of counts, whose keys ignore the size of the stacks. */
    public static Object2IntMap<ItemStack> newCounts() {
        return new Object2IntOpenCustomHashMap<>(SAME_ITEM);
    }

    // READING

    public int chestCount() {
        return chests.size();
    }

    public int freeSlots() {
        return (int) places().stream().filter(place -> place.stack().isEmpty()).count();
    }

    /** How many of each item there are. */
    public Object2IntMap<ItemStack> counts() {
        Object2IntMap<ItemStack> counts = newCounts();
        for (Place place : places()) {
            ItemStack stack = place.stack();
            if (stack.isEmpty()) {
                continue;
            }
            int known = counts.getInt(stack);
            counts.put(known == 0 ? stack.copyWithCount(1) : stack, known + stack.getCount());
        }
        return counts;
    }

    public int count(ItemStack item) {
        return places().stream().map(Place::stack).filter(stack -> isSame(stack, item))
                .mapToInt(ItemStack::getCount).sum();
    }

    private static boolean isSame(ItemStack stack, ItemStack item) {
        return !stack.isEmpty() && ItemStack.isSameItemSameComponents(stack, item);
    }

    private List<Place> places() {
        return placesOf(chests);
    }

    private static List<Place> placesOf(List<IItemHandler> chests) {
        List<Place> places = new ArrayList<>();
        for (IItemHandler chest : chests) {
            for (int slot = 0; slot < chest.getSlots(); slot++) {
                places.add(new Place(chest, slot));
            }
        }
        return places;
    }

    // TAKING

    /** Takes up to {@code amount} of the item, from the smallest stacks first to free their slots. */
    public ItemStack take(ItemStack item, int amount) {
        Deque<Place> places = sources.computeIfAbsent(item.copyWithCount(1), this::sourcesOf);
        ItemStack taken = ItemStack.EMPTY;
        while (taken.getCount() < amount && !places.isEmpty()) {
            Place place = places.peek();
            ItemStack part = isSame(place.stack(), item)
                    ? place.chest().extractItem(place.slot(), amount - taken.getCount(), false) : ItemStack.EMPTY;
            if (part.isEmpty()) {
                places.remove();
            } else if (taken.isEmpty()) {
                taken = part;
            } else {
                taken.grow(part.getCount());
            }
        }
        return taken;
    }

    private Deque<Place> sourcesOf(ItemStack item) {
        return new ArrayDeque<>(places().stream().filter(place -> isSame(place.stack(), item))
                .sorted(Comparator.comparingInt(place -> place.stack().getCount())).toList());
    }

    // STORING

    /**
     * Stores a stack: on the stacks of the same item, then in the chests that have some, then in the nearest free
     * slot. Returns what does not fit, and leaves the given stack as it is.
     */
    public ItemStack store(ItemStack stack) {
        if (stack.isEmpty()) {
            return ItemStack.EMPTY;
        }
        sources.clear();
        List<Place> sameItem = places().stream().filter(place -> isSame(place.stack(), stack)).toList();
        ItemStack rest = insert(sameItem, stack.copy());
        if (!rest.isEmpty()) {
            rest = insert(placesOf(sameItem.stream().map(Place::chest).distinct().toList()), rest);
        }
        return rest.isEmpty() ? rest : insert(places(), rest);
    }

    private static ItemStack insert(List<Place> places, ItemStack stack) {
        ItemStack rest = stack;
        for (Place place : places) {
            if (rest.isEmpty()) {
                break;
            }
            rest = place.chest().insertItem(place.slot(), rest, false);
        }
        return rest;
    }
}
