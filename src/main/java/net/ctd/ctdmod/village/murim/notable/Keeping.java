package net.ctd.ctdmod.village.murim.notable;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.jetbrains.annotations.Nullable;

import net.ctd.ctdmod.core.definition.CTDVillages;
import net.ctd.ctdmod.village.murim.folk.Newcomers;
import net.ctd.ctdmod.village.murim.folk.Rooms;
import net.ctd.ctdmod.village.murim.folk.Village;
import net.ctd.ctdmod.village.murim.folk.VillageLife;
import net.ctd.ctdmod.village.murim.folk.Villages;
import net.ctd.ctdmod.village.murim.furniture.Seat;
import net.ctd.ctdmod.village.murim.post.Posts;
import net.ctd.ctdmod.village.murim.talk.Talks;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.behavior.Behavior;
import net.minecraft.world.entity.ai.behavior.BlockPosTracker;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.MemoryStatus;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.entity.npc.Villager;

/** A {@link Notable} goes where they are expected, and stays there. */
public final class Keeping extends Behavior<Villager> {
    private static final int LONGEST = 24000;
    /** Where they should be is looked at again after this many ticks. */
    private static final int LOOKS = 20;
    private static final float SPEED = 0.5f;
    private static final double REACH = 2;

    private final Notable rules;
    @Nullable
    private Notable.Stay stay;
    @Nullable
    private Spot.Place place;
    private long next;

    public Keeping(Notable rules) {
        super(Map.of(MemoryModuleType.WALK_TARGET, MemoryStatus.REGISTERED), LONGEST, LONGEST);
        this.rules = rules;
    }

    @Override
    protected boolean checkExtraStartConditions(ServerLevel level, Villager one) {
        return Villages.of(one).isPresent();
    }

    @Override
    protected boolean canStillUse(ServerLevel level, Villager one, long now) {
        return one.getBrain().isActive(CTDVillages.KEEPING.get());
    }

    @Override
    protected void start(ServerLevel level, Villager one, long now) {
        next = now;
        stay = null;
        place = null;
    }

    @Override
    protected void tick(ServerLevel level, Villager one, long now) {
        if (now < next || Talks.isTalking(one)) {
            return;
        }
        next = now + LOOKS;
        Villages.of(one).ifPresent(village -> {
            List<Notable.Stay> stays = rules.stays(village, Notable.day(level));
            if (stays.isEmpty()) {
                leave(level, village, one);
            } else {
                keep(level, village, one, Notable.at(stays, Notable.time(level)).orElseThrow());
            }
        });
    }

    private void keep(ServerLevel level, Village village, Villager one, Notable.Stay now) {
        if (now != stay) {
            one.stopRiding();
            place = null;
            stay = now;
        }
        if (one.getVehicle() instanceof Seat) {
            return;
        }
        // A seat may have been taken since
        if (place == null || place.isSeat() && !Seat.isFree(level, place.at())) {
            place = Spot.of(level, village, now).orElse(null);
        }
        if (place == null) {
            return;
        }
        if (!place.at().closerToCenterThan(one.position().add(0, 0.5, 0), REACH)) {
            go(one, place.at());
        } else if (place.isSeat()) {
            Seat.rest(one, place.at());
        } else if (one.getBrain().getMemory(MemoryModuleType.LOOK_TARGET).isEmpty()) {
            place.faces().ifPresent(at -> one.getBrain().setMemory(MemoryModuleType.LOOK_TARGET, new BlockPosTracker(at.add(0, 0.5, 0))));
        }
    }

    /** By a gate, once nobody looks. */
    private void leave(ServerLevel level, Village village, Villager one) {
        one.stopRiding();
        if (Newcomers.isUnseen(level, one.blockPosition(), VillageLife.of(level.registryAccess()).newcomers().unseen())) {
            Notables.role(one).ifPresent(village::dismiss);
            one.discard();
        } else {
            Optional<BlockPos> way = village.houses(Posts.GATES).findFirst().or(() -> village.houses().stream().findFirst()).flatMap(gate -> Rooms.stand(level, gate.before(0)));
            way.ifPresent(at -> go(one, at));
        }
    }

    private static void go(Villager one, BlockPos to) {
        if (one.getBrain().getMemory(MemoryModuleType.WALK_TARGET).isEmpty()) {
            one.getBrain().setMemory(MemoryModuleType.WALK_TARGET, new WalkTarget(to, SPEED, 1));
        }
    }

    @Override
    protected void stop(ServerLevel level, Villager one, long now) {
        if (one.getVehicle() instanceof Seat) {
            one.stopRiding();
        }
    }
}
