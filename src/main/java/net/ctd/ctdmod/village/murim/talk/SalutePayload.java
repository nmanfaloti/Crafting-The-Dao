package net.ctd.ctdmod.village.murim.talk;

import net.ctd.ctdmod.CTDMod;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Server to client: someone salutes, hands joined. */
public record SalutePayload(int entity) implements CustomPacketPayload {
    public static final Type<SalutePayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "salute"));
    public static final StreamCodec<RegistryFriendlyByteBuf, SalutePayload> STREAM_CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, SalutePayload::entity, SalutePayload::new);

    @Override
    public Type<SalutePayload> type() {
        return TYPE;
    }
}
