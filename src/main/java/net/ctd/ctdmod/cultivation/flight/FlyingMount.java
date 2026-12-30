package net.ctd.ctdmod.cultivation.flight;

import java.util.UUID;

import org.jetbrains.annotations.Nullable;

import net.ctd.ctdmod.core.definition.CTDEntities;
import net.ctd.ctdmod.items.GradedItemStack;
import net.ctd.ctdmod.items.ItemGrade;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * A flying artifact in the world, which its owner rides. Alone, it hovers just above the ground. The client of its rider moves it, as
 * a boat; {@link ArtifactFlight} tells when the flight ends.
 */
public final class FlyingMount extends Entity {
    /** Where the feet of the rider stand, above its place, in blocks. */
    public static final float HEIGHT = 0.3f;
    /** With a rider on it, it does not go where they would be in a wall. */
    private static final EntityDimensions RIDDEN = EntityDimensions.fixed(0.8f, HEIGHT + 1.8f);

    private static final EntityDataAccessor<ItemStack> ARTIFACT = SynchedEntityData.defineId(FlyingMount.class, EntityDataSerializers.ITEM_STACK);
    private static final EntityDataAccessor<Boolean> SINKS = SynchedEntityData.defineId(FlyingMount.class, EntityDataSerializers.BOOLEAN);
    private static final String ARTIFACT_TAG = "Artifact";
    private static final String OWNER_TAG = "Owner";

    private static final float SECOND = 20;
    /** In blocks per tick: coming down by itself, and rising out of the water. */
    private static final double DESCENT = 0.12;
    private static final double FLOATS = 0.06;
    /** How far above the ground it stays, and how often it looks whether that is still there. */
    private static final double HOVER = 0.2;
    private static final int LOOKS = 5;
    /** How long it is held down after it was last told so. */
    private static final int HELD = 5;

    /** Coming back: speeds in blocks per tick, and the share of the way done at each tick. It ends beside its owner, or under them if they are in the air, at the latest after this. */
    private static final double SLOWEST = 0.3;
    private static final double FASTEST = 3.2;
    private static final double SHARE = 0.2;
    private static final double BESIDE = 1.5;
    private static final int LONGEST = 200;
    /** How many times faster it comes to someone in the air: they may be falling. */
    private static final double HASTE = 2;
    /** Someone who falls sees themselves about a tick further than the server does: taken there, they are not pulled back up. */
    private static final int LATE = 1;

    @Nullable
    private UUID owner;
    /** Ticks left to come back, 0 when it does not. */
    private int comesBack;
    private int heldUntil;
    private boolean isThrowing;

    private float ahead;
    private float left;
    private int up;
    /** For the client of its rider, as long as they stay on it. */
    @Nullable
    private Steering steering;
    /** Only on the client. */
    @Nullable
    private Leaning leaning;

    private int lerpSteps;
    private Vec3 lerpTo = Vec3.ZERO;
    private float lerpYaw;

    public FlyingMount(EntityType<? extends FlyingMount> type, Level level) {
        super(type, level);
        setNoGravity(true);
    }

    FlyingMount(ServerPlayer owner, ItemStack artifact, Vec3 at) {
        this(CTDEntities.FLYING_MOUNT.get(), owner.level());
        this.owner = owner.getUUID();
        entityData.set(ARTIFACT, artifact.copyWithCount(1));
        moveTo(at.x, at.y, at.z, owner.getYRot(), 0);
    }

    public ItemStack artifact() {
        return entityData.get(ARTIFACT);
    }

    // ------------------------------------------------------------------ who uses it

