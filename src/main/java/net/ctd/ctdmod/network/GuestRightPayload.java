package net.ctd.ctdmod.network;

import java.util.UUID;

import io.netty.buffer.ByteBuf;
import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.formation.guest.GuestRight;
import net.ctd.ctdmod.menu.FormationMenu;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;

/** Client to server: the owner of the formation of the open {@link FormationMenu} gives or takes back a right. */
public record GuestRightPayload(int containerId, UUID guest, GuestRight right) implements CustomPacketPayload {
    public static final Type<GuestRightPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "guest_right"));

    public static final StreamCodec<ByteBuf, GuestRightPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, GuestRightPayload::containerId,
            UUIDUtil.STREAM_CODEC, GuestRightPayload::guest,
            GuestRight.STREAM_CODEC, GuestRightPayload::right,
            GuestRightPayload::new);

    void handle(Player player) {
        if (player.containerMenu instanceof FormationMenu menu && menu.containerId == containerId) {
            menu.toggleRight(guest, right);
        }
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
