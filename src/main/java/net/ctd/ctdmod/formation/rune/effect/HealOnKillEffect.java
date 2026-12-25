package net.ctd.ctdmod.formation.rune.effect;

import com.mojang.serialization.MapCodec;

import net.minecraft.network.chat.Component;
import net.minecraft.util.ExtraCodecs;

/** Gives more health back to the owner of a Blood Sacrifice for each enemy killed. */
public record HealOnKillEffect(float health) implements RuneEffect {
    public static final MapCodec<HealOnKillEffect> CODEC = ExtraCodecs.POSITIVE_FLOAT.fieldOf("health")
            .xmap(HealOnKillEffect::new, HealOnKillEffect::health);

    @Override
    public MapCodec<HealOnKillEffect> codec() {
        return CODEC;
    }

    @Override
    public Component describe(float strength) {
        return RuneEffect.line("heal_on_kill", RuneEffect.number(health * strength));
    }
}
