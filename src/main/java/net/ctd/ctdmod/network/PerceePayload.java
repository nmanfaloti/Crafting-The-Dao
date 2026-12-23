package net.ctd.ctdmod.network;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.client.vfx.PerceeClient;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Paquet serveur → client : joue la transition vers un nouveau royaume.
 *
 * @param entityId joueur concerné
 * @param royaume  royaume atteint (2..20)
 * @param graine   graine commune : tous les clients voient la même chose
 */
public record PerceePayload(int entityId, int royaume, long graine) implements CustomPacketPayload {

    public static final Type<PerceePayload> TYPE =
        new Type<>(ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "percee"));

    public static final StreamCodec<RegistryFriendlyByteBuf, PerceePayload> STREAM_CODEC = StreamCodec.composite(
        ByteBufCodecs.VAR_INT, PerceePayload::entityId,
        ByteBufCodecs.VAR_INT, PerceePayload::royaume,
        ByteBufCodecs.VAR_LONG, PerceePayload::graine,
        PerceePayload::new);

    @Override
    public Type<PerceePayload> type() {
        return TYPE;
    }

    public static final class Handler {

        /** Côté client uniquement : {@link PerceeClient} n'est chargé qu'à la réception du paquet. */
        public static void handle(PerceePayload payload, IPayloadContext context) {
            context.enqueueWork(() -> PerceeClient.demarrer(payload));
        }
    }
}
