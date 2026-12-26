package net.ctd.ctdmod.network;

import java.util.Optional;

import io.netty.buffer.ByteBuf;
import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.formation.sect.SectViewers;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

/**
 * Client to server: the player looks at the list of their formations.
 *
 * @param opened whether they just opened it
 * @param chosen the formation they want to know more about
 */
public record SectRequestPayload(boolean opened, Optional<GlobalPos> chosen) implements CustomPacketPayload {
    public static final Type<SectRequestPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "sect_request"));

    public static final StreamCodec<ByteBuf, SectRequestPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.BOOL, SectRequestPayload::opened,
            GlobalPos.STREAM_CODEC.apply(ByteBufCodecs::optional), SectRequestPayload::chosen,
            SectRequestPayload::new);

    void handle(Player sender) {
        if (sender instanceof ServerPlayer player) {
            SectViewers.refresh(player, opened, chosen);
        }
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
