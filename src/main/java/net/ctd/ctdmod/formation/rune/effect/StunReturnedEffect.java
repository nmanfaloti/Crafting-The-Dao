package net.ctd.ctdmod.formation.rune.effect;

import com.mojang.serialization.MapCodec;
import net.ctd.ctdmod.formation.ActiveFormation;
import net.ctd.ctdmod.formation.effect.FormationStun;
import net.minecraft.network.chat.Component;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.entity.LivingEntity;

/** The enemies brought back by a labyrinth cannot move for a moment, see {@link FormationStun}. */
public record StunReturnedEffect(float seconds) implements ReturnEffect {
    public static final MapCodec<StunReturnedEffect> CODEC = ExtraCodecs.POSITIVE_FLOAT.fieldOf("seconds")
            .xmap(StunReturnedEffect::new, StunReturnedEffect::seconds);

    @Override
    public MapCodec<StunReturnedEffect> codec() {
        return CODEC;
    }

    @Override
    public Component describe(float strength) {
        return RuneEffect.line("stun_returned", RuneEffect.number(seconds * strength));
    }

    @Override
    public void onReturn(ActiveFormation formation, LivingEntity enemy, float strength) {
        FormationStun.hold(enemy, seconds * strength * formation.efficiency());
    }
}
