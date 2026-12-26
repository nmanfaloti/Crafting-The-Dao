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
import net.ctd.ctdmod.formation.ActiveFormation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackLinkedSet;
import net.neoforged.neoforge.items.IItemHandler;
import javax.annotation.Nullable;

/**
 * The items of several chests, used as one. They always stay in the chests.
 * <p>
 * Make a new one for each action of a player: it does not see what others change in the chests.
 */
public final class StorageContents {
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
    private final Map<ItemStack, Deque<StoragePlace>> sources = byItem();

    /** The far chests, used after the others. */
    @Nullable
    private final AnnexStorage annexes;

    /** @param chests nearest to the centre first */
    public StorageContents(List<IItemHandler> chests) {
        this(chests, null);
    }

    private StorageContents(List<IItemHandler> chests, @Nullable AnnexStorage annexes) {
        this.chests = chests;
        this.annexes = annexes;
    }

    static <V> Map<ItemStack, V> byItem() {
        return new Object2ObjectOpenCustomHashMap<>(SAME_ITEM);
    }

    /** An empty map of counts, whose keys ignore the size of the stacks. */
    public static Object2IntMap<ItemStack> newCounts() {
        return new Object2IntOpenCustomHashMap<>(SAME_ITEM);
    }

    // READING

    /** Those of a running Storage, as they are now. */
    public static StorageContents of(ActiveFormation formation) {
        return new StorageContents(StorageNetwork.find((ServerLevel) formation.level(),
                StorageNetwork.zoneOf(formation)));
    }

    /** The same with its annexes, for a player who uses its screen. What works alone never uses them. */
    public StorageContents with(AnnexStorage far) {
        far.update();
        return new StorageContents(chests, far);
    }

    /** Takes one item among some kinds: of the one there is the most of. Empty if there is none. */
    public ItemStack takeMostCommon(TagKey<Item> kinds) {
        return counts().object2IntEntrySet().stream().filter(entry -> entry.getKey().is(kinds))
                .max(Comparator.comparingInt(Object2IntMap.Entry::getIntValue))
                .map(entry -> take(entry.getKey(), 1)).orElse(ItemStack.EMPTY);
    }

    public int chestCount() {
        return chests.size() + (annexes == null ? 0 : annexes.totals().chests());
    }

    public int freeSlots() {
        return (int) places().stream().filter(place -> place.stack().isEmpty()).count()
                + (annexes == null ? 0 : annexes.totals().freeSlots());
    }

    /** How many of each item there are. */
    public Object2IntMap<ItemStack> counts() {
        Object2IntMap<ItemStack> counts = newCounts();
        for (StoragePlace place : places()) {
            ItemStack stack = place.stack();
            if (stack.isEmpty()) {
                continue;
            }
            int known = counts.getInt(stack);
            counts.put(known == 0 ? stack.copyWithCount(1) : stack, known + stack.getCount());
        }
        if (annexes != null) {
            annexes.totals().counts().object2IntEntrySet()
                    .forEach(entry -> counts.mergeInt(entry.getKey(), entry.getIntValue(), Integer::sum));
        }
        return counts;
    }

    public int count(ItemStack item) {
        return places().stream().filter(place -> place.holds(item)).mapToInt(place -> place.stack().getCount()).sum()
                + (annexes == null ? 0 : annexes.totals().counts().getInt(item));
    }

    private List<StoragePlace> places() {
        return chests.stream().flatMap(chest -> StoragePlace.of(chest).stream()).toList();
    }

    // TAKING

    /** Takes up to {@code amount} of the item, from the smallest stacks first to free their slots. */
    public ItemStack take(ItemStack item, int amount) {
        Deque<StoragePlace> places = sources.computeIfAbsent(item.copyWithCount(1), this::sourcesOf);
        ItemStack taken = ItemStack.EMPTY;
        while (taken.getCount() < amount && !places.isEmpty()) {
            StoragePlace place = places.peek();
            ItemStack part = place.holds(item)
                    ? place.chest().extractItem(place.slot(), amount - taken.getCount(), false) : ItemStack.EMPTY;
            if (part.isEmpty()) {
                places.remove();
            } else if (taken.isEmpty()) {
                taken = part;
            } else {
                taken.grow(part.getCount());
            }
        }
        return annexes == null || taken.getCount() >= amount ? taken
                : join(taken, annexes.take(item, amount - taken.getCount()));
    }

    /** Both together, when they are of the same item. */
    static ItemStack join(ItemStack stack, ItemStack more) {
        return stack.isEmpty() ? more : stack.copyWithCount(stack.getCount() + more.getCount());
    }

    /** How many of the item {@link #take} would give, up to {@code amount}. */
    int canTake(ItemStack item, int amount) {
        int found = 0;
        for (StoragePlace place : places()) {
            if (found < amount && place.holds(item)) {
                found += place.chest().extractItem(place.slot(), amount - found, true).getCount();
            }
        }
        return annexes == null || found >= amount ? found : found + annexes.canTake(item, amount - found);
    }

    private Deque<StoragePlace> sourcesOf(ItemStack item) {
        return new ArrayDeque<>(places().stream().filter(place -> place.holds(item))
                .sorted(Comparator.comparingInt(place -> place.stack().getCount())).toList());
    }

    // STORING

    /**
     * Stores a stack: on the stacks of the same item, then in the chests that have some, then in the nearest free
     * slot. Returns what does not fit, and leaves the given stack as it is.
     */
    public ItemStack store(ItemStack stack) {
        return store(stack, false);
    }

    /** @param simulate to only learn what would not fit */
    ItemStack store(ItemStack stack, boolean simulate) {
        sources.clear();
        List<IItemHandler> withSome = new ArrayList<>();
        List<IItemHandler> without = new ArrayList<>();
        ItemStack rest = stack.copy();
        for (IItemHandler chest : chests) {
            boolean hasSome = false;
            for (int slot = 0; slot < chest.getSlots(); slot++) {
                if (StoragePlace.holds(chest, slot, stack)) {
                    hasSome = true;
                    rest = chest.insertItem(slot, rest, simulate);
                    if (rest.isEmpty()) {
                        return rest; // Most of the time there is no need to look any further
                    }
                }
            }
            (hasSome ? withSome : without).add(chest);
        }
        rest = storeElsewhere(without, stack, storeElsewhere(withSome, stack, rest, simulate), simulate);
        return annexes == null || rest.isEmpty() ? rest : annexes.store(rest, simulate);
    }

    /** Puts the rest of a stack where the item is not yet. */
    private static ItemStack storeElsewhere(List<IItemHandler> chests, ItemStack stack, ItemStack rest,
            boolean simulate) {
        ItemStack left = rest;
        for (IItemHandler chest : chests) {
            for (int slot = 0; slot < chest.getSlots() && !left.isEmpty(); slot++) {
                if (!StoragePlace.holds(chest, slot, stack)) {
                    left = chest.insertItem(slot, left, simulate);
                }
            }
        }
        return left;
    }
}
