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

/** Server to clients: where the Azure Dragon is in the overworld, if it is there. */
public record DragonVisitPayload(Optional<BlockPos> place) implements CustomPacketPayload {
    public static final Type<DragonVisitPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "dragon_visit"));
    public static final StreamCodec<ByteBuf, DragonVisitPayload> STREAM_CODEC =
            ByteBufCodecs.optional(BlockPos.STREAM_CODEC).map(DragonVisitPayload::new, DragonVisitPayload::place);

    @Override
    public Type<DragonVisitPayload> type() {
        return TYPE;
    }

    public static void handle(DragonVisitPayload told, IPayloadContext context) {
        context.enqueueWork(() -> DragonVisits.hear(told.place));
    }
}
