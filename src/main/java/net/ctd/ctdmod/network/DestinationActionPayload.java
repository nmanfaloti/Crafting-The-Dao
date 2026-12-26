package net.ctd.ctdmod.network;

import java.util.UUID;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.formation.teleportation.DestinationAction;
import net.ctd.ctdmod.formation.teleportation.SpatialLink;
import net.ctd.ctdmod.menu.DestinationMenu;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;

/**
 * Client to server: what the player does with a destination of the open {@link DestinationMenu}.
 *
 * @param name the new one, when it is to rename
 */
public record DestinationActionPayload(int containerId, DestinationAction action, UUID frequency, String name)
        implements CustomPacketPayload {
    public static final Type<DestinationActionPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "destination_action"));

    public static final StreamCodec<RegistryFriendlyByteBuf, DestinationActionPayload> STREAM_CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.VAR_INT, DestinationActionPayload::containerId,
                    DestinationAction.STREAM_CODEC, DestinationActionPayload::action,
                    UUIDUtil.STREAM_CODEC, DestinationActionPayload::frequency,
                    ByteBufCodecs.stringUtf8(SpatialLink.MAX_NAME_LENGTH), DestinationActionPayload::name,
                    DestinationActionPayload::new);

    void handle(Player player) {
        if (player.containerMenu instanceof DestinationMenu menu && menu.containerId == containerId) {
            menu.handle(action, frequency, name);
        }
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
