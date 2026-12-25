package net.ctd.ctdmod.formation.puppet;

import java.util.Map;
import java.util.WeakHashMap;

import javax.annotation.Nullable;

import net.ctd.ctdmod.core.definition.CTDEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.ByIdMap;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.OpenDoorGoal;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * A warrior of stone and clay that guards a formation. It belongs to its {@link PuppetArmy}, which makes it again when
 * needed: it is never saved.
 */
public final class StonePuppet extends PathfinderMob {
    /** What it does now, apart from walking and fighting. */
    public enum State {
        RISING, AWAKE, STATUE, SINKING
    }

    /** Height for which its body is made, in blocks. The one it has must be under 2 to go through doors. */
    public static final float NORMAL_SIZE = 2;
    public static final float WIDTH = 0.9f;
    public static final float HEIGHT = 1.95f;
    /** How long it takes to come out of the ground, or to go back into it. */
    public static final int MOVE_TICKS = 25;
    /** How long a hit lasts, and when it hurts. */
    public static final int SWING_TICKS = 14;
    public static final int IMPACT_TICK = 5;
    private static final byte EVENT_SWING = 4;

    private static final double SPEED = 0.28;
    private static final double VIEW = 48;
    /** After the last hit given or taken, in ticks. */
    private static final int FIGHT_TICKS = 100;
    /** How long it leaves alone an enemy it could not reach. */
    private static final int IGNORE_TICKS = 200;
    private static final float REACH_HEIGHT = 0.5f;
    private static final double DUST_SPREAD = 0.4;

