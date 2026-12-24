package net.ctd.ctdmod.formation.rune.effect;

import com.mojang.serialization.MapCodec;

import net.minecraft.network.chat.Component;
import net.minecraft.util.ExtraCodecs;

/** A formation that watches its zone remembers more visits. */
public record RememberVisitsEffect(int visits) implements RuneEffect {
    public static final MapCodec<RememberVisitsEffect> CODEC = ExtraCodecs.POSITIVE_INT.fieldOf("visits")
            .xmap(RememberVisitsEffect::new, RememberVisitsEffect::visits);

    @Override
    public MapCodec<RememberVisitsEffect> codec() {
        return CODEC;
    }

    @Override
    public Component describe(float strength) {
        return RuneEffect.line("remember_visits", Math.round(visits * strength));
    }
}
