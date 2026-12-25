package net.ctd.ctdmod.formation.puppet;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Stream;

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
    private boolean frozen;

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
            zones = guardedZones();
            refresh(level);
        }
        if (time % WATCH_INTERVAL == 0 && !puppets.isEmpty()) {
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
                changed = changed.with(i, refresh(level, i, state, size));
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
            Optional<Vec3> place = PuppetPlaces.nearCore(level, core(), turnOf(index), size);
            if (place.isEmpty()) {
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
        float kept = puppet.isFighting() ? formation.runes().change(RuneValues.PUPPET_COMBAT_REPAIR, 0, 1) : 1;
        puppet.heal(effect.repair() * kept * formation.runes().change(RuneValues.PUPPET_REPAIR, 1, 1));
        boolean fits = puppet.setSize(size);
        return state.standing(puppet.getHealth() / puppet.getMaxHealth(), !fits);
    }

    /** The armies linked together share a limit, the first linked ones first. */
    private int countAllowed() {
        int left = effect.mostPerSect();
        for (FormationRunner other : protection().stream().flatMap(ProtectorEffect::helpedBy).toList()) {
            if (other == formation) {
                break;
            }
            if (other.effect() instanceof PuppetArmyEffect army) {
                left -= army.powerOf(other).puppets();
            }
        }
        return Math.clamp(left, 0, effect.powerOf(formation).puppets());
    }

    private Optional<FormationRunner> protection() {
        return formation instanceof FormationRunner runner ? runner.protector().active() : Optional.empty();
    }

    private List<FormationShape> guardedZones() {
        double range = (double) effect.guardRange() * effect.guardRange();
        Stream<FormationShape> linked = protection().stream()
                .flatMap(protection -> Stream.concat(Stream.of(protection), ProtectorEffect.helpedBy(protection)))
                .filter(other -> other != formation).map(FormationRunner::shape)
                .filter(zone -> zone.core().distSqr(core()) <= range);
        return Stream.concat(Stream.of(formation.shape()), linked).toList();
    }

    // TARGETS

    private void chooseTargets() {
        Set<LivingEntity> enemies = new HashSet<>();
        zones.forEach(zone -> enemies.addAll(FormationFriends.livingIn(formation, zone, this::isEnemy)));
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
                && isNearZones(target.getBoundingBox(), effect.chaseRange());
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

    /** Where a puppet comes out of the ground, all around the centre. */
    Optional<Vec3> placeNearCore(ServerLevel level, StonePuppet puppet) {
        return PuppetPlaces.nearCore(level, core(), turnOf(puppet.index()), puppet.size());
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
