package net.ctd.ctdmod.formation;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.StreamCodec;

/**
 * Something the owner can ask the effect of a running formation, from its screen.
 *
 * @param name        short enough for a button
 * @param description what it does now, and its cost
 */
public record CenterAction(Component name, Component description) {
    public static final StreamCodec<RegistryFriendlyByteBuf, CenterAction> STREAM_CODEC = StreamCodec.composite(
            ComponentSerialization.STREAM_CODEC, CenterAction::name,
            ComponentSerialization.STREAM_CODEC, CenterAction::description,
            CenterAction::new);
}
