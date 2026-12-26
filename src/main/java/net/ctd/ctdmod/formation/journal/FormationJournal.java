package net.ctd.ctdmod.formation.journal;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Iterator;
import java.util.List;
import java.util.Optional;

import com.mojang.serialization.Codec;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;

/**
 * The last events of a formation, and whether its owner wants to be told about them. Saved with its centre, but only
 * sent to those who open its screen.
 */
public final class FormationJournal {
    private static final String TAG = "Journal";
    private static final String TAG_SILENT = "Silent";
    private static final int MAX_EVENTS = 20;
    private static final Codec<List<FormationEvent>> CODEC = FormationEvent.CODEC.listOf();

    /** Called when something is to be saved. */
    private final Runnable onChange;
    /** The newest first. */
    private final Deque<FormationEvent> events = new ArrayDeque<>();
    private boolean silent;

    public FormationJournal(Runnable onChange) {
        this.onChange = onChange;
    }

    public void add(FormationEvent event) {
        add(event, MAX_EVENTS);
    }

    /** @param most how many events of this kind to keep, so that they leave room for the others */
    public void add(FormationEvent event, int most) {
        Optional<FormationEvent> together = events.isEmpty() ? Optional.empty() : events.getFirst().with(event);
        if (together.isPresent()) {
            events.removeFirst();
        }
        events.addFirst(together.orElse(event));
        if (events.stream().filter(one -> one.kind() == event.kind()).count() > most) {
            removeOldest(event.kind());
        }
        if (events.size() > MAX_EVENTS) {
            events.removeLast();
        }
        onChange.run();
    }

    private void removeOldest(FormationEventKind kind) {
        Iterator<FormationEvent> oldestFirst = events.descendingIterator();
        while (oldestFirst.hasNext()) {
            if (oldestFirst.next().kind() == kind) {
                oldestFirst.remove();
                return;
            }
        }
    }

    /** The newest first. */
    public List<FormationEvent> events() {
        return List.copyOf(events);
    }

    /** Whether the owner is told about the events. */
    public boolean hasAlerts() {
        return !silent;
    }

    public void setAlerts(boolean alerts) {
        silent = !alerts;
        onChange.run();
    }

    public void save(CompoundTag tag) {
        tag.put(TAG, CODEC.encodeStart(NbtOps.INSTANCE, events()).getOrThrow());
        tag.putBoolean(TAG_SILENT, silent);
    }

    public void load(CompoundTag tag) {
        events.clear();
        if (tag.contains(TAG)) {
            CODEC.parse(NbtOps.INSTANCE, tag.get(TAG)).result().ifPresent(events::addAll);
        }
        silent = tag.getBoolean(TAG_SILENT);
    }

    /** Takes it out of what is sent to all the clients around. */
    public static CompoundTag hideIn(CompoundTag tag) {
        tag.remove(TAG);
        tag.remove(TAG_SILENT);
        return tag;
    }
}
