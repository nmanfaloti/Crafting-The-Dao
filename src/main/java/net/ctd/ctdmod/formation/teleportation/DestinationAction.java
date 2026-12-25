package net.ctd.ctdmod.formation.teleportation;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.neoforged.neoforge.network.codec.NeoForgeStreamCodecs;

/** What a player can ask about a {@link Destination}. */
public enum DestinationAction {
    OPEN,
    /** For the owner only, as the next one. */
    RENAME,
    REMOVE;

    public static final StreamCodec<FriendlyByteBuf, DestinationAction> STREAM_CODEC =
            NeoForgeStreamCodecs.enumCodec(DestinationAction.class);
}
