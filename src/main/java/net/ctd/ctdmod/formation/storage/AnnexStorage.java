package net.ctd.ctdmod.formation.storage;

import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.ctd.ctdmod.formation.ActiveFormation;
import net.ctd.ctdmod.formation.fusion.FusionLink;
import net.minecraft.SharedConstants;
import net.minecraft.world.item.ItemStack;

/**
 * The chests of all the annexes of a Storage, for the time its screen is open. They are loaded and read little by little,
 * and shown as they come. Nothing stays loaded once nobody calls {@link #tick} any more.
 */
public final class AnnexStorage {
    /** Chunks that may be loading at once. The game reads all the chests of a chunk in a single tick. */
    private static final int MOST_LOADING = 1;
    /** Time of a tick given to the reading, in nanoseconds. */
    private static final long READING_TIME = 1_000_000;

    private final ActiveFormation formation;
    private final AnnexTotals totals = new AnnexTotals();
    private final Map<StorageAnnex, AnnexIndex> indexes = new LinkedHashMap<>();
    /** The annex that was being read. */
    private int reading;
    private long nextKeeping;

    public AnnexStorage(ActiveFormation formation) {
        this.formation = formation;
    }

    /** To call at each tick while it is in use. Returns whether what it holds changed. */
    public boolean tick() {
        long time = formation.level().getGameTime();
        update();
        load(time);
        read(time);
        return totals.takeChanged();
    }

    /** The annexes may come and go at any time. */
    void update() {
        List<StorageAnnex> now = formation.isActive() ? FusionLink.annexesOf(formation) : List.of();
        if (now.equals(List.copyOf(indexes.keySet()))) {
            return;
        }
        Set<StorageAnnex> gone = new HashSet<>(indexes.keySet());
        now.forEach(gone::remove);
        gone.forEach(annex -> indexes.remove(annex).clear());
        Map<StorageAnnex, AnnexIndex> before = new LinkedHashMap<>(indexes);
        indexes.clear(); // To follow their new order
        now.forEach(annex -> indexes.put(annex, before.containsKey(annex) ? before.get(annex)
                : new AnnexIndex(annex, totals)));
    }

    private void load(long time) {
        if (time >= nextKeeping) {
            nextKeeping = time + SharedConstants.TICKS_PER_SECOND;
            indexes.values().forEach(AnnexIndex::keepLoaded);
        }
        int waiting = indexes.values().stream().mapToInt(AnnexIndex::waiting).sum();
        for (AnnexIndex index : indexes.values()) {
            if (waiting >= MOST_LOADING) {
                return;
            }
            waiting += index.askFor(MOST_LOADING - waiting);
        }
    }

    /** Each one in its turn, beginning with the one that is not finished. */
    private void read(long time) {
        List<AnnexIndex> all = List.copyOf(indexes.values());
        long deadline = System.nanoTime() + READING_TIME;
        for (int i = 0; i < all.size() && System.nanoTime() < deadline; i++) {
            reading %= all.size();
            all.get(reading).read(time, deadline);
            if (System.nanoTime() < deadline) {
                reading++;
            }
        }
    }

    AnnexTotals totals() {
        return totals;
    }

    // USING

    ItemStack take(ItemStack item, int amount) {
        ItemStack taken = ItemStack.EMPTY;
        for (AnnexIndex index : indexes.values()) {
            if (taken.getCount() < amount) {
                taken = StorageContents.join(taken, index.take(item, amount - taken.getCount()));
            }
        }
        return taken;
    }

    int canTake(ItemStack item, int amount) {
        int found = 0;
        for (AnnexIndex index : indexes.values()) {
            if (found < amount) {
                found += index.canTake(item, amount - found);
            }
        }
        return found;
    }

    ItemStack store(ItemStack stack, boolean simulate) {
        ItemStack rest = stack;
        for (AnnexIndex index : indexes.values()) {
            if (!rest.isEmpty()) {
                rest = index.store(rest, simulate);
            }
        }
        return rest;
    }
}
