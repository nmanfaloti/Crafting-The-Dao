package net.ctd.ctdmod.village.murim.furniture;

import java.util.List;
import net.ctd.ctdmod.core.definition.CTDEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.DismountHelper;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Holds whoever sits on a piece of furniture. Never seen, and gone as soon as they stand up. */
public class Seat extends Entity {
    /** How big a child is. */
    private static final double CHILD = 0.6;

    public Seat(EntityType<? extends Seat> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    /** A player has the seat of someone who lives there. @return false if someone is already there */
    static boolean sit(Entity who, BlockPos pos, double height) {
        Level level = who.level();
        for (Seat taken : level.getEntitiesOfClass(Seat.class, new AABB(pos))) {
            if (!(who instanceof Player && taken.getFirstPassenger() instanceof Mob)) {
                return false;
            }
            taken.ejectPassengers();
            taken.discard();
        }
        Seat seat = new Seat(CTDEntities.SEAT.get(), level);
        seat.setPos(pos.getX() + 0.5, pos.getY() + height, pos.getZ() + 0.5);
        level.addFreshEntity(seat);
        return who.startRiding(seat);
    }

    /** Whether one can sit there, under something no lower than their head. */
    public static boolean isSeat(Level level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        boolean isTall = state.hasProperty(BlockStateProperties.DOUBLE_BLOCK_HALF);
        return state.getBlock() instanceof FurnitureBlock furniture && furniture.role() instanceof Sitting && (isTall ? state.getValue(BlockStateProperties.DOUBLE_BLOCK_HALF) == DoubleBlockHalf.LOWER
                : level.getBlockState(pos.above()).getCollisionShape(level, pos.above()).isEmpty());
    }

    public static boolean isFree(Level level, BlockPos pos) {
        return level.getEntitiesOfClass(Seat.class, new AABB(pos)).isEmpty();
    }

    /** Someone who is not a player sits down there, if it is a seat and it is free. */
    public static boolean rest(Mob who, BlockPos pos) {
        BlockState state = who.level().getBlockState(pos);
        if (who.isPassenger() || !(state.getBlock() instanceof FurnitureBlock furniture && furniture.role() instanceof Sitting seat) || !sit(who, pos, seat.height() / Sitting.BLOCK)) {
            return false;
        }
        who.getNavigation().stop();
        float turn = state.getValue(FurnitureBlock.FACING).toYRot();
        who.setYRot(turn);
        who.setYBodyRot(turn);
        who.setYHeadRot(turn);
        return true;
    }

    @Override
    public void tick() {
        if (!level().isClientSide && (!isVehicle() || !(block().getBlock() instanceof FurnitureBlock furniture && furniture.role() instanceof Sitting))) {
            discard();
        }
    }

    /** The game only lowers players so that they are on what they ride: all those who sit here have their legs, a child's being shorter. */
    @Override
    protected void positionRider(Entity rider, MoveFunction move) {
        double legs = rider instanceof Player ? rider.getVehicleAttachmentPoint(this).y : Player.DEFAULT_VEHICLE_ATTACHMENT.y * (rider instanceof AgeableMob child && child.isBaby() ? CHILD : 1);
        Vec3 at = getPassengerRidingPosition(rider);
        move.accept(rider, at.x, at.y - legs, at.z);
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
