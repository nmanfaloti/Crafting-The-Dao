package net.ctd.ctdmod.formation.rune.effect;

import com.mojang.serialization.MapCodec;

import net.minecraft.network.chat.Component;

/** The phantom blocks stop the projectiles of the enemies. */
public record StopProjectilesEffect() implements RuneEffect {
    public static final MapCodec<StopProjectilesEffect> CODEC = MapCodec.unit(new StopProjectilesEffect());

    @Override
    public MapCodec<StopProjectilesEffect> codec() {
        return CODEC;
    }

    @Override
    public Component describe(float strength) {
        return RuneEffect.line("stop_projectiles");
    }
}