    private static final EntityDataAccessor<Byte> STATE =
            SynchedEntityData.defineId(StonePuppet.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<BlockPos> CORE =
            SynchedEntityData.defineId(StonePuppet.class, EntityDataSerializers.BLOCK_POS);

    /** On the server. */
    @Nullable
    private PuppetArmy army;
    private int index;
    /** Whether it goes back into the ground for good. */
    private boolean leaving;
    private long lastFight = Long.MIN_VALUE / 2;
    private final Map<LivingEntity, Long> ignored = new WeakHashMap<>();

    /** Ticks since its state changed. */
    private int stateTicks;
    /** Ticks since it began to hit, or {@link #SWING_TICKS} when it does not. */
    private int swingTicks = SWING_TICKS;

    public StonePuppet(EntityType<? extends StonePuppet> type, Level level) {
        super(type, level);
        if (getNavigation() instanceof GroundPathNavigation walk) {
            walk.setCanOpenDoors(true);
            walk.setCanFloat(true);
        }
    }

    StonePuppet(ServerLevel level, PuppetArmy army, int index, Vec3 place) {
        this(CTDEntities.STONE_PUPPET.get(), level);
        this.army = army;
        this.index = index;
        entityData.set(CORE, army.core());
        riseAt(place);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes().add(Attributes.MOVEMENT_SPEED, SPEED).add(Attributes.FOLLOW_RANGE, VIEW)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1).add(Attributes.STEP_HEIGHT, 1);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(STATE, (byte) State.RISING.ordinal());
        builder.define(CORE, BlockPos.ZERO);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new OpenDoorGoal(this, true));
        goalSelector.addGoal(2, new PuppetGuardGoal(this));
    }

    // STATE

    public State state() {
        return ByIdMap.continuous(State::ordinal, State.values(), ByIdMap.OutOfBoundsStrategy.ZERO)
                .apply(entityData.get(STATE));
    }

    private void setState(State state) {
        entityData.set(STATE, (byte) state.ordinal());
        stateTicks = 0;
        if (state != State.AWAKE) {
            getNavigation().stop();
            setTarget(null);
        }
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (key == STATE && level().isClientSide()) {
            stateTicks = 0;
        }
    }

    /** How much of it is out of the ground, from 0 to 1. */
    public float risen(float partialTick) {
        float progress = Mth.clamp((stateTicks + partialTick) / MOVE_TICKS, 0, 1);
        return switch (state()) {
            case RISING -> progress;
            case SINKING -> 1 - progress;
            default -> 1;
        };
    }

    /** Ticks since it began to hit, or {@link #SWING_TICKS} when it does not. */
    public float swingTime(float partialTick) {
        return Math.min(SWING_TICKS, swingTicks + partialTick);
    }

    private void riseAt(Vec3 place) {
        moveTo(place);
        setDeltaMovement(Vec3.ZERO);
        setState(State.RISING);
    }

    void becomeStatue() {
        setState(State.STATUE);
    }

    void wake() {
        setState(State.AWAKE);
    }

    /** Goes back into the ground for good. */
    void leave() {
        leaving = true;
        setState(State.SINKING);
    }

    /** Goes into the ground, to come out near the centre. */
    void goHome() {
        setState(State.SINKING);
    }

    /** It is not in the world any more. */
    boolean isGone() {
        return isRemoved() || isDeadOrDying();
    }

    @Override
    public void tick() {
        super.tick();
        stateTicks++;
        if (swingTicks < SWING_TICKS) {
            swingTicks++;
        }
        if (level() instanceof ServerLevel level) {
            serverTick(level);
        }
    }

    private void serverTick(ServerLevel level) {
        if (army == null) {
            discard();
            return;
        }
        if (swingTicks == IMPACT_TICK && getTarget() != null && canHit(getTarget())) {
            lastFight = level.getGameTime();
            army.strike(this, getTarget());
        }
        State state = state();
        if (state != State.RISING && state != State.SINKING) {
            return;
        }
        showDust(level);
        if (stateTicks < MOVE_TICKS) {
            return;
        }
        if (state == State.RISING) {
            setState(State.AWAKE);
        } else if (leaving) {
            discard();
        } else {
            army.placeNearCore(level, this).ifPresentOrElse(this::riseAt, this::discard);
        }
    }

    private void showDust(ServerLevel level) {
        BlockState ground = getBlockStateOn();
        double spread = DUST_SPREAD * getScale();
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, ground.isAir()
                ? Blocks.TERRACOTTA.defaultBlockState() : ground), getX(), getY(), getZ(), 4, spread, 0, spread, 0);
        if (stateTicks == 1) {
            playSound(SoundEvents.ROOTED_DIRT_BREAK, 1, 0.6f);
        }
    }

    // WHAT ITS ARMY GIVES IT

    int index() {
        return index;
    }

    /** The army is only known on the server. */
    PuppetArmy army() {
        return army;
    }

    /** Position of the centre of its formation. */
    public BlockPos core() {
        return entityData.get(CORE);
    }

    /** Its height, in blocks. */
    public float size() {
        return getScale() * NORMAL_SIZE;
    }

    /** The place it takes with a height. */
    static AABB boxAt(Vec3 place, float size) {
        return CTDEntities.STONE_PUPPET.get().getDimensions().scale(size / NORMAL_SIZE).makeBoundingBox(place);
    }

    /** Takes a height, if there is enough room around it. Returns whether it has it now. */
    boolean setSize(float size) {
        if (size > size() && isAddedToLevel() && !level().noCollision(this, boxAt(position(), size))) {
            return false;
        }
        getAttribute(Attributes.SCALE).setBaseValue(size / NORMAL_SIZE);
        return true;
    }

    void setPower(float maxHealth, float speed, float healthShare) {
        getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(SPEED * speed);
        if (maxHealth != getMaxHealth() || !isAddedToLevel()) {
            getAttribute(Attributes.MAX_HEALTH).setBaseValue(maxHealth);
            setHealth(healthShare * maxHealth);
        }
    }

    // FIGHT

    boolean isFighting() {
        return level().getGameTime() - lastFight < FIGHT_TICKS;
    }

    /** Leaves alone for a while an enemy that it cannot reach. */
    void ignore(LivingEntity enemy) {
        ignored.put(enemy, level().getGameTime() + IGNORE_TICKS);
        setTarget(null);
    }

    boolean ignores(LivingEntity enemy) {
        return level().getGameTime() < ignored.getOrDefault(enemy, 0L);
    }

    boolean canHit(LivingEntity target) {
        return target.isAlive() && isWithinMeleeAttackRange(target) && getSensing().hasLineOfSight(target);
    }

    @Override
    protected AABB getAttackBoundingBox() {
        double reach = army.reachOf(this);
        return getBoundingBox().inflate(reach, REACH_HEIGHT * getScale(), reach);
    }

    void swing() {
        swingTicks = 0;
        level().broadcastEntityEvent(this, EVENT_SWING);
        playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 0.6f, 0.7f);
    }

    @Override
    public void handleEntityEvent(byte event) {
        if (event == EVENT_SWING) {
            swingTicks = 0;
        } else {
            super.handleEntityEvent(event);
        }
    }

    /** Only its enemies can hurt it, and never a statue. */
    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (level().isClientSide() || army == null) {
            return false;
        }
        boolean protectedNow = state() != State.AWAKE
                || source.getEntity() instanceof LivingEntity attacker && !army.isEnemy(attacker);
        if (protectedNow && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return false;
        }
        lastFight = level().getGameTime();
        return super.hurt(source, amount);
    }

    @Override
    protected void tickDeath() {
        if (level() instanceof ServerLevel level) {
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.TERRACOTTA.defaultBlockState()),
                    getX(), getY(0.5), getZ(), 60, getBbWidth() / 3, getBbHeight() / 4, getBbWidth() / 3, 0.1);
            remove(RemovalReason.KILLED);
        }
    }

    // A WARRIOR OF STONE

    @Override
    protected boolean isImmobile() {
        return super.isImmobile() || state() != State.AWAKE;
    }

    @Override
    public boolean isPushable() {
        return state() == State.AWAKE && super.isPushable();
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return false;
    }

    /** It does not breathe. */
    @Override
    protected int decreaseAirSupply(int air) {
        return air;
    }

    @Override
    public boolean canTrample(BlockState state, BlockPos pos, float fallDistance) {
        return false;
    }

    @Override
    public boolean canUsePortal(boolean allowPassengers) {
        return false;
    }

    @Override
    protected boolean canRide(Entity vehicle) {
        return false;
    }

    @Override
    public boolean canBeLeashed() {
        return false;
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    protected boolean shouldDropLoot() {
        return false;
    }

    @Override
    public boolean shouldDropExperience() {
        return false;
    }

    /** Its weapon goes out of its box. */
    @Override
    public AABB getBoundingBoxForCulling() {
        return super.getBoundingBoxForCulling().inflate(getScale());
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.DECORATED_POT_HIT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.DECORATED_POT_SHATTER;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState block) {
        playSound(SoundEvents.PACKED_MUD_STEP, 0.4f, 0.8f);
    }
}
