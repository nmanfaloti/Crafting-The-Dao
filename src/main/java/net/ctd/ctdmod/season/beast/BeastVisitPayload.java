package net.ctd.ctdmod.season.beast;

import io.netty.buffer.ByteBuf;
import java.util.Optional;
import net.ctd.ctdmod.CTDMod;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Server to clients: where a divine beast is in the overworld, if it is there. */
public record BeastVisitPayload(DivineKind kind, Optional<BlockPos> place) implements CustomPacketPayload {
    public static final Type<BeastVisitPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "beast_visit"));
    public static final StreamCodec<ByteBuf, BeastVisitPayload> STREAM_CODEC =
            StreamCodec.composite(DivineKind.STREAM_CODEC, BeastVisitPayload::kind, ByteBufCodecs.optional(BlockPos.STREAM_CODEC), BeastVisitPayload::place, BeastVisitPayload::new);

    @Override
    public Type<BeastVisitPayload> type() {
        return TYPE;
    }

    public static void handle(BeastVisitPayload told, IPayloadContext context) {
        context.enqueueWork(() -> BeastVisits.hear(told.kind, told.place));
    }
}
