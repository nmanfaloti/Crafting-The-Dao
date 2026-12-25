package net.ctd.ctdmod.network;

import io.netty.buffer.ByteBuf;
import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.alchemy.flame.InnerWorldPresence;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Client to server: I enter my inner world, or I leave it. */
public record InnerWorldPayload(boolean inside) implements CustomPacketPayload {
    public static final Type<InnerWorldPayload> TYPE =
        new Type<>(ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "inner_world"));

    public static final StreamCodec<ByteBuf, InnerWorldPayload> STREAM_CODEC = StreamCodec.composite(
        ByteBufCodecs.BOOL, InnerWorldPayload::inside,
        InnerWorldPayload::new);

    @Override
    public Type<InnerWorldPayload> type() {
        return TYPE;
    }

    public static final class Handler {
        public static void handle(InnerWorldPayload payload, IPayloadContext context) {
            context.enqueueWork(() -> {
                if (context.player() instanceof ServerPlayer player) {
                    if (payload.inside()) {
                        InnerWorldPresence.enter(player);
                    } else {
                        InnerWorldPresence.leave(player);
                    }
                }
            });
        }
    }
}
