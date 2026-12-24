package net.ctd.ctdmod.formation.rune.effect;

import com.mojang.serialization.MapCodec;
import net.minecraft.network.chat.Component;
import net.minecraft.util.ExtraCodecs;

/** Strangers only see the giant swords from close to them. */
public record HideSwordsEffect(float blocks) implements RuneEffect {
    public static final MapCodec<HideSwordsEffect> CODEC = ExtraCodecs.POSITIVE_FLOAT.fieldOf("blocks")
            .xmap(HideSwordsEffect::new, HideSwordsEffect::blocks);

    @Override
    public MapCodec<HideSwordsEffect> codec() {
        return CODEC;
    }

    @Override
    public Component describe(float strength) {
        return RuneEffect.line("hide_swords", RuneEffect.number(blocks));
    }
}
