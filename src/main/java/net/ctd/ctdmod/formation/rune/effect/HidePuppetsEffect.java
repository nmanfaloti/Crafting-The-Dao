package net.ctd.ctdmod.formation.rune.effect;

import com.mojang.serialization.MapCodec;
import net.minecraft.network.chat.Component;
import net.minecraft.util.ExtraCodecs;

/** Strangers only see the puppets of the formation from close to them. */
public record HidePuppetsEffect(float blocks) implements RuneEffect {
    public static final MapCodec<HidePuppetsEffect> CODEC = ExtraCodecs.POSITIVE_FLOAT.fieldOf("blocks")
            .xmap(HidePuppetsEffect::new, HidePuppetsEffect::blocks);

    @Override
    public MapCodec<HidePuppetsEffect> codec() {
        return CODEC;
    }

    @Override
    public Component describe(float strength) {
        return RuneEffect.line("hide_puppets", RuneEffect.number(blocks));
    }
}
