package net.ctd.ctdmod.village.murim.folk;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.combat.foe.WanderingCultivator;
import net.ctd.ctdmod.data.CTDAttachments;
import net.ctd.ctdmod.village.murim.duel.Duels;
import net.minecraft.Util;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.AABB;

/** How a village is now: what threatens it, whom it warned, and which seats are taken. Nothing of it is kept. */
public final class Watch {
    /** Dangerous beasts, besides what the game calls an enemy; and the enemies that leave people alone. */
    public static final TagKey<EntityType<?>> THREATENS = tag("threatens_villages");
    public static final TagKey<EntityType<?>> SPARES = tag("spares_villages");
    /** How deep under a house a danger is no longer one, and how high over its roof. */
    private static final int DEEP = 3;
    private static final int HIGH = 12;
    /** The game lets people out this long after they last heard the bell. */
    private static final int BELL = 300;
    /** What is in a house is looked at again after this long. */
    private static final int KNOWN = 2400;

    private record Known(Rooms rooms, long at) {
    }

    private record Claim(UUID who, long until) {
    }

    private final Village village;
    private final Map<House, Known> rooms = new HashMap<>();
    private final Map<BlockPos, Claim> claims = new HashMap<>();
    private final Map<UUID, Long> warned = new HashMap<>();
    /** When each danger was first seen. */
    private Map<UUID, Long> since = new HashMap<>();
    private List<LivingEntity> foes = List.of();

    Watch(Village village) {
        this.village = village;
    }

    private static TagKey<EntityType<?>> tag(String name) {
        return TagKey.create(Registries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, name));
    }

    // ------------------------------------------------------------------ its houses

    /** Nothing while it is not all there. */
    public Rooms rooms(ServerLevel level, House house) {
        BoundingBox box = house.box();
        Known known = rooms.get(house);
        if (known != null && level.getGameTime() - known.at() < KNOWN) {
            return known.rooms();
        }
        if (!level.hasChunksAt(box.minX(), box.minZ(), box.maxX(), box.maxZ())) {
            return Rooms.NONE;
        }
        Rooms found = Rooms.of(level, house);
        rooms.put(house, new Known(found, level.getGameTime()));
        return found;
    }

    /** Whether they may go to this place, that nobody else goes to until then. */
    public boolean claim(BlockPos at, UUID who, long now, long until) {
        Claim claim = claims.get(at);
        if (claim != null && !claim.who().equals(who) && claim.until() > now) {
            return false;
        }
        claims.put(at, new Claim(who, until));
        return true;
    }

    /** Nobody finds their way there: others need not try for a while. */
    void shun(BlockPos at, long now) {
        claims.put(at, new Claim(Util.NIL_UUID, now + KNOWN));
    }

    public void leave(BlockPos at, UUID who) {
        claims.computeIfPresent(at, (place, claim) -> claim.who().equals(who) ? null : claim);
    }

    // ------------------------------------------------------------------ its dangers

    /** What disciples fight. */
    public List<LivingEntity> foes() {
        return foes;
    }

    void look(ServerLevel level, VillageLife life) {
        VillageLife.Defense rules = life.defense();
        long now = level.getGameTime();
        Optional<BoundingBox> bounds = village.bounds();
        if (bounds.isEmpty()) {
            return;
        }
        Map<UUID, Long> before = since;
        since = new HashMap<>();
        List<LivingEntity> found = new ArrayList<>();
        for (Mob one : level.getEntitiesOfClass(Mob.class, AABB.of(bounds.get()).inflate(rules.reach()), one -> isThreat(one, rules) && isNear(one.blockPosition(), rules.reach()))) {
            long first = before.getOrDefault(one.getUUID(), now);
            since.put(one.getUUID(), first);
            // an attacker who only plunders is no less of one
            if (now - first < rules.forgets() || one.getTarget() != null || one.hasData(CTDAttachments.RAIDER)) {
                found.add(one);
            }
        }
        foes = found;
        List<LivingEntity> feared = new ArrayList<>(found);
        village.members(level).stream().map(WanderingCultivator::getTarget).filter(Player.class::isInstance).filter(player -> !Duels.isBusy(player)).forEach(feared::add);
        if (!feared.isEmpty()) {
            ring(level, bounds.get(), feared, rules, now);
        }
        warned.values().removeIf(until -> until < now);
    }

    private static boolean isThreat(Mob one, VillageLife.Defense rules) {
        if (!one.isAlive() || one.hasData(CTDAttachments.DUTY) || one.getType().is(SPARES)) {
            return false;
        }
        if (one.hasData(CTDAttachments.RAIDER)) {
            return true;
        }
        if (one instanceof WanderingCultivator other) {
            return !other.isIdle() && (rules.paths().contains(other.pathId()) || attacksUs(one));
        }
        return one instanceof Enemy || one.getType().is(THREATENS) || attacksUs(one);
    }

    private static boolean attacksUs(Mob one) {
        return one.getTarget() != null && Villages.enrolled(one.getTarget()).isPresent();
    }

    private boolean isNear(BlockPos at, int reach) {
        return village.houses().stream().anyMatch(house -> at.getY() >= house.ground() - DEEP && at.getY() <= house.box().maxY() + HIGH && house.distance(at) <= reach);
    }

    /** People hide as they do when the game rings its bell, and come out once they have not heard it for a moment. Those who sleep are home already. */
    private static void ring(ServerLevel level, BoundingBox bounds, List<LivingEntity> feared, VillageLife.Defense rules, long now) {
        double far = rules.hears() * rules.hears();
        level.getEntitiesOfClass(Villager.class, AABB.of(bounds).inflate(rules.reach()), one -> !one.isSleeping() && one.hasData(CTDAttachments.RESIDENT) && feared.stream().anyMatch(foe -> foe.distanceToSqr(one) < far))
                .forEach(one -> one.getBrain().setMemory(MemoryModuleType.HEARD_BELL_TIME, now + rules.calm() - BELL));
    }

    // ------------------------------------------------------------------ those who strike its people

    /** The first time a disciple warns them, the next ones all those who are near attack. Without a disciple nobody saw it. */
    void struck(ServerLevel level, Villager victim, Player player) {
        VillageLife.Defense rules = VillageLife.of(level.registryAccess()).defense();
        List<WanderingCultivator> near = village.members(level).stream().filter(one -> one.distanceToSqr(victim) < rules.hears() * rules.hears()).toList();
        long now = level.getGameTime();
        if (near.isEmpty()) {
            return;
        }
        if (warned.getOrDefault(player.getUUID(), 0L) > now) {
            near.stream().filter(one -> one.getTarget() == null && one.distanceToSqr(player) < rules.chases() * rules.chases()).forEach(one -> one.setLastHurtByMob(player));
        } else {
            player.displayClientMessage(Component.translatable("message.ctdmod.village.warning"), true);
            near.stream().filter(one -> !one.isSleeping()).forEach(one -> one.getLookControl().setLookAt(player));
        }
        warned.put(player.getUUID(), now + rules.warning());
    }
}
