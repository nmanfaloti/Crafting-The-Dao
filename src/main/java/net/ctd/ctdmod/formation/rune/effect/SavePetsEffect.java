package net.ctd.ctdmod.formation.rune.effect;

import com.mojang.serialization.MapCodec;
import net.minecraft.network.chat.Component;

/** The Nirvana also saves the tamed animals of the friends. */
public record SavePetsEffect() implements RuneEffect {
    public static final MapCodec<SavePetsEffect> CODEC = MapCodec.unit(new SavePetsEffect());

    @Override
    public MapCodec<SavePetsEffect> codec() {
        return CODEC;
    }

    @Override
    public Component describe(float strength) {
        return RuneEffect.line("save_pets");
    }
}
