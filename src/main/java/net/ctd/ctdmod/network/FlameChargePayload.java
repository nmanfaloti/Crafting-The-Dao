package net.ctd.ctdmod.network;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.client.flame.FlameFx;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Server to clients: a player starts gathering a flame, or stops (power 0). */
public record FlameChargePayload(int player, ResourceLocation flame, float power, float growth) implements CustomPacketPayload {
    public static final Type<FlameChargePayload> TYPE =
        new Type<>(ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "flame_charge"));

    public static final StreamCodec<RegistryFriendlyByteBuf, FlameChargePayload> STREAM_CODEC = StreamCodec.composite(
        ByteBufCodecs.VAR_INT, FlameChargePayload::player,
        ResourceLocation.STREAM_CODEC, FlameChargePayload::flame,
        ByteBufCodecs.FLOAT, FlameChargePayload::power,
        ByteBufCodecs.FLOAT, FlameChargePayload::growth,
        FlameChargePayload::new);

    @Override
    public Type<FlameChargePayload> type() {
        return TYPE;
    }

    public static final class Handler {
        public static void handle(FlameChargePayload payload, IPayloadContext context) {
            context.enqueueWork(() -> FlameFx.charge(payload));
        }
    }
}
