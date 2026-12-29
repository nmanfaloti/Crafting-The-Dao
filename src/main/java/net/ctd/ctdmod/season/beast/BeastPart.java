package net.ctd.ctdmod.season.beast;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.entity.PartEntity;

/** A piece of the body of a divine beast: what touches it touches the beast. */
public final class BeastPart extends PartEntity<DivineBeast> {
    private final EntityDimensions size;
    /** Half its length on each side for one that is not square, or 0. */
    private double halfX;
    private double halfZ;
    private boolean isSolid;

    BeastPart(DivineBeast beast, float width, float height) {
        super(beast);
        size = EntityDimensions.scalable(width, height);
        refreshDimensions();
    }

    /** A block of its shell, on which one walks: its sizes are along x and z. */
    BeastPart(DivineBeast beast, double wideX, double height, double wideZ) {
        this(beast, (float) Math.max(wideX, wideZ), (float) height);
        halfX = wideX / 2;
        halfZ = wideZ / 2;
        isSolid = true;
    }

    @Override
    protected AABB makeBoundingBox() {
        Vec3 at = position();
        return halfX > 0 ? new AABB(at.x - halfX, at.y, at.z - halfZ, at.x + halfX, at.y + size.height(), at.z + halfZ) : super.makeBoundingBox();
    }

    /** Only where players move themselves: on the server they would be pushed back as it goes on. */
    @Override
    public boolean canBeCollidedWith() {
        return isSolid && level().isClientSide && getParent().isGround();
    }

    void place(Vec3 middle) {
        setOldPosAndRot();
        setPos(middle.x, middle.y - size.height() / 2, middle.z);
    }

    @Override
    public boolean isPickable() {
        return getParent().isReachable();
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        return !isInvulnerableTo(source) && getParent().hurtAt(this, source, amount);
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        return getParent().interact(player, hand);
    }

    @Override
    public boolean is(Entity other) {
        return this == other || getParent() == other;
    }

    @Override
    public EntityDimensions getDimensions(Pose pose) {
        return size;
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
    }
}
