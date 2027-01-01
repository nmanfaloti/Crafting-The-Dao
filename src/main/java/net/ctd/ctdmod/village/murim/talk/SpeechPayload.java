package net.ctd.ctdmod.village.murim.talk;

import java.util.List;
import java.util.Optional;

import net.ctd.ctdmod.CTDMod;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

/** Server to client: what someone says to the player, and what can be answered. */
public record SpeechPayload(int page, Component name, Component role, Component line, List<Option> options) implements CustomPacketPayload {
    /** @param refusal why it cannot be chosen */
    public record Option(Component text, ItemStack icon, ItemStack price, Optional<Component> refusal) {
        private static final StreamCodec<RegistryFriendlyByteBuf, Option> STREAM_CODEC = StreamCodec.composite(
                ComponentSerialization.STREAM_CODEC, Option::text, ItemStack.OPTIONAL_STREAM_CODEC, Option::icon, ItemStack.OPTIONAL_STREAM_CODEC, Option::price,
                ComponentSerialization.OPTIONAL_STREAM_CODEC, Option::refusal, Option::new);
    }

    public static final Type<SpeechPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "speech"));
    public static final StreamCodec<RegistryFriendlyByteBuf, SpeechPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, SpeechPayload::page, ComponentSerialization.STREAM_CODEC, SpeechPayload::name, ComponentSerialization.STREAM_CODEC, SpeechPayload::role,
            ComponentSerialization.STREAM_CODEC, SpeechPayload::line, Option.STREAM_CODEC.apply(ByteBufCodecs.list()), SpeechPayload::options, SpeechPayload::new);

    @Override
    public Type<SpeechPayload> type() {
        return TYPE;
    }
}
