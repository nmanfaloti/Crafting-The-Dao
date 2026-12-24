package net.ctd.ctdmod.network;

import java.util.List;

import net.ctd.ctdmod.CTDMod;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.game.GameProtocols;
import net.minecraft.resources.ResourceLocation;

/**
 * Server to client: messages of the game about entities on the other side of a rift.
 *
 * @param center centre of the rift in the player's dimension
 */
public record RiftEntityPayload(BlockPos center, List<Packet<?>> messages) implements CustomPacketPayload {
    public static final Type<RiftEntityPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "rift_entities"));

    public static final StreamCodec<RegistryFriendlyByteBuf, RiftEntityPayload> STREAM_CODEC =
            StreamCodec.of(RiftEntityPayload::write, RiftEntityPayload::read);

    private static void write(RegistryFriendlyByteBuf buffer, RiftEntityPayload payload) {
        buffer.writeBlockPos(payload.center);
        codec(buffer).encode(buffer, payload.messages);
    }

    private static RiftEntityPayload read(RegistryFriendlyByteBuf buffer) {
        return new RiftEntityPayload(buffer.readBlockPos(), codec(buffer).decode(buffer));
    }

    /** The way the game itself writes its messages. */
    @SuppressWarnings({"unchecked", "rawtypes"})
    private static StreamCodec<io.netty.buffer.ByteBuf, List<Packet<?>>> codec(RegistryFriendlyByteBuf buffer) {
        StreamCodec codec = GameProtocols.CLIENTBOUND_TEMPLATE
                .bind(RegistryFriendlyByteBuf.decorator(buffer.registryAccess(), buffer.getConnectionType())).codec();
        return codec.apply(ByteBufCodecs.list());
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
