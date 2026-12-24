package net.ctd.ctdmod.network;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.alchemy.flame.PlayerFlame;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Client to server: use this one of my flames. */
public record ChooseFlamePayload(ResourceLocation flame) implements CustomPacketPayload {
    public static final Type<ChooseFlamePayload> TYPE =
        new Type<>(ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "choose_flame"));

    public static final StreamCodec<RegistryFriendlyByteBuf, ChooseFlamePayload> STREAM_CODEC = StreamCodec.composite(
        ResourceLocation.STREAM_CODEC, ChooseFlamePayload::flame,
        ChooseFlamePayload::new);

    @Override
    public Type<ChooseFlamePayload> type() {
        return TYPE;
    }

    public static final class Handler {
        public static void handle(ChooseFlamePayload payload, IPayloadContext context) {
            context.enqueueWork(() -> {
                if (context.player() instanceof ServerPlayer player) {
                    PlayerFlame.set(player, PlayerFlame.all(player).using(payload.flame()));
                }
            });
        }
    }
}
