package net.ctd.ctdmod.formation.rune.effect;

import com.mojang.serialization.MapCodec;

import net.ctd.ctdmod.formation.ActiveFormation;
import net.ctd.ctdmod.formation.effect.FormationStrike;
import net.minecraft.network.chat.Component;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.entity.LivingEntity;

/** Hurts the enemies each time a labyrinth brings them back. */
public record HurtReturnedEffect(float damage) implements ReturnEffect {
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

    @Override
    public void onReturn(ActiveFormation formation, LivingEntity enemy, float strength) {
        FormationStrike.hit(formation, enemy, FormationStrike.PRESSURE, damage * strength);
    }
}
