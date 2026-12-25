package net.ctd.ctdmod.formation.rune.effect;

import com.mojang.serialization.MapCodec;
import net.minecraft.network.chat.Component;

/** A formation that watches its zone tells how long an intruder stayed when they leave, whatever its strength. */
public record TellStayEffect() implements RuneEffect {
    public static final MapCodec<TellStayEffect> CODEC = MapCodec.unit(new TellStayEffect());

    @Override
    public MapCodec<TellStayEffect> codec() {
        return CODEC;
    }

    @Override
    public Component describe(float strength) {
        return RuneEffect.line("tell_stay");
    }
}
