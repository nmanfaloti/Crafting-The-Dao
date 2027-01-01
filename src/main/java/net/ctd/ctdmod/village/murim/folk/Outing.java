package net.ctd.ctdmod.village.murim.folk;

import java.util.Collections;
import java.util.Comparator;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.jetbrains.annotations.Nullable;

import net.ctd.ctdmod.village.murim.furniture.Seat;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.behavior.Behavior;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.MemoryStatus;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.schedule.Activity;

/** They go to one of these buildings, take a seat if there is one, and stay a while. With nowhere to go they stay home. */
final class Outing extends Behavior<Villager> {
    private static final int LONGEST = 24000;
    /** How long they try to get there. */
    private static final int WALKS = 2400;
    private static final int RESTS = 60;
    /** After this long without a step they go somewhere else. */
    private static final int STUCK = 200;
    private static final int STEP = 2;
    private static final float SPEED = 0.5f;
    /** From here they can sit down. */
    private static final double REACH = 2.5;
    /** They go to one of this many of the nearest places. */
    private static final int NEAREST = 3;
    /** Before a building, how far aside of its door they stand. */
    private static final int ASIDE = 3;

    private final Activity when;
    private final List<String> kinds;
    private final int stays;
    @Nullable
    private BlockPos place;
    /** Since when they have been where they are, on their way. */
    private BlockPos from = BlockPos.ZERO;
    private long since;
    private boolean isSeat;
    private boolean isThere;
    private long until;
    private long next;

    Outing(Activity when, List<String> kinds, int stays) {
        super(Map.of(MemoryModuleType.WALK_TARGET, MemoryStatus.REGISTERED), LONGEST, LONGEST);
        this.when = when;
        this.kinds = kinds;
        this.stays = stays;
    }

    @Override
    protected boolean checkExtraStartConditions(ServerLevel level, Villager one) {
        return level.getGameTime() >= next && !one.isTrading();
    }

    @Override
    protected void start(ServerLevel level, Villager one, long now) {
        place = null;
        isThere = false;
        until = now + WALKS;
        since = now;
        Villages.of(one).ifPresent(village -> choose(level, village, one, now));
    }

    private void choose(ServerLevel level, Village village, Villager one, long now) {
        List<House> near = new ArrayList<>(village.houses(kinds).sorted(Comparator.comparingDouble(house -> house.distance(one.blockPosition()))).limit(NEAREST).toList());
        Collections.shuffle(near);
        for (House house : near) {
            List<BlockPos> seats = new ArrayList<>(village.watch().rooms(level, house).seats());
            Collections.shuffle(seats);
            Optional<BlockPos> seat = seats.stream().filter(at -> Seat.isFree(level, at) && village.watch().claim(at, one.getUUID(), now, now + WALKS)).findFirst();
            isSeat = seat.isPresent();
            place = seat.or(() -> Rooms.stand(level, house.before(level.getRandom().nextInt(2 * ASIDE + 1) - ASIDE))).orElse(null);
            if (place != null) {
                return;
            }
        }
        place = one.getBrain().getMemory(MemoryModuleType.HOME).filter(home -> home.dimension() == level.dimension()).map(GlobalPos::pos).orElse(null);
    }

    @Override
    protected boolean canStillUse(ServerLevel level, Villager one, long now) {
        return place != null && one.getBrain().isActive(when) && (now < until || one.isTrading()) && (!isThere || !isSeat || one.isPassenger());
    }

    @Override
    protected void tick(ServerLevel level, Villager one, long now) {
        if (isThere || one.isTrading()) {
            return;
        }
        if (place.closerToCenterThan(one.position(), REACH)) {
            isThere = true;
            until = now + stays + level.getRandom().nextInt(stays);
            one.getBrain().eraseMemory(MemoryModuleType.WALK_TARGET);
            if (isSeat && !Seat.rest(one, place)) {
                until = now;
            }
            return;
        }
        if (!from.closerThan(one.blockPosition(), STEP)) {
            from = one.blockPosition();
            since = now;
        }
        if (now - since > STUCK) {
            Villages.of(one).filter(village -> isSeat).ifPresent(village -> village.watch().shun(place, now));
            until = now;
        } else if (one.getBrain().getMemory(MemoryModuleType.WALK_TARGET).isEmpty()) {
            one.getBrain().setMemory(MemoryModuleType.WALK_TARGET, new WalkTarget(place, SPEED, 1));
        }
    }

    @Override
    protected void stop(ServerLevel level, Villager one, long now) {
        if (one.getVehicle() instanceof Seat) {
            one.stopRiding();
        }
        if (place != null) {
            Villages.of(one).ifPresent(village -> village.watch().leave(place, one.getUUID()));
        }
        next = now + RESTS;
    }
}
