package net.ctd.ctdmod.network;

import io.netty.buffer.ByteBuf;
import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.formation.sect.SectEdit;
import net.ctd.ctdmod.formation.sect.SectViewers;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

/** Client to server: a change of the names or of the groups of the formations of the player. */
public record SectEditPayload(SectEdit edit, SectEdit.Args args) implements CustomPacketPayload {
    public static final Type<SectEditPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "sect_edit"));

    public static final StreamCodec<ByteBuf, SectEditPayload> STREAM_CODEC = StreamCodec.composite(
            SectEdit.STREAM_CODEC, SectEditPayload::edit,
            SectEdit.Args.STREAM_CODEC, SectEditPayload::args,
            SectEditPayload::new);

    void handle(Player sender) {
        if (sender instanceof ServerPlayer player) {
            SectViewers.sendList(player, edit.run(player, args));
        }
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
