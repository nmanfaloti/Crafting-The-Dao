package net.ctd.ctdmod.network;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.data.CTDAttachments;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Qi manquant dans la réserve du joueur local, voir {@link net.ctd.ctdmod.data.ReserveQi}.
 */
public record SyncReservePayload(float manquante) implements CustomPacketPayload {

    public static final Type<SyncReservePayload> TYPE =
        new Type<>(ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "sync_reserve"));

    public static final StreamCodec<RegistryFriendlyByteBuf, SyncReservePayload> STREAM_CODEC =
        StreamCodec.composite(ByteBufCodecs.FLOAT, SyncReservePayload::manquante, SyncReservePayload::new);

    @Override
    public Type<SyncReservePayload> type() {
        return TYPE;
    }

    public static final class Handler {

        public static void handle(SyncReservePayload payload, IPayloadContext context) {
            context.enqueueWork(() -> context.player().setData(CTDAttachments.RESERVE_MANQUANTE, payload.manquante()));
        }
    }
}
