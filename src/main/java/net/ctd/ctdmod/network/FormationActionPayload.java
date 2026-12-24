package net.ctd.ctdmod.network;

import io.netty.buffer.ByteBuf;
import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.formation.FormationAction;
import net.ctd.ctdmod.menu.FormationMenu;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;

/** Client to server: a button of the open {@link FormationMenu}. */
public record FormationActionPayload(int containerId, FormationAction action) implements CustomPacketPayload {
    public static final Type<FormationActionPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "formation_action"));

    public static final StreamCodec<ByteBuf, FormationActionPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, FormationActionPayload::containerId,
            FormationAction.STREAM_CODEC, FormationActionPayload::action,
            FormationActionPayload::new);

    void handle(Player player) {
        if (player.containerMenu instanceof FormationMenu menu && menu.containerId == containerId) {
            menu.handle(action);
        }
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
