package net.ctd.ctdmod.network;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.client.vfx.MeditationClient;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Paquet serveur → client : un joueur commence ou cesse de méditer. Envoyé à lui-même et à ceux qui le voient.
 *
 * @param entityId joueur concerné
 * @param active   vrai s'il médite
 * @param depuis   ticks déjà écoulés : au-delà de zéro, il est affiché assis sans rejouer son mouvement
 * @param royaume  royaume du joueur (1..14), dont dépend son aura
 * @param veine    vrai près d'une Veine Spirituelle : l'aura est plus forte
 */
public record EtatMeditationPayload(int entityId, boolean active, int depuis, int royaume, boolean veine) implements CustomPacketPayload {

    public static final Type<EtatMeditationPayload> TYPE =
        new Type<>(ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "etat_meditation"));

    public static final StreamCodec<RegistryFriendlyByteBuf, EtatMeditationPayload> STREAM_CODEC = StreamCodec.composite(
        ByteBufCodecs.VAR_INT, EtatMeditationPayload::entityId,
        ByteBufCodecs.BOOL, EtatMeditationPayload::active,
        ByteBufCodecs.VAR_INT, EtatMeditationPayload::depuis,
        ByteBufCodecs.VAR_INT, EtatMeditationPayload::royaume,
        ByteBufCodecs.BOOL, EtatMeditationPayload::veine,
        EtatMeditationPayload::new);

    @Override
    public Type<EtatMeditationPayload> type() {
        return TYPE;
    }

    public static final class Handler {

        /** Côté client uniquement : {@link MeditationClient} n'est chargé qu'à la réception du paquet. */
        public static void handle(EtatMeditationPayload payload, IPayloadContext context) {
            context.enqueueWork(() -> MeditationClient.recevoir(payload));
        }
    }
}
