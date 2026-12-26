package net.ctd.ctdmod.skill.effect;

import net.ctd.ctdmod.client.skill.SoulArt;
import net.ctd.ctdmod.core.definition.CTDEntities;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** A soul banner that is raised, then stands in the ground. It is only what is seen: the item stays in the inventory. */
public final class PlantedBanner extends Entity {
    public enum State {
        /** In both hands of its owner. */
        RAISED,
        PLANTED,
        /** It goes away. */
        LEAVES
    }

    /** Ticks it takes to go away. */
    public static final int LEAVING = 8;

    private static final State[] STATES = State.values();
    private static final EntityDataAccessor<Integer> OWNER = SynchedEntityData.defineId(PlantedBanner.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> SOULS = SynchedEntityData.defineId(PlantedBanner.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> STATE = SynchedEntityData.defineId(PlantedBanner.class, EntityDataSerializers.INT);

    /** Ticks in its state, on each side. */
    private int since;

    public PlantedBanner(EntityType<? extends PlantedBanner> type, Level level) {
        super(type, level);
        setNoGravity(true);
        noPhysics = true;
    }

    static PlantedBanner of(ServerPlayer owner, int souls) {
        PlantedBanner banner = new PlantedBanner(CTDEntities.PLANTED_BANNER.get(), owner.level());
        banner.entityData.set(OWNER, owner.getId());
        banner.tell(souls);
        banner.setPos(owner.position());
        return banner;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(OWNER, 0);
        builder.define(SOULS, 0);
        builder.define(STATE, State.RAISED.ordinal());
    }

    /** The number of the player who holds it. */
    public int owner() {
        return entityData.get(OWNER);
    }

    /** How many souls are left in it. */
    public int souls() {
        return entityData.get(SOULS);
    }

    void tell(int souls) {
        entityData.set(SOULS, souls);
    }

    public State state() {
        return STATES[entityData.get(STATE)];
    }

    public int since() {
        return since;
    }

    /** It enters the ground there. */
    void plant(Vec3 at, float yaw) {
        moveTo(at.x, at.y, at.z, yaw, 0);
        become(State.PLANTED);
    }

    void leave() {
        if (state() == State.RAISED) {
            discard();
        } else {
            become(State.LEAVES);
        }
    }

    private void become(State state) {
        entityData.set(STATE, state.ordinal());
        since = 0;
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> changed) {
        super.onSyncedDataUpdated(changed);
        if (STATE.equals(changed)) {
            since = 0;
        }
    }

    @Override
    public void tick() {
        baseTick();
        since++;
        if (level().isClientSide) {
            SoulArt.stands(this);
        } else if (state() == State.LEAVES ? since > LEAVING : !SoulRelease.holds(this)) {
            discard();
        }
    }

    /** It is where the server tells, at once. */
    @Override
    public void lerpTo(double x, double y, double z, float yaw, float pitch, int ticks) {
        moveTo(x, y, z, yaw, pitch);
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
