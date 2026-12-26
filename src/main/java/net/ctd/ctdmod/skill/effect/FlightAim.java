package net.ctd.ctdmod.skill.effect;

import java.util.Comparator;

import org.jetbrains.annotations.Nullable;

import net.ctd.ctdmod.combat.Blows;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Whom something that flies for a player is after: chosen with their eyes, then kept. On the server only. */
final class FlightAim {
    /** Someone who goes farther than this in a tick did not walk there, in blocks. */
    private static final double LEAP = 2;
    /** Nobody knows where someone will be later than this, in ticks. */
    private static final double FORESEES = 10;

    private final ServerPlayer owner;
    private final GuidedSword.Aim rules;
    private final double range;
    @Nullable
    private LivingEntity target;
    /** What is right under the middle of the view. */
    private HitResult seen;
    private int age;
    /** Ticks since its owner looks elsewhere, and since the target is hidden. */
    private int away;
    private int hidden;
    /** A peaceful one that came under the eyes, and since when, in ticks. */
    @Nullable
    private LivingEntity other;
    private int since;
    /** Where the target was, and how it moves. */
    private Vec3 was = Vec3.ZERO;
    private Vec3 speed = Vec3.ZERO;

    FlightAim(ServerPlayer owner, GuidedSword.Aim rules, double range) {
        this.owner = owner;
        this.rules = rules;
        this.range = range;
        seen = look();
    }

    @Nullable
    LivingEntity target() {
        return target;
    }

    HitResult seen() {
        return seen;
    }

    /** Where something this fast meets the target. */
    Vec3 meets(Vec3 from, double fast) {
        Vec3 middle = target.getBoundingBox().getCenter();
        return middle.add(speed.scale(Math.min(FORESEES, middle.distanceTo(from) / fast)));
    }

    /** At each tick. */
    void tick() {
        age++;
        seen = look();
        LivingEntity under = seen instanceof EntityHitResult hit ? (LivingEntity) hit.getEntity() : null;
        if (target != null && !keeps(under)) {
            take(null);
        }
        if (under != null && under != target) {
            since = under == other ? since + 1 : 1;
            other = under;
            if (target == null || Blows.mayHit(owner, under) || since >= rules.passer()) {
                take(under);
            }
        } else {
            other = null;
        }
        if (target == null && age % rules.search() == 0) {
            take(nearest());
        }
        follow();
    }

    private void take(@Nullable LivingEntity chosen) {
        target = chosen;
        other = null;
        away = 0;
        hidden = 0;
        speed = Vec3.ZERO;
        was = chosen == null ? Vec3.ZERO : chosen.position();
    }

    private void follow() {
        if (target != null) {
            Vec3 step = target.position().subtract(was);
            speed = step.length() > LEAP ? Vec3.ZERO : step;
            was = target.position();
        }
    }

    private boolean keeps(@Nullable LivingEntity under) {
        if (!mayAim(target) || !isNear(target)) {
            return false;
        }
        if (under == target) {
            away = 0;
            hidden = 0;
            return true;
        }
        away = off(target) > rules.lost() ? away + 1 : 0;
        if (age % rules.sight() == 0) {
            hidden = owner.hasLineOfSight(target) ? 0 : hidden + rules.sight();
        }
        return away < rules.away() && hidden < rules.hidden();
    }

    private HitResult look() {
        return ProjectileUtil.getHitResultOnViewVector(owner, found -> found instanceof LivingEntity living && living.isPickable() && mayAim(living), range);
    }

    /** The enemy nearest to the middle of the view, if it is near enough to it. */
    @Nullable
    private LivingEntity nearest() {
        return owner.level().getEntitiesOfClass(LivingEntity.class, owner.getBoundingBox().inflate(range), found -> Blows.mayHit(owner, found) && mayAim(found) && isNear(found)
                && !found.isInvisibleTo(owner) && off(found) <= rules.near()).stream().sorted(Comparator.comparingDouble(this::off)).filter(owner::hasLineOfSight).findFirst().orElse(null);
    }

    private boolean isNear(LivingEntity found) {
        return found.getBoundingBox().distanceToSqr(owner.getEyePosition()) <= range * range;
    }

    /** From the middle of the view to the edge of someone, in degrees. */
    private double off(LivingEntity found) {
        Vec3 eyes = owner.getEyePosition();
        Vec3 look = owner.getLookAngle();
        AABB box = found.getBoundingBox();
        Vec3 beside = eyes.add(look.scale(Math.max(0, box.getCenter().subtract(eyes).dot(look))));
        Vec3 way = new Vec3(Mth.clamp(beside.x, box.minX, box.maxX), Mth.clamp(beside.y, box.minY, box.maxY), Mth.clamp(beside.z, box.minZ, box.maxZ)).subtract(eyes);
        return way.lengthSqr() < 1e-6 ? 0 : Math.acos(Mth.clamp(way.normalize().dot(look), -1, 1)) * Mth.RAD_TO_DEG;
    }

    /** Whether they can be chosen, peaceful or not. */
    private boolean mayAim(LivingEntity found) {
        return found != owner && found.isAlive() && !found.isRemoved() && found.level() == owner.level() && !found.isSpectator() && !(found instanceof ArmorStand) && !isSpared(owner, found);
    }

    /** Those that nothing of a player ever touches: their friends, the animals they tamed, and what they ride. */
    static boolean isSpared(ServerPlayer owner, Entity found) {
        return found instanceof Player player ? !owner.canHarmPlayer(player)
                : owner.isAlliedTo(found) || found instanceof OwnableEntity pet && owner.getUUID().equals(pet.getOwnerUUID()) || owner.isPassengerOfSameVehicle(found);
    }
}
