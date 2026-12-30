package net.ctd.ctdmod.village.murim.furniture;

import java.util.List;
import net.ctd.ctdmod.core.definition.CTDEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.vehicle.DismountHelper;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Holds whoever sits on a piece of furniture. Never seen, and gone as soon as they stand up. */
public class Seat extends Entity {
    public Seat(EntityType<? extends Seat> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    /** @return false if someone is already there */
    static boolean sit(Entity who, BlockPos pos, double height) {
        Level level = who.level();
        if (!level.getEntitiesOfClass(Seat.class, new AABB(pos)).isEmpty()) {
            return false;
        }
        Seat seat = new Seat(CTDEntities.SEAT.get(), level);
        seat.setPos(pos.getX() + 0.5, pos.getY() + height, pos.getZ() + 0.5);
        level.addFreshEntity(seat);
        return who.startRiding(seat);
    }

    @Override
    public void tick() {
        if (!level().isClientSide && (!isVehicle() || !(block().getBlock() instanceof FurnitureBlock furniture && furniture.role() instanceof Sitting))) {
            discard();
        }
    }

    private BlockState block() {
        return level().getBlockState(blockPosition());
    }

    /** In front of the seat, or beside it, or on it if there is no room around. */
    @Override
    public Vec3 getDismountLocationForPassenger(LivingEntity passenger) {
        BlockState state = block();
        if (state.getBlock() instanceof FurnitureBlock) {
            Direction front = state.getValue(FurnitureBlock.FACING);
            for (Direction side : List.of(front, front.getClockWise(), front.getCounterClockWise(), front.getOpposite())) {
                Vec3 place = DismountHelper.findSafeDismountLocation(passenger.getType(), level(), blockPosition().relative(side), false);
                if (place != null) {
                    return place;
                }
            }
        }
        return position();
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
