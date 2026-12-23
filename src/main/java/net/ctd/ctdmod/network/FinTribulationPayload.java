package net.ctd.ctdmod.network;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.client.vfx.TribulationClient;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Paquet serveur → client : interrompt l'effet visuel de la Tribulation (mort, déconnexion, réinitialisation).
 *
 * @param entityId joueur concerné
 */
public record FinTribulationPayload(int entityId) implements CustomPacketPayload {

    public static final Type<FinTribulationPayload> TYPE =
        new Type<>(ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "fin_tribulation"));

    public static final StreamCodec<RegistryFriendlyByteBuf, FinTribulationPayload> STREAM_CODEC =
        ByteBufCodecs.VAR_INT.<RegistryFriendlyByteBuf>cast().map(FinTribulationPayload::new, FinTribulationPayload::entityId);

    @Override
    public Type<FinTribulationPayload> type() {
        return TYPE;
    }

    public static final class Handler {

        /** Côté client uniquement : {@link TribulationClient} n'est chargé qu'à la réception du paquet. */
        public static void handle(FinTribulationPayload payload, IPayloadContext context) {
            context.enqueueWork(() -> TribulationClient.arreter(payload.entityId()));
        }
    }
}
