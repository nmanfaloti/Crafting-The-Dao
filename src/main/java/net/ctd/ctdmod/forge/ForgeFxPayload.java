package net.ctd.ctdmod.forge;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.client.forge.ForgeClient;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Server to client: something to see at an anvil. {@code danger}: how close the explosion is, 0 to 1. */
public record ForgeFxPayload(BlockPos pos, ForgingGame.Event event, ForgingGame.Stage stage, int color, float danger) implements CustomPacketPayload {
    public static final double RADIUS = 40;
    public static final Type<ForgeFxPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "forge_fx"));
    public static final StreamCodec<RegistryFriendlyByteBuf, ForgeFxPayload> STREAM_CODEC = StreamCodec.of((buf, p) -> {
        buf.writeBlockPos(p.pos);
        buf.writeEnum(p.event);
        buf.writeEnum(p.stage);
        buf.writeInt(p.color);
        buf.writeFloat(p.danger);
    }, buf -> new ForgeFxPayload(buf.readBlockPos(), buf.readEnum(ForgingGame.Event.class), buf.readEnum(ForgingGame.Stage.class),
            buf.readInt(), buf.readFloat()));

    @Override
    public Type<ForgeFxPayload> type() {
        return TYPE;
    }

    static void handle(ForgeFxPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> ForgeClient.onFx(payload));
    }
}
