package net.ctd.ctdmod.formation.rune.effect;

import com.mojang.serialization.MapCodec;

import net.ctd.ctdmod.formation.ActiveFormation;
import net.ctd.ctdmod.formation.effect.FormationPush;
import net.minecraft.network.chat.Component;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.entity.LivingEntity;

/**
 * Pushes the enemies the formation hits away from its centre.
 *
 * @param blocks how far they go on flat ground
 */
public record RepelEffect(float blocks) implements StrikeEffect {
    public static final MapCodec<RepelEffect> CODEC = ExtraCodecs.POSITIVE_FLOAT.fieldOf("blocks")
            .xmap(RepelEffect::new, RepelEffect::blocks);

    @Override
    public MapCodec<RepelEffect> codec() {
        return CODEC;
    }

    @Override
    public Component describe(float strength) {
        return RuneEffect.line("repel", RuneEffect.number(blocks * strength));
    }

    @Override
    public void onStrike(ActiveFormation formation, LivingEntity target, float dealt, float power) {
        FormationPush.away(target, formation.shape().core().getCenter(), blocks * power);
    }
}
