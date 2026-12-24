package net.ctd.ctdmod.formation.rune.effect;

import com.mojang.serialization.MapCodec;
import net.minecraft.network.chat.Component;

/** Strangers do not see what the formation draws around its centre. Its blocks stay visible. */
public record HideCircleEffect() implements RuneEffect {
    public static final MapCodec<HideCircleEffect> CODEC = MapCodec.unit(new HideCircleEffect());

    @Override
    public MapCodec<HideCircleEffect> codec() {
        return CODEC;
    }

    @Override
    public Component describe(float strength) {
        return RuneEffect.line("hide_circle");
    }
}
