package net.ctd.ctdmod.network;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.client.alchemy.fx.AlchemyFx;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Serveur → client : un raffinage a échoué, en boue ou en explosion. */
public record RefiningFailurePayload(BlockPos pos, boolean exploded, int color) implements CustomPacketPayload {
    public static final double RADIUS = 48;
    /** Ticks pendant lesquels le Qi s'effondre avant l'explosion. */
    public static final int FUSE = 12;

    public static final Type<RefiningFailurePayload> TYPE =
        new Type<>(ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "refining_failure"));

    public static final StreamCodec<RegistryFriendlyByteBuf, RefiningFailurePayload> STREAM_CODEC = StreamCodec.of(
        (buf, p) -> {
            buf.writeBlockPos(p.pos);
            buf.writeBoolean(p.exploded);
            buf.writeInt(p.color);
        },
        buf -> new RefiningFailurePayload(buf.readBlockPos(), buf.readBoolean(), buf.readInt())
    );

    @Override
    public Type<RefiningFailurePayload> type() {
        return TYPE;
    }

    public static final class Handler {
        public static void handle(RefiningFailurePayload payload, IPayloadContext context) {
            context.enqueueWork(() -> AlchemyFx.onFailure(payload));
        }
    }
}
