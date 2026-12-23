package net.ctd.ctdmod.client.render.formation.rift;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.function.BiConsumer;

import javax.annotation.Nullable;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.network.protocol.game.ClientboundAnimatePacket;
import net.minecraft.network.protocol.game.ClientboundBundlePacket;
import net.minecraft.network.protocol.game.ClientboundEntityEventPacket;
import net.minecraft.network.protocol.game.ClientboundHurtAnimationPacket;
import net.minecraft.network.protocol.game.ClientboundMoveEntityPacket;
import net.minecraft.network.protocol.game.ClientboundRemoveEntitiesPacket;
import net.minecraft.network.protocol.game.ClientboundRotateHeadPacket;
import net.minecraft.network.protocol.game.ClientboundSetEntityDataPacket;
import net.minecraft.network.protocol.game.ClientboundSetEntityLinkPacket;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.network.protocol.game.ClientboundSetEquipmentPacket;
import net.minecraft.network.protocol.game.ClientboundSetPassengersPacket;
import net.minecraft.network.protocol.game.ClientboundTeleportEntityPacket;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Leashable;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * Applies the messages of Minecraft about entities to the copies of a {@link RiftWorld}, as the game does for real
 * ones. Messages that are not listed change nothing that is seen through a rift.
 */
final class RiftEntities {
    private static final int LERP_TICKS = 3;
    // Events that start sounds or particles instead of moving the entity
    private static final Set<Byte> IGNORED_EVENTS = Set.of((byte) 21, (byte) 35, (byte) 63);

    private static final Map<Class<?>, BiConsumer<RiftWorld, Packet<?>>> ACTIONS = new HashMap<>();

    static {
        on(ClientboundBundlePacket.class,
                (world, message) -> message.subPackets().forEach(one -> apply(world, one)));
        on(ClientboundAddEntityPacket.class, RiftEntities::add);
        on(ClientboundRemoveEntitiesPacket.class, (world, message) -> message.getEntityIds()
                .forEach(id -> world.removeEntity(id, Entity.RemovalReason.DISCARDED)));
        on(ClientboundMoveEntityPacket.Pos.class, RiftEntities::move);
        on(ClientboundMoveEntityPacket.PosRot.class, RiftEntities::move);
        on(ClientboundMoveEntityPacket.Rot.class, RiftEntities::move);
        on(ClientboundTeleportEntityPacket.class, RiftEntities::teleport);
        on(ClientboundRotateHeadPacket.class, (world, message) -> {
            Entity entity = message.getEntity(world);
            if (entity != null) {
                entity.lerpHeadTo(degrees(message.getYHeadRot()), LERP_TICKS);
            }
        });
        on(ClientboundSetEntityMotionPacket.class, (world, message) -> {
            Entity entity = world.getEntity(message.getId());
            if (entity != null) {
                entity.lerpMotion(message.getXa(), message.getYa(), message.getZa());
            }
        });
        on(ClientboundSetEntityDataPacket.class, (world, message) -> {
            Entity entity = world.getEntity(message.id());
            if (entity != null) {
                entity.getEntityData().assignValues(message.packedItems());
            }
        });
        on(ClientboundSetEquipmentPacket.class, (world, message) -> {
            if (world.getEntity(message.getEntity()) instanceof LivingEntity living) {
                message.getSlots().forEach(slot -> living.setItemSlot(slot.getFirst(), slot.getSecond()));
            }
        });
        on(ClientboundAnimatePacket.class, RiftEntities::animate);
        on(ClientboundHurtAnimationPacket.class, (world, message) -> {
            Entity entity = world.getEntity(message.id());
            if (entity != null) {
                entity.animateHurt(message.yaw());
            }
        });
        on(ClientboundEntityEventPacket.class, (world, message) -> {
            Entity entity = message.getEntity(world);
            if (entity != null && !IGNORED_EVENTS.contains(message.getEventId())) {
                entity.handleEntityEvent(message.getEventId());
            }
        });
        on(ClientboundSetPassengersPacket.class, RiftEntities::ride);
        on(ClientboundSetEntityLinkPacket.class, (world, message) -> {
            if (world.getEntity(message.getSourceId()) instanceof Leashable leashable) {
                leashable.setDelayedLeashHolderId(message.getDestId());
            }
        });
    }

