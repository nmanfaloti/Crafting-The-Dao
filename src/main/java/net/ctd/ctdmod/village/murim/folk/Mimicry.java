package net.ctd.ctdmod.village.murim.folk;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.jetbrains.annotations.Nullable;

import net.ctd.ctdmod.combat.Fighter;
import net.ctd.ctdmod.combat.action.StrikeAction;
import net.ctd.ctdmod.combat.foe.WanderingCultivator;
import net.ctd.ctdmod.core.definition.CTDVillages;
import net.ctd.ctdmod.village.murim.post.Posts;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.ai.behavior.Behavior;
import net.minecraft.world.entity.ai.behavior.EntityTracker;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.MemoryStatus;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.entity.npc.Villager;

/** A child stands behind the disciples who train, and strikes the air a moment after them. */
final class Mimicry extends Behavior<Villager> {
    private static final int LONGEST = 24000;
    private static final float SPEED = 0.6f;
    private static final double THERE = 2;
    private static final double SEES = 20;
    /** Last places of the court, where the children are. */
    private static final int PLACES = 4;
    private static final int LATE = 6;

    @Nullable
    private BlockPos place;
    @Nullable
    private WanderingCultivator watched;
    private long strikes;

    Mimicry() {
        super(Map.of(MemoryModuleType.WALK_TARGET, MemoryStatus.REGISTERED), LONGEST, LONGEST);
    }

    @Override
    protected void start(ServerLevel level, Villager one, long now) {
        strikes = 0;
        place = Villages.of(one).flatMap(village -> village.houses(List.of(Posts.DOJO)).findFirst().flatMap(dojo -> {
            List<BlockPos> court = village.watch().rooms(level, dojo).court();
            return court.isEmpty() ? Rooms.stand(level, dojo.before(0)) : Optional.of(court.get(court.size() - 1 - Math.floorMod(one.getId(), Math.min(PLACES, court.size()))));
        })).orElse(null);
    }

    @Override
    protected boolean canStillUse(ServerLevel level, Villager one, long now) {
        return place != null && one.getBrain().isActive(CTDVillages.MIMICRY.get());
    }

    @Override
    protected void tick(ServerLevel level, Villager one, long now) {
        if (!place.closerToCenterThan(one.position(), THERE)) {
            if (one.getBrain().getMemory(MemoryModuleType.WALK_TARGET).isEmpty()) {
                one.getBrain().setMemory(MemoryModuleType.WALK_TARGET, new WalkTarget(place, SPEED, 1));
            }
            return;
        }
        if (watched == null || !watched.isAlive() || now % 100 == 0) {
            watched = Villages.of(one).flatMap(village -> village.members(level).stream().filter(member -> member.distanceToSqr(one) < SEES * SEES && Fighter.of(member).action() instanceof StrikeAction).findFirst()).orElse(watched);
        }
        if (watched == null) {
            return;
        }
        one.getBrain().setMemory(MemoryModuleType.LOOK_TARGET, new EntityTracker(watched, true));
        if (strikes == 0 && Fighter.of(watched).action() instanceof StrikeAction) {
            strikes = now + LATE + level.getRandom().nextInt(LATE);
        } else if (strikes != 0 && now >= strikes) {
            one.swing(InteractionHand.MAIN_HAND);
            strikes = Fighter.of(watched).action() instanceof StrikeAction ? strikes : 0;
        }
    }
}
