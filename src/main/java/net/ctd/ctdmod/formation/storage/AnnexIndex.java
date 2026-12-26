package net.ctd.ctdmod.formation.storage;

import it.unimi.dsi.fastutil.objects.Reference2IntArrayMap;
import it.unimi.dsi.fastutil.objects.Reference2IntMap;
import it.unimi.dsi.fastutil.objects.ReferenceArraySet;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.Stream;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.neoforged.neoforge.items.IItemHandler;

/**
 * Knows which chests of an annex hold what, so that nothing has to look at all of them. It only tells where to look: the
 * items are always taken from the chests themselves, and it reads again each chest it used. What others change is seen
 * when it reads them all again, little by little.
 */
final class AnnexIndex {
    /** Ticks between two times it reads all the chests. */
    private static final int READING_INTERVAL = 20;
    /** The same when nothing can change there by itself. */
    private static final int STILL_INTERVAL = 200;

    /** Grows each time an annex is used, by any screen. */
    private static int uses;

    /** A kind of item. Each one has a single object, so they are compared quickly. */
    private static final class Kind {
        private final ItemStack item;
        private final List<Chest> chests = new ArrayList<>();
        /** Those with a stack that is not full. */
        private final List<Chest> toFill = new ArrayList<>();

        private Kind(ItemStack item) {
            this.item = item;
        }
    }

    /** A chest, or both halves of one, as it was when last read. */
    private static final class Chest {
        private final BlockPos pos;
        private boolean isUsable;
        private int freeSlots;
        private Reference2IntMap<Kind> counts = new Reference2IntArrayMap<>(0);
        private Set<Kind> toFill = Set.of();

        private Chest(BlockPos pos) {
            this.pos = pos;
        }
    }

    private final StorageAnnex annex;
    private final AnnexTotals totals;
    private final List<ChunkPos> chunks;
    /** Nearest to the entrance first. */
    private Map<BlockPos, Chest> chests = new LinkedHashMap<>();
    private final Map<ItemStack, Kind> kinds = StorageContents.byItem();
    /** How many of its chunks were asked for. */
    private int asked;
    /** Those that are left to read this time. */
    private Iterator<Chest> toRead = List.<Chest>of().iterator();
    private long lastReading = -STILL_INTERVAL;
    /** The {@link #uses} it knows about. */
    private int knownUses;

    AnnexIndex(StorageAnnex annex, AnnexTotals totals) {
        this.annex = annex;
        this.totals = totals;
        chunks = ChunkPos.rangeClosed(new ChunkPos(new BlockPos(annex.zone().minX(), 0, annex.zone().minZ())),
                new ChunkPos(new BlockPos(annex.zone().maxX(), 0, annex.zone().maxZ()))).toList();
    }

    // LOADING

    /** Asks again for the chunks it already has. */
    void keepLoaded() {
        chunks.subList(0, asked).forEach(annex::keepLoaded);
    }

    /** How many of the chunks it asked for are not there yet. */
    int waiting() {
        return (int) chunks.subList(0, asked).stream().filter(chunk -> !isLoaded(chunk)).count();
    }

    /** Asks for some more chunks. Returns how many. */
    int askFor(int most) {
        int more = Math.min(most, chunks.size() - asked);
        chunks.subList(asked, asked + more).forEach(annex::keepLoaded);
        asked += more;
        return more;
    }

    private boolean isLoaded(ChunkPos chunk) {
        return annex.level().getChunkSource().getChunkNow(chunk.x, chunk.z) != null;
    }

    private boolean isReady() {
        return asked == chunks.size() && waiting() == 0;
    }

    // READING

    /** Reads some of the chests, until a time given by {@link System#nanoTime}. */
    void read(long gameTime, long deadline) {
        if (!toRead.hasNext()) {
            if (gameTime < lastReading + READING_INTERVAL || !isReady()
                    || gameTime < lastReading + STILL_INTERVAL && knownUses == uses && isStill()) {
                return;
            }
            lastReading = gameTime;
            knownUses = uses;
            findChests();
        } else if (!isReady()) {
            return;
        }
        while (toRead.hasNext() && System.nanoTime() < deadline) {
            read(toRead.next());
        }
    }

    /** Whether its chunks are frozen: only the screens can change what is there. */
    private boolean isStill() {
        return chunks.stream().noneMatch(chunk -> annex.level().shouldTickBlocksAt(chunk.toLong()));
    }

    /** To call after a change it made itself, and already knows about. */
    private void countUse() {
        if (knownUses == uses) {
            knownUses++;
        }
        uses++;
    }

    private void findChests() {
        Map<BlockPos, Chest> found = new LinkedHashMap<>();
        for (BlockPos pos : StorageNetwork.placesIn(annex)) {
            Chest known = chests.get(pos);
            found.put(pos, known == null ? new Chest(pos) : known);
        }
        Set<BlockPos> gone = new HashSet<>(chests.keySet());
        gone.removeAll(found.keySet());
        gone.forEach(pos -> write(chests.get(pos), Optional.empty()));
        chests = found;
        toRead = List.copyOf(found.values()).iterator();
    }

