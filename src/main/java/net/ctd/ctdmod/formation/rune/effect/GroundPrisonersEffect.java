package net.ctd.ctdmod.formation.rune.effect;

import com.mojang.serialization.MapCodec;
import net.minecraft.network.chat.Component;

/** The prisoners of a formation can neither fly nor glide, whatever its strength. */
public record GroundPrisonersEffect() implements RuneEffect {
    public static final MapCodec<GroundPrisonersEffect> CODEC = MapCodec.unit(new GroundPrisonersEffect());

    @Override
    public MapCodec<GroundPrisonersEffect> codec() {
        return CODEC;
    }

    @Override
    public Component describe(float strength) {
        return RuneEffect.line("ground_prisoners");
    }
}
