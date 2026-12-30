package net.ctd.ctdmod.network;

import io.netty.buffer.ByteBuf;
import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.core.definition.CTDRegistries;
import net.ctd.ctdmod.formation.Formation;
import net.ctd.ctdmod.formation.ManuscriptCopy;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Client to server: writes the manuscript of a formation, from the guide. */
public record CopyManuscriptPayload(ResourceKey<Formation> formation) implements CustomPacketPayload {
    public static final Type<CopyManuscriptPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "copy_manuscript"));
    public static final StreamCodec<ByteBuf, CopyManuscriptPayload> STREAM_CODEC =
            ResourceKey.streamCodec(CTDRegistries.FORMATION)
                    .map(CopyManuscriptPayload::new, CopyManuscriptPayload::formation);

    @Override
    public Type<CopyManuscriptPayload> type() {
        return TYPE;
    }

    public static final class Handler {
        public static void handle(CopyManuscriptPayload payload, IPayloadContext context) {
            context.enqueueWork(() -> {
                if (context.player() instanceof ServerPlayer player && player.isAlive() && !player.isSpectator()) {
                    ManuscriptCopy.write(player, payload.formation());
                }
            });
        }
    }
}
