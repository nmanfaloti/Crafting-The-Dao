package net.ctd.ctdmod.formation.rune.effect;

import com.mojang.serialization.MapCodec;
import net.ctd.ctdmod.formation.ActiveFormation;
import net.ctd.ctdmod.formation.effect.FormationStun;
import net.minecraft.network.chat.Component;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.entity.LivingEntity;

/** The enemies hit by the formation cannot move for a moment, see {@link FormationStun}. */
public record StunEffect(float seconds) implements StrikeEffect {
    public static final MapCodec<StunEffect> CODEC = ExtraCodecs.POSITIVE_FLOAT.fieldOf("seconds")
            .xmap(StunEffect::new, StunEffect::seconds);

    @Override
    public MapCodec<StunEffect> codec() {
        return CODEC;
    }

    @Override
    public Component describe(float strength) {
        return RuneEffect.line("stun", RuneEffect.number(seconds * strength));
    }

    @Override
    public void onStrike(ActiveFormation formation, LivingEntity target, float dealt, float power) {
        FormationStun.hold(target, seconds * power);
    }
}
