package net.ctd.ctdmod.alchemy.pill;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;

import net.ctd.ctdmod.core.definition.CTDRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/**
 * One thing a pill does when swallowed, written in the pill's JSON as
 * {@code {"type": "ctdmod:heal", "instant": 4, ...}}. The kinds of effects are registered in
 * {@link PillEffects} (or by an addon) in the {@link CTDRegistries#PILL_EFFECT_TYPES} registry.
 */
public interface PillEffect {
    Codec<PillEffect> CODEC = Codec.lazyInitialized(() ->
            CTDRegistries.PILL_EFFECT_TYPES.byNameCodec().dispatch(PillEffect::codec, codec -> codec));

    /**
     * Applies the effect, server side.
     *
     * @param potency how strong the effect is: the pill's grade, lowered by the swallower's toxicity
     *                (1 = the base values written in the JSON)
     */
    void apply(ServerPlayer player, float potency);

    /** One tooltip line saying what the effect does at this potency. */
    Component describe(float potency);

    MapCodec<? extends PillEffect> codec();
}
