package net.ctd.ctdmod.formation.fusion;

import net.ctd.ctdmod.core.definition.CTDEntities;
import net.ctd.ctdmod.formation.FormationServant;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.MoveTowardsRestrictionGoal;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;

import javax.annotation.Nullable;

/** An enemy of a {@link BloodArmyPower} who rose again to serve it. It keeps their look and their size. */
public final class BloodWarrior extends FormationServant {
    /** How long it takes to rise, and to fall at the end. */
    public static final int RISE_TICKS = 30;
    private static final int FALL_TICKS = 15;
    private static final double SPEED = 0.3;
    private static final double VIEW = 48;
    private static final double CHASE_SPEED = 1.1;
    /** How far from the seal it stays without an enemy, in blocks. */
    private static final int HOME_RANGE = 6;

    private static final EntityDataAccessor<CompoundTag> LOOK =
            SynchedEntityData.defineId(BloodWarrior.class, EntityDataSerializers.COMPOUND_TAG);
    private static final EntityDataAccessor<Float> BODY_WIDTH =
            SynchedEntityData.defineId(BloodWarrior.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> BODY_HEIGHT =
            SynchedEntityData.defineId(BloodWarrior.class, EntityDataSerializers.FLOAT);
    /** When it began to rise, and when it is gone. */
    private static final EntityDataAccessor<Long> BORN =
            SynchedEntityData.defineId(BloodWarrior.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Long> END =
            SynchedEntityData.defineId(BloodWarrior.class, EntityDataSerializers.LONG);

    /** On the server. */
    @Nullable
    private BloodArmy army;

    public BloodWarrior(EntityType<? extends BloodWarrior> type, Level level) {
        super(type, level);
    }

    BloodWarrior(ServerLevel level, BloodArmy army, LivingEntity dead, float health, long ticks) {
        this(CTDEntities.BLOOD_WARRIOR.get(), level);
        this.army = army;
        entityData.set(LOOK, EntityLook.of(dead));
        entityData.set(BODY_WIDTH, dead.getBbWidth());
        entityData.set(BODY_HEIGHT, dead.getBbHeight());
        entityData.set(BORN, level.getGameTime());
        entityData.set(END, level.getGameTime() + ticks);
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(health);
        setHealth(health);
        moveTo(dead.position());
        setYRot(dead.getYRot());
        yBodyRot = dead.yBodyRot;
        yHeadRot = dead.yHeadRot;
        restrictTo(BlockPos.containing(army.home()), HOME_RANGE);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes().add(Attributes.MOVEMENT_SPEED, SPEED).add(Attributes.FOLLOW_RANGE, VIEW)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.5).add(Attributes.STEP_HEIGHT, 1);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(LOOK, new CompoundTag());
        builder.define(BODY_WIDTH, EntityType.ZOMBIE.getWidth());
        builder.define(BODY_HEIGHT, EntityType.ZOMBIE.getHeight());
        builder.define(BORN, 0L);
        builder.define(END, 0L);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (key == BODY_WIDTH || key == BODY_HEIGHT) {
            refreshDimensions();
        }
    }

    @Override
    protected EntityDimensions getDefaultDimensions(Pose pose) {
        return EntityDimensions.scalable(entityData.get(BODY_WIDTH), entityData.get(BODY_HEIGHT));
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new MeleeAttackGoal(this, CHASE_SPEED, true));
        goalSelector.addGoal(2, new MoveTowardsRestrictionGoal(this, 1));
    }

    /** What the enemy it was looked like. */
    public CompoundTag look() {
        return entityData.get(LOOK);
    }

    /** How much it stands up, from 0 to 1. */
    public float risen(float partialTick) {
        float time = level().getGameTime() + partialTick;
        return Mth.clamp(Math.min((time - entityData.get(BORN)) / RISE_TICKS,
                (entityData.get(END) - time) / FALL_TICKS), 0, 1);
    }

    boolean isGone() {
        return isRemoved() || isDeadOrDying();
    }

    /** Falls now. */
    void leave() {
        entityData.set(END, Math.min(entityData.get(END), level().getGameTime() + FALL_TICKS));
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide() && (army == null || level().getGameTime() >= entityData.get(END))) {
            discard();
        }
    }

    @Override
    protected boolean isImmobile() {
        return super.isImmobile() || risen(0) < 1;
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        if (army == null || !(target instanceof LivingEntity enemy) || !army.isEnemy(enemy)) {
            return false;
        }
        army.strike(this, enemy);
        return true;
    }

    /** Only its enemies can hurt it, and not while it rises. */
    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (level().isClientSide() || army == null) {
            return false;
        }
        boolean protectedNow = risen(0) < 1
                || source.getEntity() instanceof LivingEntity attacker && !army.isEnemy(attacker);
        return (!protectedNow || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) && super.hurt(source, amount);
    }

    @Override
    protected void tickDeath() {
        if (level() instanceof ServerLevel level) {
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK,
                    Blocks.REDSTONE_BLOCK.defaultBlockState()), getX(), getY(0.5), getZ(), 50, getBbWidth() / 3,
                    getBbHeight() / 4, getBbWidth() / 3, 0.1);
            remove(RemovalReason.KILLED);
        }
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.HONEY_BLOCK_HIT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.HONEY_BLOCK_BREAK;
    }
}
