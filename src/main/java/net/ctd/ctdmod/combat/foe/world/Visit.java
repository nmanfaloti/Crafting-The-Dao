package net.ctd.ctdmod.combat.foe.world;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;

/** The time someone who came by themselves spends in the world: they go away once alone, or when nothing happens. */
public final class Visit {
    private static final String TAG = "Visit";
    private static final String SEEN = "Seen";
    private static final String FOUGHT = "Fought";
    /** Ticks between two looks around. */
    private static final int LOOKS = 20;

    /** When a player was last near, and when they last had someone to fight, by the clock of the world: it goes on while their place is not loaded. */
    private long seen;
    private long fought;

    public Visit(long now) {
        this(now, now);
    }

    private Visit(long seen, long fought) {
        this.seen = seen;
        this.fought = fought;
    }

    /** Whether it is over. */
    public boolean ends(Mob visitor) {
        if (visitor.tickCount % LOOKS != 0) {
            return false;
        }
        long now = visitor.level().getGameTime();
        ArrivalRules.Leaves leaves = ArrivalRules.of(visitor.registryAccess()).leaves();
        if (visitor.getTarget() != null) {
            fought = now;
        }
        // before looking for players: whoever comes back after a long time finds nobody
        if (now - seen > leaves.alone()) {
            return true;
        }
        if (visitor.level().hasNearbyAlivePlayer(visitor.getX(), visitor.getY(), visitor.getZ(), leaves.beyond())) {
            seen = now;
        }
        return now - fought > leaves.idle() && visitor.level().players().stream().noneMatch(player -> sees(player, visitor));
    }

    private static boolean sees(Player player, Mob visitor) {
        return !player.isSpectator() && player.hasLineOfSight(visitor);
    }

    public void save(CompoundTag tag) {
        CompoundTag visit = new CompoundTag();
        visit.putLong(SEEN, seen);
        visit.putLong(FOUGHT, fought);
        tag.put(TAG, visit);
    }

    /** Nothing for those who did not come by themselves. */
    public static Visit load(CompoundTag tag) {
        CompoundTag visit = tag.getCompound(TAG);
        return tag.contains(TAG) ? new Visit(visit.getLong(SEEN), visit.getLong(FOUGHT)) : null;
    }
}
