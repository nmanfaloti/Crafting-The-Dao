package net.ctd.ctdmod.network;

import java.util.List;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.formation.storage.StoredItem;
import net.ctd.ctdmod.menu.StorageMenu;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;

/**
 * Server to client: what changed in the chests of the open {@link StorageMenu}.
 *
 * @param changes the new counts of the items that changed, 0 if there is none left
 */
public record StorageContentsPayload(int containerId, List<StoredItem> changes, int chestCount, int freeSlots)
        implements CustomPacketPayload {
    public static final Type<StorageContentsPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "storage_contents"));

    public static final StreamCodec<RegistryFriendlyByteBuf, StorageContentsPayload> STREAM_CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.VAR_INT, StorageContentsPayload::containerId,
                    StoredItem.STREAM_CODEC.apply(ByteBufCodecs.list()), StorageContentsPayload::changes,
                    ByteBufCodecs.VAR_INT, StorageContentsPayload::chestCount,
                    ByteBufCodecs.VAR_INT, StorageContentsPayload::freeSlots,
                    StorageContentsPayload::new);

    void handle(Player player) {
        if (player.containerMenu instanceof StorageMenu menu && menu.containerId == containerId) {
            menu.update(changes, chestCount, freeSlots);
        }
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
