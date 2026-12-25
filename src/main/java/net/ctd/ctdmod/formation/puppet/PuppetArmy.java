package net.ctd.ctdmod.formation.puppet;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import javax.annotation.Nullable;
import net.ctd.ctdmod.formation.ActiveFormation;
import net.ctd.ctdmod.formation.FormationFriends;
import net.ctd.ctdmod.formation.FormationRunner;
import net.ctd.ctdmod.formation.FormationShape;
import net.ctd.ctdmod.formation.effect.FormationStrike;
import net.ctd.ctdmod.formation.effect.FormationTicker;
import net.ctd.ctdmod.formation.effect.ProtectorEffect;
import net.ctd.ctdmod.formation.rune.RuneValues;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** The puppets of a running {@link PuppetArmyEffect}. Their state is in the {@link PuppetData} of the formation. */
final class PuppetArmy implements FormationTicker {
    /** Ticks between two looks at the puppets. */
    private static final int CHECK_INTERVAL = 20;
    /** Ticks between two looks at the enemies. */
    private static final int WATCH_INTERVAL = 10;
    /** An enemy seems this many blocks farther for each puppet already after it. */
    private static final double CROWD = 6;
    /** A puppet only changes its target for one that seems at least this many blocks nearer. */
    private static final double CONSTANCY = 6;
    /** How often they walk in the zone of their own formation, when they have others to guard. */
    private static final float HOME_CHANCE = 0.5f;

    private final ActiveFormation formation;
    private final PuppetArmyEffect effect;
    private final Map<Integer, StonePuppet> puppets = new HashMap<>();
    /** The zones to defend, the one of the formation first. */
    private List<FormationShape> zones;
    private PuppetOrder order = PuppetOrder.PATROL;
    /** The place to guard, if they have to and may. */
    private Optional<BlockPos> post = Optional.empty();
    /** The owner, if the puppets follow them now. */
    private Optional<ServerPlayer> leader = Optional.empty();
    /** The last enemy who hit the leader. */
    @Nullable
    private LivingEntity aggressor;
    private boolean frozen;
    /** Whether a puppet found no place to come out. They then look for one in turn, as it takes time. */
    private boolean lacksRoom;

    PuppetArmy(ActiveFormation formation, PuppetArmyEffect effect) {
        this.formation = formation;
        this.effect = effect;
        zones = List.of(formation.shape());
    }

    // TICKS

    @Override
    public void tick(ServerLevel level) {
        if (frozen) {
            frozen = false;
            puppets.values().forEach(StonePuppet::wake);
        }
        buryBroken(level);
        long time = level.getGameTime();
        if (time % CHECK_INTERVAL == 0) {
            zones = PuppetZones.of(formation, effect.guardRange());
            obey();
            refresh(level);
        }
        if (time % WATCH_INTERVAL == 0 && !puppets.isEmpty()) {
            leader = findLeader();
            chooseTargets();
        }
    }

    @Override
    public boolean freeze() {
        frozen = true;
        puppets.values().forEach(StonePuppet::becomeStatue);
        return true;
    }

    @Override
    public void stop() {
        puppets.values().forEach(StonePuppet::leave);
        puppets.clear();
    }

    /** Remembers those that were destroyed. The others that are gone only left with their chunk. */
    private void buryBroken(ServerLevel level) {
        if (puppets.values().stream().noneMatch(StonePuppet::isGone)) {
            return;
        }
        PuppetData data = PuppetData.of(formation);
        for (Map.Entry<Integer, StonePuppet> entry : puppets.entrySet()) {
            if (entry.getValue().isDeadOrDying()) {
                data = data.with(entry.getKey(),
                        PuppetState.brokenUntil(level.getGameTime() + effect.returnTicks(formation)));
            }
        }
        data.saveTo(formation);
        puppets.values().removeIf(StonePuppet::isGone);
    }

