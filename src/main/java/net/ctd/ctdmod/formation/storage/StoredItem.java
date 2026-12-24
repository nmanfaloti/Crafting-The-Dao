package net.ctd.ctdmod.formation.storage;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;

/**
 * An item of the linked chests.
 *
 * @param item  a stack of one
 * @param count how many all the chests hold together
 */
public record StoredItem(ItemStack item, int count) {
    public static final StreamCodec<RegistryFriendlyByteBuf, StoredItem> STREAM_CODEC = StreamCodec.composite(
            ItemStack.STREAM_CODEC, StoredItem::item,
            ByteBufCodecs.VAR_INT, StoredItem::count,
            StoredItem::new);
}
