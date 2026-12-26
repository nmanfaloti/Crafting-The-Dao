package net.ctd.ctdmod.network;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.formation.guest.Guest;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * Server to client: the guests of the player, while they look at them.
 *
 * @param notice what to tell them about what they asked
 */
public record SectGuestsPayload(Map<UUID, Guest> guests, Optional<Component> notice) implements CustomPacketPayload {
    public static final Type<SectGuestsPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "sect_guests"));

    public static final StreamCodec<RegistryFriendlyByteBuf, SectGuestsPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.map(HashMap::new, UUIDUtil.STREAM_CODEC, Guest.STREAM_CODEC), SectGuestsPayload::guests,
            ComponentSerialization.OPTIONAL_STREAM_CODEC, SectGuestsPayload::notice,
            SectGuestsPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
