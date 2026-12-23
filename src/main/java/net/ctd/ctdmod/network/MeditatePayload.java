package net.ctd.ctdmod.network;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.meditation.MeditationServerHandler;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Paquet envoyé du client vers le serveur : le joueur demande à s'asseoir
 * pour méditer, ou à se relever. Le serveur répond par {@link EtatMeditationPayload}.
 */
public record MeditatePayload(boolean active) implements CustomPacketPayload {

    public static final Type<MeditatePayload> TYPE =
        new Type<>(ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "meditate"));

    public static final StreamCodec<RegistryFriendlyByteBuf, MeditatePayload> STREAM_CODEC =
        StreamCodec.of(
            (buf, payload) -> buf.writeBoolean(payload.active),
            buf -> new MeditatePayload(buf.readBoolean())
        );

    @Override
    public Type<MeditatePayload> type() {
        return TYPE;
    }

    public static final class Handler {

        /**
         * Transmet la demande au serveur, qui décide.
         */
        public static void handle(MeditatePayload payload, IPayloadContext context) {
            context.enqueueWork(() -> {
                if (context.player() instanceof ServerPlayer serverPlayer) {
                    MeditationServerHandler.setMeditating(serverPlayer, payload.active());
                }
            });
        }
    }
}
