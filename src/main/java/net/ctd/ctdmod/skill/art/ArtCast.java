package net.ctd.ctdmod.skill.art;

import org.jetbrains.annotations.Nullable;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.combat.Blows;
import net.ctd.ctdmod.combat.Defence;
import net.ctd.ctdmod.combat.Defence.Outcome;
import net.ctd.ctdmod.combat.Fighter;
import net.ctd.ctdmod.combat.Incoming;
import net.ctd.ctdmod.combat.Signal;
import net.ctd.ctdmod.skill.art.shape.GroundPath;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.Vec3;

/** A {@link QiArt} let loose by someone: whom it may touch, and what it does to them. On the server only. */
public final class ArtCast {
    private static final ResourceKey<DamageType> DAMAGE = ResourceKey.create(Registries.DAMAGE_TYPE, ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "qi_art"));

    /** How far under the place aimed at the ground is looked for, in blocks. */
    private static final double DROPS = 24;
    /** What a guard leaves of an art that a weapon does not stop. */
    private static final float HALF = 0.5f;

    private final LivingEntity author;
    private final QiArt art;
    private final int rank;
    private final Runnable served;
    private boolean serves;

    ArtCast(LivingEntity author, QiArt art, int rank, Runnable served) {
        this.author = author;
        this.art = art;
        this.rank = rank;
        this.served = served;
    }

    public LivingEntity author() {
        return author;
    }

    public ArtColor color() {
        return art.color();
    }

    public ServerLevel level() {
        return (ServerLevel) author.level();
    }

    /** Where its author looks, level. */
    public Vec3 heading() {
        return Vec3.directionFromRotation(0, author.getYRot());
    }

    /** What it looks like: the clients know how to draw it. */
    public String look() {
        return art.look();
    }

    @Nullable
    private LivingEntity target(float range) {
        return author instanceof Mob mob ? mob.getTarget() : Fighter.of(author) == null ? null : Fighter.of(author).sighted(range);
    }

    /** Those that its author fights within reach, whom they aim at first. */
    public List<LivingEntity> prey(float range) {
        LivingEntity target = target(range);
        List<LivingEntity> prey = new ArrayList<>(level().getEntitiesOfClass(LivingEntity.class, author.getBoundingBox().inflate(range), one -> one != target && mayTouch(one) && isFought(one)));
        prey.removeIf(one -> one.distanceTo(author) > range);
        prey.sort(Comparator.comparingDouble(author::distanceToSqr));
        if (target != null && mayTouch(target)) {
            prey.addFirst(target);
        }
        return prey;
    }

    private boolean isFought(LivingEntity one) {
        return one instanceof Mob mob ? mob.getTarget() == author : author instanceof Mob && one instanceof Player;
    }

    /** The place its author means, on the ground: that of whom they fight, or where they look. */
    public Vec3 aim(float range) {
        LivingEntity target = target(range);
        Vec3 aimed;
        if (target != null) {
            aimed = target.position();
        } else {
            Vec3 eyes = author.getEyePosition();
            aimed = level().clip(new ClipContext(eyes, eyes.add(author.getLookAngle().scale(range)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, author)).getLocation();
        }
        Vec3 off = aimed.subtract(author.position());
        double far = off.horizontalDistance();
        return GroundPath.ground(level(), far > range ? author.position().add(off.scale(range / far)) : aimed, DROPS);
    }

    public boolean mayTouch(LivingEntity target) {
        return target != author && target.isAlive() && !target.isSpectator() && !author.isPassengerOfSameVehicle(target) && Blows.mayHit(author, target);
    }

    /**
     * It reaches someone.
     *
     * @param from  where it comes from, for a weapon to be put in its way
     * @param share of its strength
     */
    public Outcome touch(LivingEntity target, Vec3 from, float share) {
        Fighter fighter = Fighter.of(target);
        Outcome outcome = fighter == null ? Outcome.RECEIVED
                : Defence.receive(fighter, new Incoming(author, from, Signal.NONE, art.posture() * share, art.ward().yieldsToWeapons(), true));
        if (outcome == Outcome.DODGED || outcome == Outcome.DEFLECTED && art.ward() == Ward.WEAPON) {
            return outcome;
        }
        boolean guards = outcome != Outcome.RECEIVED;
        float guarded = !guards ? 1 : art.ward() == Ward.GUARD ? HALF : fighter.rules() != null ? fighter.rules().guard().damage() : 1;
        float damage = art.damage(rank) * share * guarded * (target instanceof Player ? art.players() : 1);
        if (damage > 0) {
            target.invulnerableTime = 0;
            // the source tells no place: the defence above has already judged it
            boolean hurt = target.hurt(new DamageSource(target.damageSources().source(DAMAGE).typeHolder(), null, author), damage);
            if (hurt && !guards) {
                art.ail().ifPresent(ail -> target.addEffect(new MobEffectInstance(ail), author));
            }
        }
        if (!serves) {
            serves = true;
            served.run();
        }
        return guards ? Outcome.GUARDED : outcome;
    }
}
