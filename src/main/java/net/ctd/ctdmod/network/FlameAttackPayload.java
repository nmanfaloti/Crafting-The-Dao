package net.ctd.ctdmod.network;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.alchemy.flame.FlameCaster;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Client to server: the attack key is pressed, or released. */
public record FlameAttackPayload(boolean held) implements CustomPacketPayload {
    public static final Type<FlameAttackPayload> TYPE =
        new Type<>(ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "flame_attack"));

    public static final StreamCodec<RegistryFriendlyByteBuf, FlameAttackPayload> STREAM_CODEC = StreamCodec.composite(
        ByteBufCodecs.BOOL, FlameAttackPayload::held,
        FlameAttackPayload::new);

    @Override
    public Type<FlameAttackPayload> type() {
        return TYPE;
    }

    public static final class Handler {
        public static void handle(FlameAttackPayload payload, IPayloadContext context) {
            context.enqueueWork(() -> {
                if (context.player() instanceof ServerPlayer player) {
                    FlameCaster.onKey(player, payload.held());
                }
            });
        }
    }
}
