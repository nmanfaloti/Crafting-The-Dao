package net.ctd.ctdmod.village.murim.folk;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;

import net.ctd.ctdmod.combat.foe.DuelSkill;
import net.ctd.ctdmod.combat.foe.WanderingCultivator;
import net.ctd.ctdmod.combat.foe.path.CultivatorPath;
import net.ctd.ctdmod.core.definition.CTDEntities;
import net.ctd.ctdmod.data.CTDAttachments;
import net.ctd.ctdmod.sect.Sect;
import net.ctd.ctdmod.village.murim.post.Posts;
import net.minecraft.Util;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.village.poi.PoiTypes;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

/** Those who come to a village by its streets, where no player sees them: they take the place of the dead, or only spend the evening. */
public final class Newcomers {
    /** Farther than this, in blocks, nobody sees them. */
    private static final int SEEN = 64;

    private Newcomers() {
    }

    /** @return whether someone came, or what the village remembers changed */
    static boolean come(ServerLevel level, Village village, VillageLife life) {
        boolean changed = garrison(level, village, life);
        for (Slot slot : List.copyOf(village.slots())) {
            int after = slot.rank().isPresent() ? life.newcomers().member() : life.newcomers().resident();
            if (slot.lost().filter(lost -> level.getGameTime() - lost >= after).isPresent()) {
                Optional<BlockPos> place = unseen(level, village, life.newcomers().unseen());
                if (place.isEmpty()) {
                    break;                                                      // a player is in the way: later
                }
                replace(level, village, slot, place.get(), life);
                changed = true;
            }
        }
        int time = (int) (level.getDayTime() % Level.TICKS_PER_DAY);
        if (life.guests().isTime(time) && village.isNewEvening(level.getDayTime() / Level.TICKS_PER_DAY)) {
            changed = true;
            if (level.getRandom().nextFloat() < life.guests().chance()) {
                unseen(level, village, life.newcomers().unseen()).ifPresent(at -> guest(level, village, at, life));
            }
        }
        return changed;
    }

    /** A dojo is built with a few disciples: those who are missing for a village of this size were always there. @return whether one came */
    private static boolean garrison(ServerLevel level, Village village, VillageLife life) {
        Map<String, Integer> wanted = life.calendar().size(village).map(life.garrison()::get).orElse(Map.of());
        Optional<House> dojo = Posts.dojo(village).filter(house -> isLive(level, house.box()));
        if (wanted.isEmpty() || dojo.isEmpty()) {
            return false;
        }
        List<Slot> there = village.slots().stream().filter(slot -> slot.rank().isPresent() && dojo.get().box().isInside(slot.at())).toList();
        // it has not told who lives there yet
        if (there.isEmpty()) {
            return false;
        }
        // Any place there is a name for theirs: those of the court first
        Rooms rooms = village.watch().rooms(level, dojo.get());
        List<BlockPos> between = rooms.court().stream().map(BlockPos::east).filter(at -> dojo.get().box().isInside(at) && Rooms.isRoom(level, at)).toList();
        Iterator<BlockPos> free = Stream.of(rooms.court(), rooms.seats(), rooms.beds(), between).flatMap(List::stream).filter(at -> there.stream().noneMatch(slot -> slot.at().equals(at))).toList().iterator();
        int unseen = life.newcomers().unseen();
        boolean changed = false;
        // The master comes before the many
        for (Map.Entry<String, Integer> each : wanted.entrySet().stream().sorted(Map.Entry.comparingByValue()).toList()) {
            Optional<String> rank = Optional.of(each.getKey());
            long missing = each.getValue() - there.stream().filter(slot -> slot.rank().equals(rank)).count();
            for (; missing > 0 && free.hasNext(); missing--) {
                BlockPos own = free.next();
                Optional<BlockPos> place = isUnseen(level, own, unseen) ? Optional.of(own) : unseen(level, village, unseen);
                if (place.isEmpty()) {
                    return changed;                                             // a player is in the way: later
                }
                replace(level, village, new Slot(own, rank, Util.NIL_UUID, Optional.empty(), Optional.empty()), place.get(), life);
                changed = true;
            }
        }
        return changed;
    }

