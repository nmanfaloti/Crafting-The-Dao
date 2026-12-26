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

/** A soul out of its body. It is only what is seen: {@link SoulRelease} moves it, but for one that joins the banner of who killed it. */
public final class LooseSoul extends Entity {
    public enum State {
        /** It has just left a body, and goes to the banner. */
        JOINS,
        HUNTS,
        /** It touched someone: it goes away. */
        SPENT,
        RETURNS
    }

    /** Ticks one that touched someone is still seen. */
    public static final int FADING = 8;
    /** For one that joins a banner: its speed, in blocks per tick, how high it rises first, and how long it may take. */
    private static final double JOINING = 0.55;
    private static final double STEER = 0.22;
    private static final double RISE = 0.35;
    private static final int LONGEST = 60;

    private static final State[] STATES = State.values();
    private static final EntityDataAccessor<Integer> OWNER = SynchedEntityData.defineId(LooseSoul.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> STATE = SynchedEntityData.defineId(LooseSoul.class, EntityDataSerializers.INT);
    /** Ticks a client takes to bring it where the server tells. */
    private static final int SMOOTH = 2;

    private int steps;
    private Vec3 there = Vec3.ZERO;

    public LooseSoul(EntityType<? extends LooseSoul> type, Level level) {
        super(type, level);
        setNoGravity(true);
        noPhysics = true;
    }

    static LooseSoul of(ServerPlayer owner, State state, Vec3 at) {
        LooseSoul soul = new LooseSoul(CTDEntities.LOOSE_SOUL.get(), owner.level());
        soul.entityData.set(OWNER, owner.getId());
        soul.become(state);
        soul.setPos(at);
        soul.setDeltaMovement(0, RISE, 0);
        return soul;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(OWNER, 0);
        builder.define(STATE, State.HUNTS.ordinal());
    }

    public int owner() {
        return entityData.get(OWNER);
    }

    public State state() {
        return STATES[entityData.get(STATE)];
    }

    void become(State state) {
        entityData.set(STATE, state.ordinal());
    }

    @Override
    public void tick() {
        baseTick();
        if (level().isClientSide) {
            if (steps > 0) {
                lerpPositionAndRotationStep(steps, there.x, there.y, there.z, getYRot(), getXRot());
                steps--;
            }
            SoulArt.flies(this);
        } else if (state() == State.JOINS ? !joins() : !SoulRelease.moves(this)) {
            discard();
        }
    }

    /** Tells whether it is still on its way. */
    private boolean joins() {
        Entity owner = level().getEntity(owner());
        if (owner == null || !owner.isAlive() || tickCount > LONGEST) {
            return false;
        }
        Vec3 left = owner.getBoundingBox().getCenter().subtract(position());
        if (left.length() < 2 * JOINING) {
            return false;
        }
        setDeltaMovement(getDeltaMovement().lerp(left.normalize().scale(JOINING), STEER));
        setPos(position().add(getDeltaMovement()));
        return true;
    }

    @Override
    public void lerpTo(double x, double y, double z, float yaw, float pitch, int ticks) {
        there = new Vec3(x, y, z);
        steps = SMOOTH;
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
