package net.ctd.ctdmod.recipe;

import com.mojang.serialization.Codec;

import net.ctd.ctdmod.core.definition.CTDRegistries;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.level.ServerLevel;

/**
 * Effect played in the world when a craft completes, named in recipe JSON as
 * {@code "on_complete": "ctdmod:lightning"}. New effects are registered in {@link CompletionEffects}
 * (or by an addon) in the {@link CTDRegistries#COMPLETION_EFFECTS} registry.
 */
@FunctionalInterface
public interface CompletionEffect {
    Codec<CompletionEffect> CODEC = CTDRegistries.COMPLETION_EFFECTS.byNameCodec();
    StreamCodec<RegistryFriendlyByteBuf, CompletionEffect> STREAM_CODEC =
            ByteBufCodecs.registry(CTDRegistries.COMPLETION_EFFECT_KEY);

    void apply(ServerLevel level, BlockPos pos);
}
