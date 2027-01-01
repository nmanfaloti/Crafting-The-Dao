package net.ctd.ctdmod.village.murim.post;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;

/** Tells when the one who is chased cannot be come by: after a while without a blow nor a step nearer, they are left alone for some time. */
public final class Pursuit {
    private static final int LONG = 200;
    private static final int FORGETS = 400;

    private final Mob one;
    private final Map<UUID, Integer> lost = new HashMap<>();
    private double nearest;
    private int since;

    public Pursuit(Mob one) {
        this.one = one;
    }

    public void begin(LivingEntity other) {
        nearest = other.distanceToSqr(one);
        since = one.tickCount;
    }

    /** Whether it is time to let them go. */
    public boolean isVain(LivingEntity other) {
        double far = other.distanceToSqr(one);
        if (far < nearest - 1) {
            nearest = far;
            since = one.tickCount;
        }
        since = Math.max(since, Math.max(one.getLastHurtMobTimestamp(), one.getLastHurtByMobTimestamp()));
        if (one.tickCount - since <= LONG) {
            return false;
        }
        lost.put(other.getUUID(), one.tickCount + FORGETS);
        return true;
    }

    public boolean isLost(LivingEntity other) {
        return !lost.isEmpty() && lost.getOrDefault(other.getUUID(), 0) > one.tickCount;
    }
}
