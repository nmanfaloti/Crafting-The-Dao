package net.ctd.ctdmod.network;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.formation.teleportation.RiftBlockChanges;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * Server to client: blocks changed on the other side of a rift.
 *
 * @param center centre of the rift in the player's dimension
 */
public record RiftBlocksPayload(BlockPos center, RiftBlockChanges changes) implements CustomPacketPayload {
    public static final Type<RiftBlocksPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "rift_blocks"));

    public static final StreamCodec<RegistryFriendlyByteBuf, RiftBlocksPayload> STREAM_CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, RiftBlocksPayload::center,
            RiftBlockChanges.STREAM_CODEC, RiftBlocksPayload::changes,
            RiftBlocksPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