    /** Has the right puppets come out or leave, and saves how they are. */
    private void refresh(ServerLevel level) {
        PuppetData data = PuppetData.of(formation);
        int allowed = countAllowed();
        float size = effect.sizeOf(formation);
        PuppetData changed = data.withAllowed(allowed);
        for (int i = 0; i < allowed; i++) {
            PuppetState state = data.puppet(i);
            if (!state.isBroken(level.getGameTime())) {
                PuppetState now = refresh(level, i, state, size);
                changed = now.equals(state) ? changed : changed.with(i, now);
            }
        }
        puppets.entrySet().removeIf(entry -> {
            boolean extra = entry.getKey() >= allowed;
            if (extra) {
                entry.getValue().leave();
            }
            return extra;
        });
        if (!changed.equals(data)) {
            changed.saveTo(formation);
        }
    }

    private PuppetState refresh(ServerLevel level, int index, PuppetState state, float size) {
        StonePuppet puppet = puppets.get(index);
        if (puppet != null && !level.isPositionEntityTicking(puppet.blockPosition())
                && level.isPositionEntityTicking(core())) {
            puppet.discard();
            puppets.remove(index);
            puppet = null;
        }
        if (puppet == null) {
            if (lacksRoom && index != level.getGameTime() / CHECK_INTERVAL % effect.powerOf(formation).puppets()) {
                return state.waitingForRoom();
            }
            Optional<Vec3> place = PuppetPlaces.around(level, core(), turnOf(index), size, null);
            lacksRoom = place.isEmpty();
            if (lacksRoom) {
                return state.waitingForRoom();
            }
            puppet = new StonePuppet(level, this, index, place.get());
            puppet.setSize(size);
            puppet.setPower(maxHealth(), speedFactor(), state.health());
            level.addFreshEntity(puppet);
            puppets.put(index, puppet);
            return state.standing(state.health(), false);
        }
        puppet.setPower(maxHealth(), speedFactor(), puppet.getHealth() / puppet.getMaxHealth());
        if (puppet.getHealth() < puppet.getMaxHealth()) {
            float kept = puppet.isFighting() ? formation.runes().change(RuneValues.PUPPET_COMBAT_REPAIR, 0, 1) : 1;
            puppet.heal(effect.repair() * kept * formation.runes().change(RuneValues.PUPPET_REPAIR, 1, 1));
        }
        boolean fits = puppet.setSize(size);
        return state.standing(puppet.getHealth() / puppet.getMaxHealth(), !fits);
    }

    /** The armies linked together share a limit, the first linked ones first. */
    private int countAllowed() {
        int left = effect.mostPerSect();
        for (FormationRunner other : PuppetZones.protectionOf(formation).stream()
                .flatMap(ProtectorEffect::helpedBy).toList()) {
            if (other == formation) {
                break;
            }
            if (other.effect() instanceof PuppetArmyEffect army) {
                left -= army.powerOf(other).puppets();
            }
        }
        return Math.clamp(left, 0, effect.powerOf(formation).puppets());
    }

    // ORDERS

    private void obey() {
        PuppetData data = PuppetData.of(formation);
        order = data.order();
        post = data.post().filter(place -> order == PuppetOrder.GUARD
                && zones.stream().anyMatch(zone -> zone.contains(place.getCenter())));
    }

    private Optional<ServerPlayer> findLeader() {
        return order != PuppetOrder.FOLLOW ? Optional.empty() : formation.onlineOwner()
                .filter(owner -> owner.isAlive() && !owner.isSpectator() && isNearEnough(owner));
    }

    /** Whether they may follow someone there. */
    private boolean isNearEnough(LivingEntity someone) {
        return someone.level() == formation.level()
                && someone.position().closerThan(core().getCenter(), effect.followRange());
    }

    // TARGETS

    /** Out of the zones, they only attack who hits the one they follow. */
    private void defendLeader(Set<LivingEntity> enemies) {
        LivingEntity last = leader.map(LivingEntity::getLastHurtByMob).orElse(null);
        if (last != null) {
            aggressor = last;
        }
        if (aggressor != null && (leader.isEmpty() || !mayChase(aggressor))) {
            aggressor = null;
        }
        if (aggressor != null) {
            enemies.add(aggressor);
        }
    }

