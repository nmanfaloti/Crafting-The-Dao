package net.ctd.ctdmod.alchemy.flame;

import java.util.Comparator;
import java.util.List;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Whom a flame attacks. It burns all around its owner, so it must spare friends, pets and cattle. */
public final class FlameTargets {
    /** Ticks during which whoever the owner has just hit is an enemy. */
    private static final int GRUDGE = 200;
    /** Enemies this much higher or lower than the centre are out of reach, in blocks. */
    private static final double HEIGHT = 4;
    /** The widest attacks also reach this share of their radius up and down. */
    private static final double TALL = 0.5;
    /** Height above its centre from which an attack looks for its targets. */
    private static final double EYES = 1;

    private FlameTargets() {
    }

    /**
     * Monsters, the other players, and whoever is fighting the owner. Between players the game decides, as for any blow:
     * those of a same team are spared if it forbids friendly fire ({@code /team modify <team> friendlyFire false}).
     */
    public static boolean isFoe(Player owner, LivingEntity target) {
        return canHarm(owner, target) && isHostile(owner, target);
    }

    private static boolean canHarm(Player owner, LivingEntity target) {
        return target != owner && target.isAlive() && !target.isSpectator()
                && (target instanceof Player other ? owner.canHarmPlayer(other) : !owner.isAlliedTo(target));
    }

    private static boolean isHostile(Player owner, LivingEntity target) {
        return target instanceof Player || target instanceof Enemy || target instanceof Mob mob && mob.getTarget() == owner || owner.getLastHurtByMob() == target
                || owner.getLastHurtMob() == target && owner.tickCount - owner.getLastHurtMobTimestamp() < GRUDGE;
    }

    /** The enemies within this distance that no wall hides, the nearest first. Whoever this attack has struck stays one until it ends. */
    public static List<LivingEntity> around(FlameEntity source, Player owner, Vec3 centre, double radius) {
        return aroundTall(source, owner, centre, radius, EYES);
    }

    /** As {@link #around}, for something this high: what it sees from its top counts too. */
    public static List<LivingEntity> aroundTall(FlameEntity source, Player owner, Vec3 centre, double radius, double top) {
        double height = Math.max(HEIGHT, radius * TALL);
        List<LivingEntity> foes = source.level().getEntitiesOfClass(LivingEntity.class, AABB.ofSize(centre, radius * 2, height * 2, radius * 2),
                target -> canHarm(owner, target) && (isHostile(owner, target) || source.hasStruck(target)) && target.position().subtract(centre).horizontalDistance() <= radius
                        && (sees(source, centre.add(0, EYES, 0), target) || top > EYES && sees(source, centre.add(0, top, 0), target)));
        foes.sort(Comparator.comparingDouble(target -> target.distanceToSqr(centre)));
        return foes;
    }

    private static boolean sees(FlameEntity source, Vec3 from, LivingEntity target) {
        return source.level().clip(new ClipContext(from, target.getBoundingBox().getCenter(), ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE, source)).getType() == HitResult.Type.MISS;
    }
}
