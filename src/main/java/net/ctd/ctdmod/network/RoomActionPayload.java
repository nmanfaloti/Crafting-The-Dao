package net.ctd.ctdmod.network;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.formation.fusion.room.RoomAction;
import net.ctd.ctdmod.formation.sect.SectEdit;
import net.ctd.ctdmod.menu.SecretRoomMenu;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;

/**
 * Client to server: what the owner does with a room of the open {@link SecretRoomMenu}.
 *
 * @param room which one, from 0
 * @param name the new one, when it is to rename
 */
public record RoomActionPayload(int containerId, RoomAction action, int room, String name)
        implements CustomPacketPayload {
    public static final Type<RoomActionPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "room_action"));

    public static final StreamCodec<RegistryFriendlyByteBuf, RoomActionPayload> STREAM_CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.VAR_INT, RoomActionPayload::containerId,
                    RoomAction.STREAM_CODEC, RoomActionPayload::action,
                    ByteBufCodecs.VAR_INT, RoomActionPayload::room,
                    ByteBufCodecs.stringUtf8(SectEdit.MAX_NAME_LENGTH), RoomActionPayload::name,
                    RoomActionPayload::new);

    void handle(Player player) {
        if (player.containerMenu instanceof SecretRoomMenu menu && menu.containerId == containerId) {
            menu.handle(action, room, name);
        }
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
