package net.ctd.ctdmod.network;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.formation.fusion.room.RoomList;
import net.ctd.ctdmod.menu.SecretRoomMenu;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;

/** Server to client: what the open {@link SecretRoomMenu} shows. */
public record SecretRoomsPayload(int containerId, RoomList list) implements CustomPacketPayload {
    public static final Type<SecretRoomsPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "secret_rooms"));

    public static final StreamCodec<RegistryFriendlyByteBuf, SecretRoomsPayload> STREAM_CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.VAR_INT, SecretRoomsPayload::containerId,
                    RoomList.STREAM_CODEC, SecretRoomsPayload::list,
                    SecretRoomsPayload::new);

    void handle(Player player) {
        if (player.containerMenu instanceof SecretRoomMenu menu && menu.containerId == containerId) {
            menu.update(list);
        }
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
