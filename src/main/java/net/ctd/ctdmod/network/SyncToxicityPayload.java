package net.ctd.ctdmod.network;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.client.CTDClientState;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Serveur → client : toxicité du joueur, pour la barre du HUD. */
public record SyncToxicityPayload(float value, boolean deviated) implements CustomPacketPayload {
    public static final Type<SyncToxicityPayload> TYPE =
        new Type<>(ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "sync_toxicity"));

    public static final StreamCodec<RegistryFriendlyByteBuf, SyncToxicityPayload> STREAM_CODEC = StreamCodec.of(
        (buf, payload) -> {
            buf.writeFloat(payload.value);
            buf.writeBoolean(payload.deviated);
        },
        buf -> new SyncToxicityPayload(buf.readFloat(), buf.readBoolean())
    );

    @Override
    public Type<SyncToxicityPayload> type() {
        return TYPE;
    }

    public static final class Handler {
        public static void handle(SyncToxicityPayload payload, IPayloadContext context) {
            context.enqueueWork(() -> CTDClientState.setToxicity(payload.value(), payload.deviated()));
        }
    }
}
