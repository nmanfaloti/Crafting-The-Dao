package net.ctd.ctdmod.network;

import io.netty.buffer.ByteBuf;
import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.formation.QiGift;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

/** Client to server: the player gives some Qi to the formation whose centre they look at. */
public record FormationQiPayload() implements CustomPacketPayload {
    public static final Type<FormationQiPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "formation_qi"));

    public static final StreamCodec<ByteBuf, FormationQiPayload> STREAM_CODEC =
            StreamCodec.unit(new FormationQiPayload());

    void handle(Player sender) {
        if (sender instanceof ServerPlayer player) {
            QiGift.give(player);
        }
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
