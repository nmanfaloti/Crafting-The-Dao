package net.ctd.ctdmod.network;

import io.netty.buffer.ByteBuf;
import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.formation.guest.GuestViewers;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

/** Client to server: the player opens the list of their guests. */
public record SectGuestsRequestPayload() implements CustomPacketPayload {
    public static final Type<SectGuestsRequestPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "sect_guests_request"));

    public static final StreamCodec<ByteBuf, SectGuestsRequestPayload> STREAM_CODEC =
            StreamCodec.unit(new SectGuestsRequestPayload());

    void handle(Player sender) {
        if (sender instanceof ServerPlayer player) {
            GuestViewers.send(player, Component.empty());
        }
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
