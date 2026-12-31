package net.ctd.ctdmod.network;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.client.skill.art.ArtScene;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Server to clients: someone broke a part of an art under way. @param part its number, for the shape of the art @param at ticks after it left */
public record ArtLostPayload(int art, int part, int at) implements CustomPacketPayload {
    public static final Type<ArtLostPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "art_lost"));
    public static final StreamCodec<RegistryFriendlyByteBuf, ArtLostPayload> STREAM_CODEC = StreamCodec.composite(
        ByteBufCodecs.VAR_INT, ArtLostPayload::art, ByteBufCodecs.VAR_INT, ArtLostPayload::part, ByteBufCodecs.VAR_INT, ArtLostPayload::at, ArtLostPayload::new);

    @Override
    public Type<ArtLostPayload> type() {
        return TYPE;
    }

    public static final class Handler {
        public static void handle(ArtLostPayload payload, IPayloadContext context) {
            context.enqueueWork(() -> ArtScene.lose(payload));
        }
    }
}
