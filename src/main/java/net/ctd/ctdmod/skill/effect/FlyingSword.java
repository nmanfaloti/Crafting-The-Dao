package net.ctd.ctdmod.skill.effect;

import org.jetbrains.annotations.Nullable;

import net.ctd.ctdmod.client.skill.FlyingSwordArt;
import net.ctd.ctdmod.core.definition.CTDEntities;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** A weapon that flies for a player, or its likeness of Qi. It is only what is seen: {@link SwordFlight} moves it, and the item stays in the inventory. */
public final class FlyingSword extends Entity {
    /** What it does. */
    public enum State {
        FLIES,
        /** Someone turned it. */
        FALLS,
        /** The hand called it. */
        CALLED,
        /** Nothing holds it there any more. */
        RETURNS;

        public boolean isBack() {
            return this == CALLED || this == RETURNS;
        }
    }

    private static final State[] STATES = State.values();
    private static final EntityDataAccessor<Integer> OWNER = SynchedEntityData.defineId(FlyingSword.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<ItemStack> ITEM = SynchedEntityData.defineId(FlyingSword.class, EntityDataSerializers.ITEM_STACK);
    private static final EntityDataAccessor<Integer> STATE = SynchedEntityData.defineId(FlyingSword.class, EntityDataSerializers.INT);
    /** The number of whom it is after. */
    private static final EntityDataAccessor<Integer> TARGET = SynchedEntityData.defineId(FlyingSword.class, EntityDataSerializers.INT);
    private static final int NOBODY = -1;
    private static final EntityDataAccessor<Boolean> OF_QI = SynchedEntityData.defineId(FlyingSword.class, EntityDataSerializers.BOOLEAN);
    /** How many times it went through someone. */
    private static final EntityDataAccessor<Integer> PASSES = SynchedEntityData.defineId(FlyingSword.class, EntityDataSerializers.INT);
    /** Ticks a client takes to bring it where the server tells. */
    private static final int SMOOTH = 2;

    private int steps;
    private int smooth = SMOOTH;
    private Vec3 there = Vec3.ZERO;
    private float thereYaw;
    private float therePitch;
    @Nullable
    private FlyingWeapon weapon;
    /** On a client: where it last went through someone, and its age then. */
    @Nullable
    private Vec3 passedAt;
    private int passed;

    public FlyingSword(EntityType<? extends FlyingSword> type, Level level) {
        super(type, level);
        setNoGravity(true);
    }

    /** @param item that it looks like */
    static FlyingSword of(ServerPlayer owner, ItemStack item, boolean ofQi, Vec3 at) {
        FlyingSword sword = new FlyingSword(CTDEntities.FLYING_SWORD.get(), owner.level());
        sword.entityData.set(OWNER, owner.getId());
        sword.entityData.set(ITEM, item.copy());
        sword.entityData.set(OF_QI, ofQi);
        sword.setPos(at);
        return sword;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(OWNER, 0);
        builder.define(ITEM, ItemStack.EMPTY);
        builder.define(STATE, State.FLIES.ordinal());
        builder.define(TARGET, NOBODY);
        builder.define(OF_QI, false);
        builder.define(PASSES, 0);
    }

    /** The number of the player it flies for. */
    public int owner() {
        return entityData.get(OWNER);
    }

    public ItemStack item() {
        return entityData.get(ITEM);
    }

    public boolean isOfQi() {
        return entityData.get(OF_QI);
    }

    /** How it flies; nothing if a datapack took it away. */
    @Nullable
    public FlyingWeapon weapon() {
        if (weapon == null) {
            weapon = FlyingWeapon.of(level().registryAccess(), item()).orElse(null);
        }
        return weapon;
    }

    void passes() {
        entityData.set(PASSES, entityData.get(PASSES) + 1);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> changed) {
        super.onSyncedDataUpdated(changed);
        if (level().isClientSide && PASSES.equals(changed)) {
            passedAt = steps > 0 ? there : position();
            passed = tickCount;
        }
    }

    /** On a client: where it last went through someone, if it did. */
    @Nullable
    public Vec3 passedAt() {
        return passedAt;
    }

    /** On a client: ticks since then. */
    public float sincePass(float partialTick) {
        return tickCount + partialTick - passed;
    }

    public State state() {
        return STATES[entityData.get(STATE)];
    }

    void become(State state) {
        entityData.set(STATE, state.ordinal());
    }

    /** Whom it is after, if anyone. */
    @Nullable
    public LivingEntity target() {
        return entityData.get(TARGET) != NOBODY && level().getEntity(entityData.get(TARGET)) instanceof LivingEntity target ? target : null;
    }

    void follows(@Nullable LivingEntity target) {
        entityData.set(TARGET, target == null ? NOBODY : target.getId());
    }

    @Override
    public void tick() {
        baseTick();
        if (level().isClientSide) {
            if (steps > 0) {
                lerpPositionAndRotationStep(steps, there.x, there.y, there.z, thereYaw, therePitch);
                steps--;
            }
            FlyingSwordArt.flies(this);
        } else if (!SwordFlight.moves(this)) {
            discard();
        }
    }

    @Override
    public void lerpTo(double x, double y, double z, float yaw, float pitch, int ticks) {
        there = new Vec3(x, y, z);
        thereYaw = yaw;
        therePitch = pitch;
        // it catches up on its way back: it would be gone before it is seen near the hand
        smooth = state().isBack() ? Math.max(1, smooth - 1) : SMOOTH;
        steps = smooth;
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 64 * 64;
    }

    @Override
    public boolean isAttackable() {
        return false;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
    }
}
