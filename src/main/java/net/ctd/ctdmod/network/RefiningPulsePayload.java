package net.ctd.ctdmod.network;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.alchemy.RefiningGame.Stage;
import net.ctd.ctdmod.client.alchemy.fx.AlchemyFx;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Serveur → client : état d'un raffinage, pour les effets autour du chaudron (joueurs proches, participants ou non). */
public record RefiningPulsePayload(BlockPos pos, Stage stage, float temperature, float danger, float progress, int color)
        implements CustomPacketPayload {
    /** Distance à laquelle un raffinage se voit. */
    public static final double RADIUS = 48;
    /** Ticks entre deux envois. */
    public static final int INTERVAL = 2;

    public static final Type<RefiningPulsePayload> TYPE =
        new Type<>(ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "refining_pulse"));

    public static final StreamCodec<RegistryFriendlyByteBuf, RefiningPulsePayload> STREAM_CODEC = StreamCodec.of(
        (buf, p) -> {
            buf.writeBlockPos(p.pos);
            buf.writeEnum(p.stage);
            buf.writeFloat(p.temperature);
            buf.writeFloat(p.danger);
            buf.writeFloat(p.progress);
            buf.writeInt(p.color);
        },
        buf -> new RefiningPulsePayload(buf.readBlockPos(), buf.readEnum(Stage.class), buf.readFloat(), buf.readFloat(),
            buf.readFloat(), buf.readInt())
    );

    @Override
    public Type<RefiningPulsePayload> type() {
        return TYPE;
    }

    public static final class Handler {
        public static void handle(RefiningPulsePayload payload, IPayloadContext context) {
            context.enqueueWork(() -> AlchemyFx.onPulse(payload));
        }
    }
}
