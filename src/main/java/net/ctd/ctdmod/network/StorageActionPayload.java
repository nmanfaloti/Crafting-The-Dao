package net.ctd.ctdmod.network;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.formation.storage.StorageAction;
import net.ctd.ctdmod.menu.StorageMenu;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * Client to server: what the player does with the chests of the open {@link StorageMenu}.
 *
 * @param item which item to take, empty to store
 */
public record StorageActionPayload(int containerId, StorageAction action, ItemStack item)
        implements CustomPacketPayload {
    public static final Type<StorageActionPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "storage_action"));

    public static final StreamCodec<RegistryFriendlyByteBuf, StorageActionPayload> STREAM_CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.VAR_INT, StorageActionPayload::containerId,
                    StorageAction.STREAM_CODEC, StorageActionPayload::action,
                    ItemStack.OPTIONAL_STREAM_CODEC, StorageActionPayload::item,
                    StorageActionPayload::new);

    void handle(Player player) {
        if (player.containerMenu instanceof StorageMenu menu && menu.containerId == containerId) {
            menu.handle(action, item);
        }
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
