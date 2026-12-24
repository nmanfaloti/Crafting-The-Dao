package net.ctd.ctdmod.formation;

import java.util.HashMap;
import java.util.Map;

import org.jetbrains.annotations.Nullable;

import net.ctd.ctdmod.data.CTDAttachments;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;

/** What cannot happen again to an entity before some time. Forgotten when it leaves the world. */
public final class Cooldowns {
    /**
     * @param core centre of the formation that does it, or {@code null} when the time counts for all of them
     */
    private record Key(String name, @Nullable BlockPos core) {
    }

    /** Someone looked at less often than this has left and is back. */
    private static final int AWAY_TICKS = 30;

    private final Map<Key, Long> readyTimes = new HashMap<>();
    private final Map<Key, Long> lastSeen = new HashMap<>();

    /** Whether something can happen to an entity now, whatever formation does it. It then counts as done. */
    public static boolean start(Entity entity, String name, int ticks) {
        return entity.getData(CTDAttachments.COOLDOWNS).start(new Key(name, null), entity, ticks);
    }

    /** Whether a formation can do something to an entity now. It then counts as done. */
    public static boolean start(ActiveFormation formation, Entity entity, String name, int ticks) {
        return entity.getData(CTDAttachments.COOLDOWNS).start(new Key(name, formation.shape().core()), entity, ticks);
    }

    /** Whether something that counts for all formations cannot happen yet. */
    public static boolean isRunning(Entity entity, String name) {
        return entity.getExistingData(CTDAttachments.COOLDOWNS)
                .map(cooldowns -> cooldowns.readyTimes.get(new Key(name, null)))
                .filter(ready -> entity.level().getGameTime() < ready).isPresent();
    }

    /** Ends a time that counts for all formations. Whether it was still running. */
    public static boolean end(Entity entity, String name) {
        Long ready = entity.getExistingData(CTDAttachments.COOLDOWNS)
                .map(cooldowns -> cooldowns.readyTimes.remove(new Key(name, null))).orElse(null);
        return ready != null && entity.level().getGameTime() < ready;
    }

    /**
     * Whether an entity just entered the zone of a formation, which can do something to it now. It then counts as done.
     * To call each second while the entity is there.
     */
    public static boolean startOnEntry(ActiveFormation formation, Entity entity, String name, int ticks) {
        return entity.getData(CTDAttachments.COOLDOWNS)
                .enters(new Key(name, formation.shape().core()), entity.level().getGameTime())
                && start(formation, entity, name, ticks);
    }

    private boolean enters(Key key, long time) {
        lastSeen.values().removeIf(seen -> time - seen > AWAY_TICKS);
        return lastSeen.put(key, time) == null;
    }

    private boolean start(Key key, Entity entity, int ticks) {
        long time = entity.level().getGameTime();
        readyTimes.values().removeIf(ready -> time >= ready);
        return readyTimes.putIfAbsent(key, time + ticks) == null;
    }
}