    private static boolean isLive(ServerLevel level, BoundingBox box) {
        return ChunkPos.rangeClosed(new ChunkPos(box.minX() >> 4, box.minZ() >> 4), new ChunkPos(box.maxX() >> 4, box.maxZ() >> 4)).allMatch(chunk -> level.isPositionEntityTicking(chunk.getWorldPosition()));
    }

    /** Their place is taken when they come in the world: see {@link Villages#enroll}. */
    private static void replace(ServerLevel level, Village village, Slot slot, BlockPos at, VillageLife life) {
        if (slot.rank().isPresent()) {
            WanderingCultivator one = CTDEntities.WANDERING_CULTIVATOR.get().create(level);
            Optional<Holder.Reference<Sect>> sect = Sect.all(level.registryAccess()).filter(found -> found.key().location().equals(village.sect())).findFirst();
            if (one != null && sect.isPresent() && Sect.enlist(one, sect.get(), slot.rank().get())) {
                one.take(one.pathId(), false);
                one.setData(CTDAttachments.VILLAGE_POST, slot.at());
                one.setData(CTDAttachments.DUTY, new Duty(village.id(), Optional.of(slot.at()), Optional.empty()));
                add(level, one, at);
            }
            return;
        }
        Villager one = EntityType.VILLAGER.create(level);
        if (one != null) {
            one.setData(CTDAttachments.RESIDENT, Resident.draw(life.looks(), village.id(), Optional.of(slot.at()), village.cut(), level.getRandom()));
            one.finalizeSpawn(level, level.getCurrentDifficultyAt(at), MobSpawnType.EVENT, null);
            add(level, one, at);
            slot.bed().flatMap(bed -> level.getPoiManager().take(kind -> kind.is(PoiTypes.HOME), (kind, pos) -> pos.equals(bed), bed, 1))
                    .ifPresent(bed -> one.getBrain().setMemory(MemoryModuleType.HOME, GlobalPos.of(level.dimension(), bed)));
        }
    }

    /** Someone on a path that is welcome. */
    private static void guest(ServerLevel level, Village village, BlockPos at, VillageLife life) {
        List<Holder.Reference<CultivatorPath>> paths = CultivatorPath.all(level.registryAccess()).stream().filter(path -> !life.defense().paths().contains(path.key().location())).toList();
        WanderingCultivator one = CTDEntities.WANDERING_CULTIVATOR.get().create(level);
        if (one != null && !paths.isEmpty()) {
            Holder.Reference<CultivatorPath> path = paths.get(level.getRandom().nextInt(paths.size()));
            one.beBorn(path, DuelSkill.values()[level.getRandom().nextInt(DuelSkill.values().length)], level.getRandom());
            one.take(path.key().location(), false);
            one.setData(CTDAttachments.DUTY, new Duty(village.id(), Optional.empty(), Optional.of(Posts.VISIT)));
            add(level, one, at);
        }
    }

    private static void add(ServerLevel level, Mob one, BlockPos at) {
        one.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, level.getRandom().nextFloat() * 360, 0);
        one.setPersistenceRequired();
        level.addFreshEntity(one);
    }

    /** By a gate if one is free, else before any house. */
    public static Optional<BlockPos> unseen(ServerLevel level, Village village, int distance) {
        List<House> gates = new ArrayList<>(village.houses(Posts.GATES).toList());
        List<House> others = new ArrayList<>(village.houses());
        others.removeAll(gates);
        Collections.shuffle(gates);
        Collections.shuffle(others);
        gates.addAll(others);
        return gates.stream().map(house -> house.before(0)).filter(level::isLoaded).flatMap(at -> Rooms.stand(level, at).stream()).filter(at -> isUnseen(level, at, distance)).findFirst();
    }

    /** Whether no player is this near, nor sees what is there. */
    public static boolean isUnseen(ServerLevel level, BlockPos at, int distance) {
        return level.players().stream().noneMatch(player -> !player.isSpectator() && (player.blockPosition().closerThan(at, distance) || sees(player, at)));
    }

    private static boolean sees(Player player, BlockPos at) {
        return player.blockPosition().closerThan(at, SEEN) && player.level().clip(new net.minecraft.world.level.ClipContext(player.getEyePosition(), at.getCenter().add(0, 1, 0),
                net.minecraft.world.level.ClipContext.Block.VISUAL, net.minecraft.world.level.ClipContext.Fluid.NONE, player)).getType() == net.minecraft.world.phys.HitResult.Type.MISS;
    }
}
