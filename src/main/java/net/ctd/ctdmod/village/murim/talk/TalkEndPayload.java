package net.ctd.ctdmod.village.murim.talk;

import net.ctd.ctdmod.CTDMod;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Server to client: nobody talks with the player any more. */
public record TalkEndPayload() implements CustomPacketPayload {
    public static final Type<TalkEndPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "talk_end"));
    public static final StreamCodec<RegistryFriendlyByteBuf, TalkEndPayload> STREAM_CODEC = StreamCodec.unit(new TalkEndPayload());

    @Override
    public Type<TalkEndPayload> type() {
        return TYPE;
    }
}
