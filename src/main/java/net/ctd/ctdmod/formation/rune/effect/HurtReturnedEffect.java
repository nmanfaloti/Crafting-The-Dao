package net.ctd.ctdmod.formation.rune.effect;

import com.mojang.serialization.MapCodec;

import net.minecraft.network.chat.Component;
import net.minecraft.util.ExtraCodecs;

/** Hurts the enemies each time a labyrinth brings them back. */
public record HurtReturnedEffect(float damage) implements RuneEffect {
    public static final MapCodec<HurtReturnedEffect> CODEC = ExtraCodecs.POSITIVE_FLOAT.fieldOf("damage")
            .xmap(HurtReturnedEffect::new, HurtReturnedEffect::damage);

    @Override
    public MapCodec<HurtReturnedEffect> codec() {
        return CODEC;
    }

    @Override
    public Component describe(float strength) {
        return RuneEffect.line("hurt_returned", RuneEffect.number(damage * strength));
    }
}
