package net.ctd.ctdmod.network;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.minigame.MiniGameInput;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Client to server: an input of the player for their current mini-game. */
public record MiniGameInputPayload(int sessionId, MiniGameInput input) implements CustomPacketPayload {
    public static final Type<MiniGameInputPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "minigame_input"));

    public static final StreamCodec<RegistryFriendlyByteBuf, MiniGameInputPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, MiniGameInputPayload::sessionId,
            MiniGameInput.STREAM_CODEC, MiniGameInputPayload::input,
            MiniGameInputPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
