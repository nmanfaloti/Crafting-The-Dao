package net.ctd.ctdmod.formation.rune.effect;

import com.mojang.serialization.MapCodec;
import net.ctd.ctdmod.formation.ActiveFormation;
import net.minecraft.network.chat.Component;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.entity.LivingEntity;

/**
 * The hits of the formation hurt more under the rain or in water.
 *
 * @param share of the damage added to it
 */
public record HurtWetEffect(float share) implements RuneEffect {
    public static final MapCodec<HurtWetEffect> CODEC = ExtraCodecs.POSITIVE_FLOAT.fieldOf("share")
            .xmap(HurtWetEffect::new, HurtWetEffect::share);

    @Override
    public MapCodec<HurtWetEffect> codec() {
        return CODEC;
    }

    @Override
    public Component describe(float strength) {
        return RuneEffect.line("hurt_wet", RuneEffect.number(share * strength * 100));
    }

    /** Share of the damage added to a hit on a target. */
    public static float bonusOn(ActiveFormation formation, LivingEntity target) {
        return !target.isInWaterRainOrBubble() ? 0 : (float) formation.runes().effects(HurtWetEffect.class)
                .mapToDouble(applied -> applied.effect().share() * applied.strength()).sum();
    }
}
