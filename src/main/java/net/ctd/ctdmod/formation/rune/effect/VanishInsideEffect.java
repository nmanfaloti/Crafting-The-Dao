package net.ctd.ctdmod.formation.rune.effect;

import com.mojang.serialization.MapCodec;

import net.minecraft.network.chat.Component;

/** For strangers, a phantom block only vanishes once they are in it. */
public record VanishInsideEffect() implements RuneEffect {
    public static final MapCodec<VanishInsideEffect> CODEC = MapCodec.unit(new VanishInsideEffect());

    @Override
    public MapCodec<VanishInsideEffect> codec() {
        return CODEC;
    }

    @Override
    public Component describe(float strength) {
        return RuneEffect.line("vanish_inside");
    }
}
