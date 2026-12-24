package net.ctd.ctdmod.formation.rune.effect;

import com.mojang.serialization.MapCodec;

import net.ctd.ctdmod.formation.ActiveFormation;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ExtraCodecs;

/** Sets on fire who destroys a monster of a mist. */
public record BurnDestroyerEffect(float seconds) implements IllusionEffect {
    public static final MapCodec<BurnDestroyerEffect> CODEC = ExtraCodecs.POSITIVE_FLOAT.fieldOf("seconds")
            .xmap(BurnDestroyerEffect::new, BurnDestroyerEffect::seconds);

    @Override
    public MapCodec<BurnDestroyerEffect> codec() {
        return CODEC;
    }

    @Override
    public Component describe(float strength) {
        return RuneEffect.line("burn_destroyer", RuneEffect.number(seconds * strength));
    }

    @Override
    public void onDestroyed(ActiveFormation formation, ServerPlayer victim, float strength) {
        victim.igniteForSeconds(seconds * strength);
    }
}