    @Nullable
    private ServerPlayer owner() {
        return owner == null || getServer() == null ? null : getServer().getPlayerList().getPlayer(owner);
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND) {
            return InteractionResult.PASS;
        }
        if (player instanceof ServerPlayer user) {
            if (user != owner()) {
                user.displayClientMessage(Component.translatable("message.ctdmod.flight.not_yours"), true);
            } else if (user.isSecondaryUseActive()) {
                ArtifactKeeping.store(user);
            } else {
                ArtifactFlight.ride(user, this);
            }
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    @Nullable
    @Override
    public LivingEntity getControllingPassenger() {
        return getFirstPassenger() instanceof Player rider ? rider : super.getControllingPassenger();
    }

    @Override
    protected void addPassenger(Entity passenger) {
        super.addPassenger(passenger);
        comesBack = 0;
        noPhysics = false;
        passenger.setOnGround(false);
        refreshDimensions();
    }

    @Override
    protected void removePassenger(Entity passenger) {
        super.removePassenger(passenger);
        sink(false);
        steering = null;
        setDeltaMovement(Vec3.ZERO);
        refreshDimensions();
        if (!isThrowing && passenger instanceof ServerPlayer rider) {
            SafeLanding.begin(rider, true);
        }
    }

    /** An enemy did it: the fall hurts. */
    void throwRider() {
        isThrowing = true;
        ejectPassengers();
        isThrowing = false;
    }

    @Override
    public EntityDimensions getDimensions(Pose pose) {
        return isVehicle() ? RIDDEN : super.getDimensions(pose);
    }

    @Override
    protected void positionRider(Entity passenger, MoveFunction move) {
        move.accept(passenger, getX(), getY() + HEIGHT, getZ());
    }

    @Override
    public boolean shouldRiderSit() {
        return false;
    }

    // ------------------------------------------------------------------ where it goes

    /** What the rider asks for, told by their client at each tick. @param up 1 to go up, -1 to go down */
    public void steer(float ahead, float left, int up) {
        this.ahead = ahead;
        this.left = left;
        this.up = up;
    }

    /** Nobody flies there: it goes down with its rider, for as long as this is told. */
    public void holdDown() {
        heldUntil = tickCount + HELD;
    }

    boolean isHeldDown() {
        return tickCount < heldUntil;
    }

    void sink(boolean sinks) {
        entityData.set(SINKS, sinks);
    }

    /** Whether it can go no lower. */
    boolean isLow() {
        AABB under = getBoundingBox().expandTowards(0, -HOVER, 0);
        return !level().noCollision(this, under) || level().containsAnyLiquid(under);
    }

    void comeBack() {
        comesBack = LONGEST;
        noPhysics = true;
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            clientTick();
        } else if (tickCount % LOOKS == 1 && isLeftOver()) {
            discard();
        } else if (!isVehicle()) {
            if (comesBack > 0) {
                flyBack();
            } else {
                hover();
            }
        }
    }

    /** Its owner took it back, or called it from afar. */
    private boolean isLeftOver() {
        ServerPlayer known = owner();
        return owner == null || artifact().isEmpty() || known != null && !ArtifactKeeping.isTrue(known, this);
    }

    private void clientTick() {
        if (isControlledByLocalInstance() && getControllingPassenger() instanceof Player rider) {
            lerpSteps = 0;
            syncPacketPositionCodec(getX(), getY(), getZ());
            glide(rider);
        } else if (lerpSteps > 0) {
            lerpPositionAndRotationStep(lerpSteps--, lerpTo.x, lerpTo.y, lerpTo.z, lerpYaw, 0);
        }
        leaning().tick(position(), getYRot(), isVehicle());
    }

    /** How it is seen to lean, on the client. */
    public Leaning leaning() {
        if (leaning == null) {
            leaning = new Leaning(position(), getYRot());
        }
        return leaning;
    }

    private void glide(Player rider) {
        ItemStack stack = artifact();
        FlyingArtifact artifact = FlyingArtifact.of(level().registryAccess(), stack).orElse(null);
        if (artifact == null) {
            return;
        }
        boolean sinks = entityData.get(SINKS);
        double fastest = artifact.speed(stack, rider) / SECOND;
        if (steering == null) {
            steering = new Steering(getYRot());
        }
        float turn = artifact.handling().turn().getOrDefault(ItemGrade.fromLevel(GradedItemStack.getGradeFromStack(stack)), 0f) / SECOND;
        Steering.Wish wish = new Steering.Wish(rider.getYRot(), rider.getXRot(), sinks ? 0 : ahead, sinks ? 0 : left, sinks ? -DESCENT : up * fastest * artifact.climb());
        setDeltaMovement(steering.next(artifact.handling(), getDeltaMovement(), fastest, turn, wish));
        setYRot(steering.heading());
        move(MoverType.SELF, getDeltaMovement());
    }

    private void hover() {
        if (getY() <= level().getMinBuildHeight()) {
            leaveVoid();
        } else if (isInWater()) {
            move(MoverType.SELF, new Vec3(0, FLOATS, 0));
        } else if (getDeltaMovement().y != 0 || tickCount % LOOKS == 0) {
            setDeltaMovement(0, isLow() ? 0 : -DESCENT, 0);
            move(MoverType.SELF, getDeltaMovement());
        }
    }

