package net.ctd.ctdmod.network;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.client.skill.art.ArtGather;
import net.ctd.ctdmod.skill.art.ArtColor;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Server to clients: the Qi of an art gathers in the hand of someone. @param ticks before it leaves */
public record ArtGatherPayload(int author, int ticks, ArtColor color) implements CustomPacketPayload {
    public static final Type<ArtGatherPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "art_gather"));
    public static final StreamCodec<RegistryFriendlyByteBuf, ArtGatherPayload> STREAM_CODEC = StreamCodec.of((buf, told) -> {
        buf.writeVarInt(told.author);
        buf.writeVarInt(told.ticks);
        ArtColor.STREAM_CODEC.encode(buf, told.color);
    }, buf -> new ArtGatherPayload(buf.readVarInt(), buf.readVarInt(), ArtColor.STREAM_CODEC.decode(buf)));

    @Override
    public Type<ArtGatherPayload> type() {
        return TYPE;
    }

    public static final class Handler {
        public static void handle(ArtGatherPayload payload, IPayloadContext context) {
            context.enqueueWork(() -> ArtGather.tell(context.player().level(), payload));
        }
    }
}
