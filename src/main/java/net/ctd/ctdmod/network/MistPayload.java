package net.ctd.ctdmod.network;

import net.ctd.ctdmod.CTDMod;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * Server to client: a mist hides from this player what is far.
 *
 * @param core  centre of the formation that does it
 * @param sight how far they see, in blocks
 * @param ticks how long it lasts
 */
public record MistPayload(BlockPos core, float sight, int ticks) implements CustomPacketPayload {
    public static final Type<MistPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "mist"));

    public static final StreamCodec<RegistryFriendlyByteBuf, MistPayload> STREAM_CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, MistPayload::core,
            ByteBufCodecs.FLOAT, MistPayload::sight,
            ByteBufCodecs.VAR_INT, MistPayload::ticks,
            MistPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
