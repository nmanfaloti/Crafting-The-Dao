package net.ctd.ctdmod.formation.rune.effect;

import com.mojang.serialization.MapCodec;
import net.ctd.ctdmod.core.definition.CTDMobEffects;
import net.ctd.ctdmod.formation.ActiveFormation;
import net.minecraft.network.chat.Component;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;

/** The enemies brought back by a labyrinth see nothing for a moment. */
public record BlindReturnedEffect(float seconds) implements ReturnEffect {
    public static final MapCodec<BlindReturnedEffect> CODEC = ExtraCodecs.POSITIVE_FLOAT.fieldOf("seconds")
            .xmap(BlindReturnedEffect::new, BlindReturnedEffect::seconds);

    @Override
    public MapCodec<BlindReturnedEffect> codec() {
        return CODEC;
    }

    @Override
    public Component describe(float strength) {
        return RuneEffect.line("blind_returned", RuneEffect.number(seconds * strength));
    }

    @Override
    public void onReturn(ActiveFormation formation, LivingEntity enemy, float strength) {
        enemy.addEffect(new MobEffectInstance(MobEffects.BLINDNESS,
                CTDMobEffects.ticks(seconds * strength * formation.efficiency()), 0, false, false, true));
    }
}