    private void chooseTargets() {
        Set<LivingEntity> enemies = new HashSet<>();
        zones.forEach(zone -> enemies.addAll(FormationFriends.livingIn(formation, zone, this::isEnemy)));
        defendLeader(enemies);
        Map<LivingEntity, Integer> crowds = new HashMap<>();
        for (StonePuppet puppet : puppets.values()) {
            LivingEntity target = puppet.getTarget();
            if (target != null && !mayChase(target)) {
                puppet.setTarget(null);
            } else if (target != null) {
                crowds.merge(target, 1, Integer::sum);
            }
        }
        for (StonePuppet puppet : puppets.values()) {
            LivingEntity old = puppet.getTarget();
            LivingEntity best = old;
            double least = old == null ? Double.MAX_VALUE
                    : puppet.distanceTo(old) + CROWD * (crowds.get(old) - 1) - CONSTANCY;
            for (LivingEntity enemy : enemies) {
                double distance = puppet.distanceTo(enemy) + CROWD * crowds.getOrDefault(enemy, 0);
                if (enemy != old && distance < least && !puppet.ignores(enemy)) {
                    best = enemy;
                    least = distance;
                }
            }
            if (best != old) {
                if (old != null) {
                    crowds.merge(old, -1, Integer::sum);
                }
                crowds.merge(best, 1, Integer::sum);
                puppet.setTarget(best);
            }
        }
    }

    private boolean mayChase(LivingEntity target) {
        return target.level() == formation.level() && isEnemy(target)
                && (isNearZones(target.getBoundingBox(), effect.chaseRange())
                        || target == aggressor && isNearEnough(target));
    }

    boolean isEnemy(LivingEntity entity) {
        return FormationFriends.isEnemy(formation, entity);
    }

    /** Whether some of a box is less than this far from the zones to defend. */
    private boolean isNearZones(AABB box, double distance) {
        return zones.stream().anyMatch(zone -> zone.isNear(box, distance));
    }

    // WHAT THE PUPPETS ASK

    BlockPos core() {
        return formation.shape().core();
    }

    boolean isInZones(StonePuppet puppet) {
        return isNearZones(puppet.getBoundingBox(), 0);
    }

    /** Who the puppets go with, if they have to. */
    Optional<ServerPlayer> leader() {
        return leader;
    }

    /** What the puppets stand around, if they have to. */
    Optional<BlockPos> post() {
        return post;
    }

    /** Where a puppet comes out of the ground, all around the centre. */
    Optional<Vec3> placeNearCore(ServerLevel level, StonePuppet puppet) {
        return placeAround(level, core(), puppet);
    }

    /** Where a puppet can stand with the others around a place. */
    Optional<Vec3> placeAround(ServerLevel level, BlockPos center, StonePuppet puppet) {
        return PuppetPlaces.around(level, center, turnOf(puppet.index()), puppet.size(), puppet);
    }

    private float turnOf(int index) {
        return (float) index / effect.powerOf(formation).puppets();
    }

    Optional<Vec3> placeToPatrol(ServerLevel level, StonePuppet puppet) {
        RandomSource random = puppet.getRandom();
        FormationShape zone = random.nextFloat() < HOME_CHANCE ? zones.getFirst()
                : zones.get(random.nextInt(zones.size()));
        return PuppetPlaces.inside(level, zone, puppet.size(), random);
    }

    /** How far from it a puppet hits, in blocks. */
    double reachOf(StonePuppet puppet) {
        return effect.reach() * puppet.size();
    }

    void strike(StonePuppet puppet, LivingEntity target) {
        if (!formation.isActive() || !isEnemy(target)) {
            return;
        }
        FormationStrike.hit(formation, target, target.damageSources().source(FormationStrike.PUPPET, puppet),
                effect.powerOf(formation).damage());
        if (!target.isAlive()) {
            float share = formation.runes().change(RuneValues.PUPPET_KILL_REPAIR, 0, 1);
            puppets.values().forEach(other -> other.heal(share * other.getMaxHealth()));
        }
    }

    private float maxHealth() {
        return effect.healthOf(formation);
    }

    private float speedFactor() {
        return formation.runes().change(RuneValues.PUPPET_SPEED, 1, 1);
    }
}
