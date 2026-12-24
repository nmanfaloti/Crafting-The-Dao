package net.ctd.ctdmod.formation.rune.effect;

import com.mojang.serialization.MapCodec;

import net.minecraft.network.chat.Component;

/** Sends the projectiles the formation repels back to who shot them, whatever its strength. */
public record ReturnToShooterEffect() implements RuneEffect {
    public static final MapCodec<ReturnToShooterEffect> CODEC = MapCodec.unit(new ReturnToShooterEffect());

    @Override
    public MapCodec<ReturnToShooterEffect> codec() {
        return CODEC;
    }

    @Override
    public Component describe(float strength) {
        return RuneEffect.line("return_to_shooter");
    }
}
