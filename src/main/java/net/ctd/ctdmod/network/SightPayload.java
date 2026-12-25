package net.ctd.ctdmod.network;

import net.ctd.ctdmod.CTDMod;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.codec.NeoForgeStreamCodecs;

/**
 * Server to client: a formation lets this player see an entity better than the others do.
 *
 * @param entity network id
 * @param ticks  how long it lasts
 */
public record SightPayload(int entity, Sight sight, int ticks) implements CustomPacketPayload {
    public enum Sight {
        /** Seen although it is invisible. */
        REVEALED,
        /** With an outline, also through the walls. */
        HIGHLIGHTED
    }

    public static final Type<SightPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "sight"));

    public static final StreamCodec<RegistryFriendlyByteBuf, SightPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, SightPayload::entity,
            NeoForgeStreamCodecs.enumCodec(Sight.class), SightPayload::sight,
            ByteBufCodecs.VAR_INT, SightPayload::ticks,
            SightPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
