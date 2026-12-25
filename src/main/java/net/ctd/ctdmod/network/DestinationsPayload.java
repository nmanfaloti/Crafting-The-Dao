package net.ctd.ctdmod.network;

import java.util.List;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.formation.teleportation.Destination;
import net.ctd.ctdmod.menu.DestinationMenu;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;

/** Server to client: where the Teleportation of the open {@link DestinationMenu} can lead. */
public record DestinationsPayload(int containerId, List<Destination> destinations) implements CustomPacketPayload {
    public static final Type<DestinationsPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "destinations"));

    public static final StreamCodec<RegistryFriendlyByteBuf, DestinationsPayload> STREAM_CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.VAR_INT, DestinationsPayload::containerId,
                    Destination.STREAM_CODEC.apply(ByteBufCodecs.list()), DestinationsPayload::destinations,
                    DestinationsPayload::new);

    void handle(Player player) {
        if (player.containerMenu instanceof DestinationMenu menu && menu.containerId == containerId) {
            menu.update(destinations);
        }
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
