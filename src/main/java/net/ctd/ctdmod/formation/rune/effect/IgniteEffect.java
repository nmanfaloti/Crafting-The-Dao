package net.ctd.ctdmod.formation.rune.effect;

import com.mojang.serialization.MapCodec;

import net.ctd.ctdmod.formation.ActiveFormation;
import net.minecraft.network.chat.Component;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.entity.LivingEntity;

/** Sets on fire the enemies the formation hits. */
public record IgniteEffect(float seconds) implements StrikeEffect {
    public static final MapCodec<IgniteEffect> CODEC = ExtraCodecs.POSITIVE_FLOAT.fieldOf("seconds")
            .xmap(IgniteEffect::new, IgniteEffect::seconds);

    @Override
    public MapCodec<IgniteEffect> codec() {
        return CODEC;
    }

    @Override
    public Component describe(float strength) {
        return RuneEffect.line("ignite", RuneEffect.number(seconds * strength));
    }

    @Override
    public void onStrike(ActiveFormation formation, LivingEntity target, float dealt, float power) {
        target.igniteForSeconds(seconds * power);
    }
}
