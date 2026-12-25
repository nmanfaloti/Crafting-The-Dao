package net.ctd.ctdmod.formation.rune.effect;

import com.mojang.serialization.MapCodec;

import net.minecraft.network.chat.Component;

/** Animals go through the rifts of the formation, whatever its level. */
public record LetAnimalsEffect() implements RuneEffect {
    public static final MapCodec<LetAnimalsEffect> CODEC = MapCodec.unit(new LetAnimalsEffect());

    @Override
    public MapCodec<LetAnimalsEffect> codec() {
        return CODEC;
    }

    @Override
    public Component describe(float strength) {
        return RuneEffect.line("let_animals");
    }
}
