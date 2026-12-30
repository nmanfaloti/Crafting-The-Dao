package net.ctd.ctdmod.network;

import io.netty.buffer.ByteBuf;
import java.util.function.Consumer;
import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.cultivation.flight.ArtifactFlight;
import net.ctd.ctdmod.pouvoir.InventaireAme;
import net.ctd.ctdmod.pouvoir.PasEspace;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ByIdMap;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Client vers serveur : le joueur se sert d'un pouvoir de son royaume. Le serveur vérifie qu'il l'a. */
public record PouvoirPayload(Pouvoir pouvoir) implements CustomPacketPayload {

    public enum Pouvoir {
        INVENTAIRE_AME(InventaireAme::ouvrir),
        PAS_ESPACE(PasEspace::faire),
        ARTEFACT_VOLANT(ArtifactFlight::toggle),
        RANGER_ARTEFACT_VOLANT(ArtifactFlight::store);

        private static final StreamCodec<ByteBuf, Pouvoir> STREAM_CODEC = ByteBufCodecs.idMapper(
            ByIdMap.continuous(Pouvoir::ordinal, values(), ByIdMap.OutOfBoundsStrategy.ZERO), Pouvoir::ordinal);

        private final Consumer<ServerPlayer> action;

        Pouvoir(Consumer<ServerPlayer> action) {
            this.action = action;
        }
    }

    public static final Type<PouvoirPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "pouvoir"));

    public static final StreamCodec<ByteBuf, PouvoirPayload> STREAM_CODEC =
        StreamCodec.composite(Pouvoir.STREAM_CODEC, PouvoirPayload::pouvoir, PouvoirPayload::new);

    @Override
    public Type<PouvoirPayload> type() {
        return TYPE;
    }

    public static final class Handler {
        public static void handle(PouvoirPayload payload, IPayloadContext context) {
            context.enqueueWork(() -> {
                if (context.player() instanceof ServerPlayer player) {
                    payload.pouvoir.action.accept(player);
                }
            });
        }
    }
}
