package net.ctd.ctdmod.combat;

import java.util.Comparator;
import java.util.List;
import java.util.Set;

import net.ctd.ctdmod.alchemy.flame.FlameTargets;
import net.ctd.ctdmod.combat.action.DodgeAction;
import net.ctd.ctdmod.combat.action.ExecutionAction;
import net.ctd.ctdmod.combat.action.StrikeAction;
import net.ctd.ctdmod.combat.foe.CombatFoe;
import net.ctd.ctdmod.combat.mastery.Deed;
import net.ctd.ctdmod.combat.mastery.Deeds;
import net.ctd.ctdmod.combat.style.ExecutionProfile;
import net.ctd.ctdmod.combat.style.StrikeProfile;
import net.ctd.ctdmod.mixin.LivingEntityAccessor;
import net.ctd.ctdmod.network.CTDNetworking;
import net.ctd.ctdmod.network.SlashMarkPayload;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.ctd.ctdmod.combat.style.Tremor;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.entity.PartEntity;

/** What a weapon touches as it passes. On the server only. */
public final class Blows {
    /** So near, whoever stands ahead is touched wherever the weapon passes. In blocks. */
    private static final double AGAINST = 0.9;
    /** Ticks the game spares whoever was just hurt: those of the blows that follow each other are counted. */
    private static final int HURT_AGAIN = 10;
    /** Enough for a blow of the game to be given with full strength. */
    private static final int RESTED = 1000;
    /** A blow that shakes a posture this much is a great one. */
    private static final float GREAT = 20;
    /** How far the mark of a blade is seen from, in blocks. */
    private static final double SEEN = 48;
    private static final int SPARKS = 30;
    /** How far a dodge may have taken someone, in blocks. */
    private static final double LEAP = 4;
    /** How far behind the one it stops against a rush still goes in, in blocks. */
    private static final double BEHIND = 1.5;
    /** How far above or below the feet of who breaks it the ground still is, in blocks. */
    private static final double GROUND = 1.5;

    private Blows() {
    }

    /**
     * Touches those between two places of the weapon, in degrees to the right of where the striker looks.
     *
     * @param struck those this blow has touched: once is enough
     */
    public static void sweep(Fighter fighter, StrikeAction blow, float from, float to, Set<Entity> struck) {
        LivingEntity body = fighter.body();
        StrikeProfile profile = blow.profile();
        Vec3 eyes = body.getEyePosition();
        missed(fighter, profile, from, to);
        LivingEntity aimed = aimed(body, profile.reach());
        List<LivingEntity> near = body.level().getEntitiesOfClass(LivingEntity.class, body.getBoundingBox().inflate(profile.reach()),
                target -> target != body && target.isAlive() && !struck.contains(target) && (target == aimed || mayHit(body, target)));
        for (LivingEntity target : near) {
            if (body.isPassengerOfSameVehicle(target)) {
                continue;
            }
            AABB box = target.getBoundingBox();
            if (box.distanceToSqr(eyes) <= Mth.square(profile.reach()) && passes(body, target, target.position(), from, to, profile.wide()) && body.hasLineOfSight(target)) {
                struck.add(target);
                if (Clash.meets(fighter, blow, target)) {
                    return;
                }
                land(fighter, blow, blow.profile().movement(), target);
            }
        }
    }

    /** Those who have only just left the place the weapon passes through. */
    private static void missed(Fighter fighter, StrikeProfile profile, float from, float to) {
        LivingEntity body = fighter.body();
        Vec3 eyes = body.getEyePosition();
        for (LivingEntity target : body.level().getEntitiesOfClass(LivingEntity.class, body.getBoundingBox().inflate(profile.reach() + LEAP), other -> other != body && other.isAlive())) {
            Fighter other = Fighter.of(target);
            if (other != null && other.action() instanceof DodgeAction dodge && dodge.isFresh(other.late()) && mayHit(body, target)
                    && target.getBoundingBox().move(dodge.start().subtract(target.position())).distanceToSqr(eyes) <= Mth.square(profile.reach())
                    && passes(body, target, dodge.start(), from, to, profile.wide())) {
                Evasion.avoided(other, body);
            }
        }
    }

