package net.ctd.ctdmod.network;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.mixin.FloatingAccessor;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Server to client: something draws you. It adds to the motion of the player, which only their client knows; the packet
 * of the game replaces it, and they could not struggle.
 */
public record PushPayload(Vec3 push) implements CustomPacketPayload {
    public static final Type<PushPayload> TYPE =
        new Type<>(ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "push"));

    public static final StreamCodec<FriendlyByteBuf, PushPayload> STREAM_CODEC = StreamCodec.of(
        (buf, payload) -> buf.writeVec3(payload.push), buf -> new PushPayload(buf.readVec3()));

    @Override
    public Type<PushPayload> type() {
        return TYPE;
    }

    /** To call at each tick; the player may well leave the ground. */
    public static void send(ServerPlayer player, Vec3 push) {
        if (player.connection != null && player.connection.hasChannel(TYPE)) {
            allowFloating(player);
            PacketDistributor.sendToPlayer(player, new PushPayload(push));
        }
    }

    /** They do not fly by themselves: the server must not kick them out for it. */
    public static void allowFloating(ServerPlayer player) {
        ((FloatingAccessor) player.connection).ctdmod$setFloatingTicks(0);
    }

    public static final class Handler {
        public static void handle(PushPayload payload, IPayloadContext context) {
            context.enqueueWork(() -> context.player().addDeltaMovement(payload.push()));
        }
    }
}
