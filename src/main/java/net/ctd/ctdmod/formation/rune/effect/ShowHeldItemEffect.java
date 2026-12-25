package net.ctd.ctdmod.formation.rune.effect;

import com.mojang.serialization.MapCodec;

import net.minecraft.network.chat.Component;

/** A formation that watches its zone also tells what the visitors hold, whatever its strength. */
public record ShowHeldItemEffect() implements RuneEffect {
    public static final MapCodec<ShowHeldItemEffect> CODEC = MapCodec.unit(new ShowHeldItemEffect());

    @Override
    public MapCodec<ShowHeldItemEffect> codec() {
        return CODEC;
    }

    @Override
    public Component describe(float strength) {
        return RuneEffect.line("show_held_item");
    }
}
