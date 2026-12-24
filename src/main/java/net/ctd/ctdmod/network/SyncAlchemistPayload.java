package net.ctd.ctdmod.network;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.alchemy.alchemist.Alchemist;
import net.ctd.ctdmod.data.CTDAttachments;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Serveur → client : niveau d'alchimiste et recettes connues du joueur. */
public record SyncAlchemistPayload(Alchemist alchemist) implements CustomPacketPayload {
    public static final Type<SyncAlchemistPayload> TYPE =
        new Type<>(ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "sync_alchemist"));

    public static final StreamCodec<RegistryFriendlyByteBuf, SyncAlchemistPayload> STREAM_CODEC =
        StreamCodec.composite(Alchemist.STREAM_CODEC, SyncAlchemistPayload::alchemist, SyncAlchemistPayload::new);

    @Override
    public Type<SyncAlchemistPayload> type() {
        return TYPE;
    }

    public static final class Handler {
        public static void handle(SyncAlchemistPayload payload, IPayloadContext context) {
            context.enqueueWork(() -> context.player().setData(CTDAttachments.ALCHEMIST, payload.alchemist()));
        }
    }
}
