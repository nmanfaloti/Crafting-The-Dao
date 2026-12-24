package net.ctd.ctdmod.formation.rune.effect;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;

import net.ctd.ctdmod.formation.ActiveFormation;
import net.ctd.ctdmod.formation.FormationHealing;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;

/**
 * Heals the owner with the damage of the formation, while they are in its zone.
 *
 * @param share of the health the enemy lost
 */
public record DrainEffect(float share) implements StrikeEffect {
    public static final MapCodec<DrainEffect> CODEC = Codec.floatRange(0, 1).fieldOf("share")
            .xmap(DrainEffect::new, DrainEffect::share);

    @Override
    public MapCodec<DrainEffect> codec() {
        return CODEC;
    }

    @Override
    public Component describe(float strength) {
        return RuneEffect.line("drain", RuneEffect.number(share * strength * 100));
    }

    @Override
    public void onStrike(ActiveFormation formation, LivingEntity target, float dealt, float power) {
        formation.onlineOwner()
                .filter(owner -> owner.level() == formation.level() && owner.isAlive()
                        && formation.shape().contains(owner.position()))
                .ifPresent(owner -> FormationHealing.heal(owner, dealt * share * power));
    }
}
