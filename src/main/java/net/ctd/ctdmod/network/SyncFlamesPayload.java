package net.ctd.ctdmod.network;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.alchemy.flame.PlayerFlames;
import net.ctd.ctdmod.data.CTDAttachments;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Server to client: the flames of the player. */
public record SyncFlamesPayload(PlayerFlames flames) implements CustomPacketPayload {
    public static final Type<SyncFlamesPayload> TYPE =
        new Type<>(ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "sync_flames"));

    public static final StreamCodec<RegistryFriendlyByteBuf, SyncFlamesPayload> STREAM_CODEC = StreamCodec.composite(
        PlayerFlames.STREAM_CODEC, SyncFlamesPayload::flames,
        SyncFlamesPayload::new);

    @Override
    public Type<SyncFlamesPayload> type() {
        return TYPE;
    }

    public static final class Handler {
        public static void handle(SyncFlamesPayload payload, IPayloadContext context) {
            context.enqueueWork(() -> context.player().setData(CTDAttachments.FLAMES, payload.flames()));
        }
    }
}
