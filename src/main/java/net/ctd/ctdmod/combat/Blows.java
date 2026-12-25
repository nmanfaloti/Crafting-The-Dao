package net.ctd.ctdmod.combat;

import java.util.List;
import java.util.Set;

import net.ctd.ctdmod.alchemy.flame.FlameTargets;
import net.ctd.ctdmod.combat.action.StrikeAction;
import net.ctd.ctdmod.combat.foe.CombatFoe;
import net.ctd.ctdmod.combat.style.StrikeProfile;
import net.ctd.ctdmod.mixin.LivingEntityAccessor;
import net.ctd.ctdmod.network.CTDNetworking;
import net.ctd.ctdmod.network.SlashMarkPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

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
        LivingEntity aimed = aimed(body, profile.reach());
        List<LivingEntity> near = body.level().getEntitiesOfClass(LivingEntity.class, body.getBoundingBox().inflate(profile.reach()),
                target -> target != body && target.isAlive() && !struck.contains(target) && (target == aimed || mayHit(body, target)));
        for (LivingEntity target : near) {
            if (body.isPassengerOfSameVehicle(target)) {
                continue;
            }
            AABB box = target.getBoundingBox();
            if (box.distanceToSqr(eyes) <= Mth.square(profile.reach()) && passes(body, target, from, to, profile.wide()) && body.hasLineOfSight(target)) {
                struck.add(target);
                land(fighter, blow, target);
            }
        }
    }

    /** What the player looks at can always be hit, as in the game; what the weapon only sweeps has to be an enemy. */
    private static LivingEntity aimed(LivingEntity body, float reach) {
        Vec3 eyes = body.getEyePosition();
        Vec3 look = body.getViewVector(1).scale(reach);
        EntityHitResult hit = body instanceof ServerPlayer ? ProjectileUtil.getEntityHitResult(body, eyes, eyes.add(look), body.getBoundingBox().expandTowards(look).inflate(1),
                other -> !other.isSpectator() && other.isPickable(), reach * reach) : null;
        return hit != null && hit.getEntity() instanceof LivingEntity target ? target : null;
    }

    private static boolean mayHit(LivingEntity body, LivingEntity target) {
        return body instanceof CombatFoe foe ? foe.threatens(target)
                : body instanceof ServerPlayer player && (FlameTargets.isFoe(player, target) || target instanceof CombatFoe && !player.isAlliedTo(target));
    }

    private static boolean passes(LivingEntity body, LivingEntity target, float from, float to, float wide) {
        double x = target.getX() - body.getX();
        double z = target.getZ() - body.getZ();
        double far = Math.sqrt(x * x + z * z);
        float half = (float) Math.atan2(target.getBbWidth() / 2, Math.max(far, 0.1)) * Mth.RAD_TO_DEG + wide;
        float bearing = Mth.wrapDegrees((float) (Mth.atan2(z, x) * Mth.RAD_TO_DEG) - 90 - body.getYRot());
        if (far - target.getBbWidth() / 2 < AGAINST && Math.abs(bearing) < 90) {
            return true;
        }
        return bearing + half >= Math.min(from, to) && bearing - half <= Math.max(from, to);
    }

    private static void land(Fighter fighter, StrikeAction blow, LivingEntity target) {
        if (fighter.body() instanceof CombatFoe foe) {
            foe.hit(target, blow);
            return;
        }
        if (!(fighter.body() instanceof ServerPlayer player)) {
            return;
        }
        if (target.invulnerableTime > HURT_AGAIN && target.getLastHurtByMob() == player) {
            target.invulnerableTime = HURT_AGAIN;
        }
        // a whole blow of the weapon, as the game gives it: enchantments, critical hits, wear of the weapon
        ((LivingEntityAccessor) player).ctdmod$setAttackStrengthTicker(RESTED);
        fighter.setLanding(blow);
        try {
            target.hurtTime = 0;
            player.attack(target);
            if (target.hurtTime > 0 || !target.isAlive()) {
                CTDNetworking.sendNear(player.serverLevel(), target.position(), SEEN, new SlashMarkPayload(target.getId(), blow.profile().posture() >= GREAT));
            }
        } finally {
            fighter.setLanding(null);
        }
    }
}