    /** Nothing under it: back to its owner, or it waits for them there. */
    private void leaveVoid() {
        ServerPlayer known = owner();
        if (known != null && known.isAlive()) {
            ArtifactKeeping.store(known);
        } else {
            ejectPassengers();
            setDeltaMovement(Vec3.ZERO);
            setPos(getX(), level().getMinBuildHeight(), getZ());
        }
    }

    @Override
    protected void onBelowWorld() {
        if (!level().isClientSide) {
            leaveVoid();
        }
    }

    private void flyBack() {
        ServerPlayer known = owner();
        comesBack--;
        if (known == null || !known.isAlive() || known.level() != level()) {
            comesBack = 0;
        } else {
            Vec3 under = under(known);
            boolean isUnder = under != null;
            Vec3 goal = isUnder ? under : beside(known);
            Vec3 way = goal.subtract(position());
            double far = way.length();
            double haste = isUnder ? HASTE : 1;
            if (far <= haste * SLOWEST || comesBack == 0) {
                setPos(goal);
                comesBack = 0;
                if (isUnder) {
                    setYRot(known.getYRot());
                    noPhysics = false;
                    move(MoverType.SELF, known.getKnownMovement().scale(LATE));
                    ArtifactFlight.catchRider(known, this);
                }
            } else {
                setYRot((float) (Mth.atan2(way.z, way.x) * Mth.RAD_TO_DEG) - 90);
                Vec3 with = isUnder ? known.getKnownMovement() : Vec3.ZERO;
                setPos(position().add(with).add(way.scale(Math.min(far, haste * Mth.clamp(far * SHARE, SLOWEST, FASTEST)) / far)));
            }
        }
        noPhysics = comesBack > 0;
    }

    /** Right under the feet of someone in the air, or null when they are not, or when there is no room. */
    @Nullable
    private Vec3 under(ServerPlayer known) {
        if (known.onGround() || known.isInWater() || known.isPassenger()) {
            return null;
        }
        Vec3 feet = known.position().add(0, -HEIGHT, 0);
        return level().noCollision(this, getType().getDimensions().makeBoundingBox(feet)) ? feet : null;
    }

    private Vec3 beside(ServerPlayer known) {
        Vec3 ahead = known.position().add(Vec3.directionFromRotation(0, known.getYRot()).scale(BESIDE)).add(0, HOVER, 0);
        return level().noCollision(this, getType().getDimensions().makeBoundingBox(ahead)) ? ahead : known.position();
    }

    // ------------------------------------------------------------------ what the client is told

    @Override
    public void lerpTo(double x, double y, double z, float yaw, float pitch, int steps) {
        lerpTo = new Vec3(x, y, z);
        lerpYaw = yaw;
        lerpSteps = steps;
    }

    @Override
    public double lerpTargetX() {
        return lerpSteps > 0 ? lerpTo.x : getX();
    }

    @Override
    public double lerpTargetY() {
        return lerpSteps > 0 ? lerpTo.y : getY();
    }

    @Override
    public double lerpTargetZ() {
        return lerpSteps > 0 ? lerpTo.z : getZ();
    }

    @Override
    public float lerpTargetYRot() {
        return lerpSteps > 0 ? lerpYaw : getYRot();
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder data) {
        data.define(ARTIFACT, ItemStack.EMPTY);
        data.define(SINKS, false);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        entityData.set(ARTIFACT, ItemStack.parseOptional(registryAccess(), tag.getCompound(ARTIFACT_TAG)));
        owner = tag.hasUUID(OWNER_TAG) ? tag.getUUID(OWNER_TAG) : null;
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.put(ARTIFACT_TAG, artifact().saveOptional(registryAccess()));
        if (owner != null) {
            tag.putUUID(OWNER_TAG, owner);
        }
    }

    // ------------------------------------------------------------------ nothing harms it

    @Override
    public boolean isPickable() {
        return !isRemoved();
    }

    @Override
    public boolean canBeHitByProjectile() {
        return false;
    }

    @Override
    public boolean skipAttackInteraction(Entity attacker) {
        return true;
    }

    @Override
    public boolean ignoreExplosion(Explosion explosion) {
        return true;
    }

    @Override
    public boolean isPushedByFluid() {
        return false;
    }

    @Override
    public ItemStack getPickResult() {
        return artifact().copy();
    }
}
