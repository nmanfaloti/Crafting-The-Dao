package net.ctd.ctdmod.network;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.combat.style.StyleKnowledge;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Client to server: the style a player wants to fight in, or the name of a weapon to fight plainly with it. */
public record ChooseStylePayload(String style) implements CustomPacketPayload {
    public static final Type<ChooseStylePayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "choose_style"));

    private static final int LONGEST = 64;
    public static final StreamCodec<RegistryFriendlyByteBuf, ChooseStylePayload> STREAM_CODEC = StreamCodec.composite(
        ByteBufCodecs.stringUtf8(LONGEST), ChooseStylePayload::style, ChooseStylePayload::new);

    @Override
    public Type<ChooseStylePayload> type() {
        return TYPE;
    }

    public static final class Handler {
        public static void handle(ChooseStylePayload payload, IPayloadContext context) {
            context.enqueueWork(() -> {
                if (context.player() instanceof ServerPlayer player) {
                    StyleKnowledge.set(player, StyleKnowledge.of(player).using(payload.style()));
                }
            });
        }
    }
}
