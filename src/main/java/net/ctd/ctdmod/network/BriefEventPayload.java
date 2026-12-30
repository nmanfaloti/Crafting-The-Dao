package net.ctd.ctdmod.network;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.formation.brief.BriefFormations;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Server to clients: what the block of a formation would tell, for one that has none. */
public record BriefEventPayload(BlockPos core, int event) implements CustomPacketPayload {
    public static final Type<BriefEventPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "brief_event"));

    public static final StreamCodec<RegistryFriendlyByteBuf, BriefEventPayload> STREAM_CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, BriefEventPayload::core, ByteBufCodecs.VAR_INT, BriefEventPayload::event, BriefEventPayload::new);

    @Override
    public Type<BriefEventPayload> type() {
        return TYPE;
    }

    public static final class Handler {
        public static void handle(BriefEventPayload payload, IPayloadContext context) {
            context.enqueueWork(() -> BriefFormations.at(context.player().level(), payload.core()).ifPresent(center -> center.formationAnimation().handleEvent(payload.event())));
        }
    }
}
