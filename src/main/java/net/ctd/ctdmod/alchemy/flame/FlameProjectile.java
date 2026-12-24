package net.ctd.ctdmod.alchemy.flame;

import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.alchemy.AlchemyFlame;
import net.ctd.ctdmod.core.definition.CTDEntities;
import net.ctd.ctdmod.core.definition.CTDRegistries;
import net.ctd.ctdmod.network.CTDNetworking;
import net.ctd.ctdmod.network.FlameBurstPayload;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** A flame thrown by a player (see {@link FlameAttack}). What it hits is decided by the server. */
public class FlameProjectile extends Projectile {
    public static final ResourceKey<DamageType> DAMAGE = ResourceKey.create(Registries.DAMAGE_TYPE,
            ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "flame"));
    private static final EntityDataAccessor<String> FLAME = SynchedEntityData.defineId(FlameProjectile.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Float> POWER = SynchedEntityData.defineId(FlameProjectile.class, EntityDataSerializers.FLOAT);
    private static final String FLAME_TAG = "Flame";
    private static final String POWER_TAG = "Power";
    /** How far a homing flame notices enemies, in blocks. */
    private static final double SCENT = 16;
    /** Distance from the eyes to where it appears. */
    private static final double START = 0.8;
    /** Radius of the burst that is only for show, when the attack has none. */
    private static final float SHOWN_BURST = 0.8f;

    private final Set<Integer> alreadyHit = new HashSet<>();

    public FlameProjectile(EntityType<? extends FlameProjectile> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    static void launch(ServerPlayer owner, Holder.Reference<AlchemyFlame> flame, FlameAttack attack, float power) {
        FlameProjectile thrown = new FlameProjectile(CTDEntities.FLAME_PROJECTILE.get(), owner.level());
        thrown.setOwner(owner);
        thrown.entityData.set(FLAME, flame.key().location().toString());
        thrown.entityData.set(POWER, power);
        Vec3 look = owner.getLookAngle();
        thrown.setPos(owner.getEyePosition().add(look.scale(START)).subtract(0, thrown.getBbHeight() / 2, 0));
        thrown.setDeltaMovement(look.scale(attack.speed()));
        owner.level().addFreshEntity(thrown);
        owner.level().playSound(null, owner.blockPosition(), SoundEvents.BLAZE_SHOOT, SoundSource.PLAYERS, 0.8f, Mth.lerp(power, 1.4f, 0.8f));
    }

    public Optional<Holder.Reference<AlchemyFlame>> flame() {
        ResourceLocation id = ResourceLocation.tryParse(entityData.get(FLAME));
        return id == null ? Optional.empty() : registryAccess().registryOrThrow(CTDRegistries.ALCHEMY_FLAME).getHolder(id);
    }

    /** Share of the flame's full power, 0 to 1. */
    public float power() {
        return entityData.get(POWER);
    }

    private Optional<FlameAttack> attack() {
        return flame().flatMap(flame -> flame.value().carried()).flatMap(AlchemyFlame.Carried::attack);
    }

    public Vec3 middle() {
        return position().add(0, getBbHeight() / 2, 0);
    }

    // FLIGHT

    @Override
    public void tick() {
        super.tick();
        Optional<FlameAttack> attack = attack();
        if (attack.isEmpty()) {
            if (!level().isClientSide()) {
                discard();
            }
            return;
        }
        Vec3 step = getDeltaMovement();
        if (level() instanceof ServerLevel level) {
            if (tickCount > attack.get().lifetime()) {
                burst(level, middle(), attack.get());
                return;
            }
            step = steer(level, step, attack.get());
            if (strike(level, step, attack.get())) {
                return;
            }
        }
        setPos(position().add(step));
        setDeltaMovement(step.subtract(0, attack.get().gravity(), 0));
    }

    /** Turns a homing flame towards the nearest enemy in front of it. */
    private Vec3 steer(ServerLevel level, Vec3 step, FlameAttack attack) {
        if (attack.homing() == 0) {
            return step;
        }
        Vec3 from = middle();
        return level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(SCENT), prey -> prey instanceof Enemy && canHitEntity(prey)
                        && step.dot(prey.getBoundingBox().getCenter().subtract(from)) > 0).stream()
                .min(Comparator.comparingDouble(this::distanceToSqr))
                .map(prey -> step.normalize().lerp(prey.getBoundingBox().getCenter().subtract(from).normalize(), attack.homing())
                        .normalize().scale(attack.speed()))
                .orElse(step);
    }

    /**
     * Hits what is on the way of this step.
     *
     * @return whether the flame is spent
     */
    private boolean strike(ServerLevel level, Vec3 step, FlameAttack attack) {
        Vec3 from = middle();
        HitResult wall = level.clip(new ClipContext(from, from.add(step), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        Vec3 to = wall.getLocation();
        List<LivingEntity> targets = level.getEntitiesOfClass(LivingEntity.class, new AABB(from, to).inflate(attack.size() + 1),
                target -> canHitEntity(target) && !alreadyHit.contains(target.getId())
                        && touches(target.getBoundingBox().inflate(attack.size()), from, to));
        targets.sort(Comparator.comparingDouble(target -> target.distanceToSqr(from)));
        for (LivingEntity target : targets) {
            if (!attack.piercing()) {
                Vec3 at = target.getBoundingBox().inflate(attack.size()).clip(from, to).orElse(from);
                if (attack.burst() == 0) {
                    hit(level, target, attack, step);
                }
                burst(level, at, attack);
                return true;
            }
            hit(level, target, attack, step);
        }
        if (wall.getType() != HitResult.Type.MISS) {
            burst(level, to, attack);
            return true;
        }
        return false;
    }

    private static boolean touches(AABB box, Vec3 from, Vec3 to) {
        return box.contains(from) || box.clip(from, to).isPresent();
    }

    private void hit(ServerLevel level, LivingEntity target, FlameAttack attack, Vec3 push) {
        alreadyHit.add(target.getId());
        Entity owner = getOwner();
        DamageSource source = level.damageSources().source(DAMAGE, this, owner);
        if (!target.hurt(source, attack.damage() * power())) {
            return;
        }
        if (attack.knockback() > 0) {
            target.knockback(attack.knockback() * power(), -push.x, -push.z);
        }
        for (MobEffectInstance effect : attack.effects()) {
            target.addEffect(new MobEffectInstance(effect.getEffect(), Math.max(1, Math.round(effect.getDuration() * power())),
                    effect.getAmplifier()), owner);
        }
    }

    /** The end of the flame, which may hurt around. */
    private void burst(ServerLevel level, Vec3 at, FlameAttack attack) {
        if (attack.burst() > 0) {
            double reach = attack.burst();
            for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, AABB.ofSize(at, reach * 2, reach * 2, reach * 2),
                    target -> canHitEntity(target) && target.getBoundingBox().distanceToSqr(at) <= reach * reach && sees(level, at, target))) {
                hit(level, target, attack, target.position().subtract(at));
            }
        }
        float shown = attack.burst() > 0 ? attack.burst() : SHOWN_BURST;
        flame().ifPresent(flame -> CTDNetworking.sendNear(level, at, FlameBurstPayload.RADIUS,
                new FlameBurstPayload(at, flame.key().location(), power(), shown)));
        level.playSound(null, at.x, at.y, at.z, SoundEvents.FIREWORK_ROCKET_LARGE_BLAST, SoundSource.PLAYERS, 1, Mth.lerp(power(), 1.2f, 0.7f));
        discard();
    }

    private boolean sees(ServerLevel level, Vec3 at, LivingEntity target) {
        Vec3 inside = target.getBoundingBox().getCenter();
        return level.clip(new ClipContext(at.lerp(inside, 0.05), inside, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this))
                .getType() == HitResult.Type.MISS;
    }

    @Override
    protected boolean canHitEntity(Entity target) {
        Entity owner = getOwner();
        return target.isAlive() && !target.isSpectator() && target.canBeHitByProjectile() && target != owner
                && (owner == null || !owner.isAlliedTo(target) && !owner.isPassengerOfSameVehicle(target));
    }

    // SAVE AND SYNC

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(FLAME, "");
        builder.define(POWER, 1f);
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putString(FLAME_TAG, entityData.get(FLAME));
        tag.putFloat(POWER_TAG, power());
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        entityData.set(FLAME, tag.getString(FLAME_TAG));
        entityData.set(POWER, tag.getFloat(POWER_TAG));
    }
}