    private RiftEntities() {
    }

    @SuppressWarnings("unchecked")
    private static <P extends Packet<?>> void on(Class<P> type, BiConsumer<RiftWorld, P> action) {
        ACTIONS.put(type, (BiConsumer<RiftWorld, Packet<?>>) action);
    }

    static void apply(RiftWorld world, Packet<?> message) {
        BiConsumer<RiftWorld, Packet<?>> action = ACTIONS.get(message.getClass());
        if (action != null) {
            RiftWorld.attempt(() -> action.accept(world, message), () -> { }, message.type());
        }
    }

    private static float degrees(byte angle) {
        return angle * 360 / 256f;
    }

    private static void add(RiftWorld world, ClientboundAddEntityPacket message) {
        Entity entity = create(world, message);
        if (entity != null) {
            entity.recreateFromPacket(message);
            world.addEntity(entity);
        }
    }

    @Nullable
    private static Entity create(RiftWorld world, ClientboundAddEntityPacket message) {
        if (message.getType() != EntityType.PLAYER) {
            return message.getType().create(world);
        }
        PlayerInfo player = Minecraft.getInstance().getConnection().getPlayerInfo(message.getUUID());
        return player == null ? null : new RemotePlayer(world, player.getProfile());
    }

    private static void move(RiftWorld world, ClientboundMoveEntityPacket message) {
        Entity entity = message.getEntity(world);
        if (entity == null) {
            return;
        }
        Vec3 target = new Vec3(entity.lerpTargetX(), entity.lerpTargetY(), entity.lerpTargetZ());
        if (message.hasPosition()) {
            target = entity.getPositionCodec().decode(message.getXa(), message.getYa(), message.getZa());
            entity.getPositionCodec().setBase(target);
        }
        float yaw = message.hasRotation() ? degrees(message.getyRot()) : entity.lerpTargetYRot();
        float pitch = message.hasRotation() ? degrees(message.getxRot()) : entity.lerpTargetXRot();
        entity.lerpTo(target.x, target.y, target.z, yaw, pitch, LERP_TICKS);
        entity.setOnGround(message.isOnGround());
    }

    private static void teleport(RiftWorld world, ClientboundTeleportEntityPacket message) {
        Entity entity = world.getEntity(message.getId());
        if (entity != null) {
            entity.syncPacketPositionCodec(message.getX(), message.getY(), message.getZ());
            entity.lerpTo(message.getX(), message.getY(), message.getZ(), degrees(message.getyRot()),
                    degrees(message.getxRot()), LERP_TICKS);
            entity.setOnGround(message.isOnGround());
        }
    }

    private static void animate(RiftWorld world, ClientboundAnimatePacket message) {
        if (world.getEntity(message.getId()) instanceof LivingEntity living) {
            switch (message.getAction()) {
                case ClientboundAnimatePacket.SWING_MAIN_HAND -> living.swing(InteractionHand.MAIN_HAND);
                case ClientboundAnimatePacket.SWING_OFF_HAND -> living.swing(InteractionHand.OFF_HAND);
                case ClientboundAnimatePacket.WAKE_UP -> living.stopSleeping();
                default -> { } // Particles
            }
        }
    }

    private static void ride(RiftWorld world, ClientboundSetPassengersPacket message) {
        Entity vehicle = world.getEntity(message.getVehicle());
        if (vehicle != null) {
            vehicle.ejectPassengers();
            for (int id : message.getPassengers()) {
                Entity passenger = world.getEntity(id);
                if (passenger != null) {
                    passenger.startRiding(vehicle, true);
                }
            }
        }
    }
}