    /** The ground breaks before someone: whoever stands on it is touched, unless a wall is between them. @param struck those already touched: once is enough */
    public static void shake(Fighter fighter, StrikeAction blow, Tremor tremor, Set<Entity> struck) {
        LivingEntity body = fighter.body();
        Vec3 middle = body.position().add(fighter.heading(0).scale(tremor.ahead()));
        AABB around = AABB.ofSize(middle, 2 * tremor.size(), 2 * GROUND, 2 * tremor.size());
        for (LivingEntity target : body.level().getEntitiesOfClass(LivingEntity.class, around, other -> other != body && other.isAlive() && !struck.contains(other)
                && Math.abs(other.getY() - middle.y) <= GROUND && mayHit(body, other) && !body.isPassengerOfSameVehicle(other))) {
            double far = target.position().subtract(middle).horizontalDistance() - target.getBbWidth() / 2;
            if (far <= tremor.size() && body.hasLineOfSight(target)) {
                struck.add(target);
                land(fighter, blow, blow.profile().movement(), target);
            }
        }
    }

    /** Those who stand on a straight way ahead, before any wall. @param through whether it goes on past the first one, or only just behind */
    public static List<LivingEntity> across(Fighter fighter, float distance, float wide, boolean through) {
        LivingEntity body = fighter.body();
        Vec3 ahead = fighter.heading(0);
        Vec3 eyes = body.getEyePosition();
        double room = body.level().clip(new ClipContext(eyes, eyes.add(ahead.scale(distance)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, body)).getLocation().distanceTo(eyes);
        LivingEntity aimed = aimed(body, distance);
        List<LivingEntity> all = body.level().getEntitiesOfClass(LivingEntity.class, body.getBoundingBox().inflate(distance, 0, distance), target -> {
            Vec3 way = target.position().subtract(body.position()).multiply(1, 0, 1);
            double along = way.dot(ahead);
            Fighter other = Fighter.of(target);
            return target != body && target.isAlive() && (target == aimed || mayHit(body, target)) && along > 0 && along - target.getBbWidth() / 2 <= room && way.subtract(ahead.scale(along)).length() <= target.getBbWidth() / 2 + wide
                    && body.hasLineOfSight(target) && (other == null || !other.isUntouched() || avoids(other, body));
        });
        double first = all.stream().mapToDouble(body::distanceTo).min().orElse(0);
        return through ? all : all.stream().filter(target -> body.distanceTo(target) <= first + BEHIND).toList();
    }

    /** Someone out of reach for now: whether that is thanks to a dodge at the last moment. Never lets the blow go in. */
    private static boolean avoids(Fighter other, LivingEntity striker) {
        Evasion.avoided(other, striker);
        return false;
    }

    /** The enemies of someone within this distance that no wall hides, the nearest first. */
    public static List<LivingEntity> enemies(Fighter fighter, double around) {
        LivingEntity body = fighter.body();
        return body.level().getEntitiesOfClass(LivingEntity.class, body.getBoundingBox().inflate(around),
                other -> other != body && other.isAlive() && mayHit(body, other) && body.distanceTo(other) <= around && body.hasLineOfSight(other))
                .stream().sorted(Comparator.comparingDouble(body::distanceToSqr)).toList();
    }

    /** The enemies of someone that a place is this near to, if no wall hides them. */
    public static List<LivingEntity> near(Fighter fighter, Vec3 at, double around) {
        LivingEntity body = fighter.body();
        return body.level().getEntitiesOfClass(LivingEntity.class, AABB.ofSize(at, 2 * around, 2 * around, 2 * around),
                other -> other != body && other.isAlive() && mayHit(body, other) && other.getBoundingBox().distanceToSqr(at) <= around * around && body.hasLineOfSight(other));
    }

    /** Gives this speed to someone, as far as they let themselves be moved. */
    public static void send(LivingEntity target, Vec3 speed) {
        Aftermath.fling(target, speed);
    }

    /** Sends away the enemies of someone who stand around them. */
    public static void repel(Fighter fighter, double around, double speed) {
        LivingEntity body = fighter.body();
        for (LivingEntity target : body.level().getEntitiesOfClass(LivingEntity.class, body.getBoundingBox().inflate(around), other -> other != body && other.isAlive() && mayHit(body, other))) {
            Vec3 way = target.position().subtract(body.position()).multiply(1, 0, 1).normalize();
            Aftermath.fling(target, way.scale(speed).add(0, target.getDeltaMovement().y, 0));
        }
    }

    /** Something that flies reaches someone, as a blow would. Tells what became of it. */
    public static Defence.Outcome shoot(Fighter fighter, StrikeAction blow, LivingEntity target) {
        Fighter other = Fighter.of(target);
        Defence.Outcome outcome = other == null ? Defence.Outcome.RECEIVED : Defence.judge(other, Incoming.of(fighter.body(), blow));
        if (outcome == Defence.Outcome.DODGED) {
            Evasion.avoided(other, fighter.body());
        } else {
            cut(fighter, blow, target);
        }
        return outcome;
    }

    /** The enemies of someone around a place, standing on the same ground. */
    public static List<LivingEntity> around(Fighter fighter, Vec3 middle, double far, double high) {
        LivingEntity body = fighter.body();
        return body.level().getEntitiesOfClass(LivingEntity.class, AABB.ofSize(middle, 2 * far, 2 * high, 2 * far), other -> other != body && other.isAlive() && mayHit(body, other)
                && other.position().subtract(middle).horizontalDistance() - other.getBbWidth() / 2 <= far);
    }

    /** The blade cuts someone it went through. */
    public static void cut(Fighter fighter, StrikeAction blow, LivingEntity target) {
        if (target.isAlive() && target.level() == fighter.body().level()) {
            if (fighter.body() instanceof CombatFoe) {
                target.hurtTime = 0;
            }
            land(fighter, blow, blow.profile().movement(), target);
            if (fighter.body() instanceof CombatFoe) {
                mark(fighter.body(), fighter, blow, blow.profile().movement(), target);
            }
        }
    }

    /** What the player looks at can always be hit, as in the game; what the weapon only sweeps has to be an enemy. */
    public static LivingEntity aimed(LivingEntity body, float reach) {
        Vec3 eyes = body.getEyePosition();
        Vec3 look = body.getViewVector(1).scale(reach);
        EntityHitResult hit = body instanceof ServerPlayer ? ProjectileUtil.getEntityHitResult(body, eyes, eyes.add(look), body.getBoundingBox().expandTowards(look).inflate(1),
                other -> !other.isSpectator() && other.isPickable(), reach * reach) : null;
        Entity seen = hit == null ? null : hit.getEntity() instanceof PartEntity<?> part ? part.getParent() : hit.getEntity();
        return seen instanceof LivingEntity target ? target : null;
    }

    /** Whether someone is an enemy, for a weapon that touches all that it sweeps. */
    public static boolean mayHit(LivingEntity body, LivingEntity target) {
        return body instanceof CombatFoe foe ? foe.threatens(target)
                : body instanceof Player player && (FlameTargets.isFoe(player, target) || target instanceof CombatFoe && !player.isAlliedTo(target));
    }

    private static boolean passes(LivingEntity body, LivingEntity target, Vec3 at, float from, float to, float wide) {
        double x = at.x - body.getX();
        double z = at.z - body.getZ();
        double far = Math.sqrt(x * x + z * z);
        float half = (float) Math.atan2(target.getBbWidth() / 2, Math.max(far, 0.1)) * Mth.RAD_TO_DEG + wide;
        float bearing = Mth.wrapDegrees((float) (Mth.atan2(z, x) * Mth.RAD_TO_DEG) - 90 - body.getYRot());
        if (far - target.getBbWidth() / 2 < AGAINST && Math.abs(bearing) < 90) {
            return true;
        }
        return bearing + half >= Math.min(from, to) && bearing - half <= Math.max(from, to);
    }

    /** @param movement what the striker is seen doing */
    private static void land(Fighter fighter, StrikeAction blow, String movement, LivingEntity target) {
        if (fighter.body() instanceof CombatFoe foe) {
            foe.hit(target, blow);
            return;
        }
        if (fighter.body() instanceof ServerPlayer player) {
            attack(player, fighter, blow, movement, target);
        }
    }

    /** Shows to all around what the weapon did to someone, if it hurt them. */
    private static void mark(LivingEntity striker, Fighter fighter, StrikeAction blow, String movement, LivingEntity target) {
        if (target.hurtTime > 0 || !target.isAlive()) {
            CTDNetworking.sendNear((ServerLevel) striker.level(), target.position(), SEEN, new SlashMarkPayload(target.getId(), striker.getId(), fighter.style() + "/" + movement, blow.profile().posture() >= GREAT));
        }
    }

    private static void follow(Fighter striker, StrikeAction blow, LivingEntity target) {
        if ((target.hurtTime > 0 || !target.isAlive()) && !blow.hasMet(target) && !(striker.action() instanceof ExecutionAction)) {
            Deeds.tell(striker.body(), Deed.LAND, target, blow);
            Aftermath.of(striker, blow, target);
            if (striker.boon() != null) {
                striker.boon().landed(striker, blow, target);
            }
        }
    }

    /** A creature that fights hurts someone: they may guard, deflect or dodge it as any blow. */
    public static void wound(Fighter striker, StrikeAction blow, LivingEntity target, DamageSource source, float damage) {
        target.invulnerableTime = 0;
        target.hurtTime = 0;
        striker.setLanding(blow);
        try {
            target.hurt(source, damage);
            follow(striker, blow, target);
        } finally {
            striker.setLanding(null);
        }
    }

    /** The weapon goes through someone broken: nothing stops it. */
    public static void execute(Fighter fighter, LivingEntity victim, ExecutionProfile profile) {
        LivingEntity body = fighter.body();
        if (!victim.isAlive() || victim.level() != body.level() || body.distanceTo(victim) > profile.reach() + 1 || fighter.rules() == null) {
            return;
        }
        victim.invulnerableTime = 0;
        // before the blow: the fall it may bring is that of an execution
        Deeds.tell(body, Deed.EXECUTE, victim);
        land(fighter, new StrikeAction(fighter.rules().heavy(), Signal.GOLD, StrikeAction.Hold.NONE, 1, 0), profile.movement(), victim);
        Vec3 at = victim.position().add(0, victim.getBbHeight() * 0.65, 0);
        Impact.EXECUTION.tell(body, victim);
        ServerLevel level = (ServerLevel) body.level();
        level.playSound(null, at.x, at.y, at.z, SoundEvents.TRIDENT_HIT, body.getSoundSource(), 1, 0.6f);
        level.playSound(null, at.x, at.y, at.z, SoundEvents.PLAYER_ATTACK_CRIT, body.getSoundSource(), 1, 0.7f);
        level.sendParticles(ParticleTypes.CRIT, at.x, at.y, at.z, SPARKS, 0.15, 0.2, 0.15, 0.6);
    }

    private static void attack(ServerPlayer player, Fighter fighter, StrikeAction blow, String movement, LivingEntity target) {
        if (target.invulnerableTime > HURT_AGAIN && target.getLastHurtByMob() == player) {
            target.invulnerableTime = HURT_AGAIN;
        }
        // a whole blow of the weapon, as the game gives it: enchantments, critical hits, wear of the weapon
        ((LivingEntityAccessor) player).ctdmod$setAttackStrengthTicker(RESTED);
        fighter.setLanding(blow);
        try {
            target.hurtTime = 0;
            player.attack(target);
            mark(player, fighter, blow, movement, target);
            follow(fighter, blow, target);
        } finally {
            fighter.setLanding(null);
        }
    }
}
