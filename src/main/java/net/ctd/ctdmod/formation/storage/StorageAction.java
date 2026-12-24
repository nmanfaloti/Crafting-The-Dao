package net.ctd.ctdmod.formation.storage;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.neoforged.neoforge.network.codec.NeoForgeStreamCodecs;

/** What a player can do with the items of the linked chests. */
public enum StorageAction {
    /** Takes a stack in hand. */
    TAKE_STACK,
    /** Takes half a stack in hand. */
    TAKE_HALF,
    /** Sends a stack to the player's inventory. */
    TAKE_TO_INVENTORY,
    /** Stores all the items in hand. */
    STORE_ALL,
    /** Stores one of the items in hand. */
    STORE_ONE;

    public static final StreamCodec<FriendlyByteBuf, StorageAction> STREAM_CODEC =
            NeoForgeStreamCodecs.enumCodec(StorageAction.class);
}