    private Optional<IItemHandler> itemsOf(Chest chest) {
        return StorageNetwork.itemsAt(annex.level(), chest.pos);
    }

    private void read(Chest chest) {
        write(chest, itemsOf(chest));
    }

    /** Remembers what a chest holds now, or that it cannot be used. */
    private void write(Chest chest, Optional<IItemHandler> items) {
        Reference2IntMap<Kind> counts = new Reference2IntArrayMap<>(chest.counts.size());
        Set<Kind> toFill = new ReferenceArraySet<>(0);
        int free = 0;
        if (items.isPresent()) {
            IItemHandler slots = items.get();
            for (int slot = 0; slot < slots.getSlots(); slot++) {
                ItemStack stack = slots.getStackInSlot(slot);
                if (stack.isEmpty()) {
                    free++;
                    continue;
                }
                Kind kind = kindOf(stack);
                counts.put(kind, counts.getInt(kind) + stack.getCount());
                if (stack.getCount() < Math.min(stack.getMaxStackSize(), slots.getSlotLimit(slot))) {
                    toFill.add(kind);
                }
            }
        }
        chest.counts.keySet().stream().filter(kind -> !counts.containsKey(kind)).toList().forEach(kind -> {
            totals.add(kind.item, -chest.counts.getInt(kind));
            kind.chests.remove(chest);
        });
        counts.forEach((kind, count) -> {
            if (!chest.counts.containsKey(kind)) {
                kind.chests.add(chest);
            }
            if (count != chest.counts.getInt(kind)) {
                totals.add(kind.item, count - chest.counts.getInt(kind));
            }
        });
        chest.toFill.stream().filter(kind -> !toFill.contains(kind)).forEach(kind -> kind.toFill.remove(chest));
        toFill.stream().filter(kind -> !chest.toFill.contains(kind)).forEach(kind -> kind.toFill.add(chest));
        totals.addChests((items.isPresent() ? 1 : 0) - (chest.isUsable ? 1 : 0), free - chest.freeSlots);
        chest.isUsable = items.isPresent();
        chest.freeSlots = free;
        chest.counts = counts;
        chest.toFill = toFill.isEmpty() ? Set.of() : toFill;
    }

    private Kind kindOf(ItemStack stack) {
        Kind known = kinds.get(stack);
        if (known == null) {
            known = new Kind(stack.copyWithCount(1));
            kinds.put(known.item, known);
        }
        return known;
    }

    /** Forgets all: the annex is not one any more. */
    void clear() {
        chests.values().forEach(chest -> write(chest, Optional.empty()));
        toRead = List.<Chest>of().iterator();
    }

    // USING

    ItemStack take(ItemStack item, int amount) {
        ItemStack taken = ItemStack.EMPTY;
        for (Chest chest : chestsWith(item)) {
            if (taken.getCount() >= amount) {
                break;
            }
            Optional<IItemHandler> items = itemsOf(chest);
            int missing = amount - taken.getCount();
            taken = StorageContents.join(taken,
                    items.map(one -> new StorageContents(List.of(one)).take(item, missing)).orElse(ItemStack.EMPTY));
            write(chest, items);
            countUse();
        }
        return taken;
    }

    int canTake(ItemStack item, int amount) {
        int found = 0;
        for (Chest chest : chestsWith(item)) {
            if (found >= amount) {
                break;
            }
            int missing = amount - found;
            found += itemsOf(chest).map(one -> new StorageContents(List.of(one)).canTake(item, missing)).orElse(0);
        }
        return found;
    }

    /** A copy, as the list changes with what is taken. */
    private List<Chest> chestsWith(ItemStack item) {
        Kind kind = kinds.get(item);
        return kind == null ? List.of() : List.copyOf(kind.chests);
    }

    /** Returns what does not fit, as {@link StorageContents#store}. */
    ItemStack store(ItemStack stack, boolean simulate) {
        Kind kind = kinds.get(stack);
        ItemStack rest = stack;
        if (kind != null) {
            rest = store(List.copyOf(kind.toFill).stream(), chest -> true, rest, simulate);
            rest = store(List.copyOf(kind.chests).stream(), chest -> true, rest, simulate);
        }
        return store(chests.values().stream(), chest -> kind == null || !chest.counts.containsKey(kind), rest,
                simulate);
    }

    /** Only tries those with a free slot, or that have a stack to fill. */
    private ItemStack store(Stream<Chest> places, Predicate<Chest> filter, ItemStack stack, boolean simulate) {
        ItemStack rest = stack;
        Iterator<Chest> left = places.iterator();
        while (!rest.isEmpty() && left.hasNext()) {
            Chest chest = left.next();
            if (chest.freeSlots == 0 && chest.toFill.isEmpty() || !filter.test(chest)) {
                continue;
            }
            Optional<IItemHandler> items = itemsOf(chest);
            if (items.isPresent()) {
                rest = new StorageContents(List.of(items.get())).store(rest, simulate);
            }
            if (!simulate) {
                write(chest, items);
                countUse();
            }
        }
        return rest;
    }
}
