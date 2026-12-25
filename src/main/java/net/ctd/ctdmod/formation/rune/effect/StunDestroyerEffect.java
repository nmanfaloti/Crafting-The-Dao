package net.ctd.ctdmod.formation.rune.effect;

import com.mojang.serialization.MapCodec;
import net.ctd.ctdmod.formation.ActiveFormation;
import net.ctd.ctdmod.formation.effect.FormationStun;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ExtraCodecs;

/** Destroying a false monster holds the player for a moment, see {@link FormationStun}. */
public record StunDestroyerEffect(float seconds) implements IllusionEffect {
    public static final MapCodec<StunDestroyerEffect> CODEC = ExtraCodecs.POSITIVE_FLOAT.fieldOf("seconds")
            .xmap(StunDestroyerEffect::new, StunDestroyerEffect::seconds);

    @Override
    public MapCodec<StunDestroyerEffect> codec() {
        return CODEC;
    }

    @Override
    public Component describe(float strength) {
        return RuneEffect.line("stun_destroyer", RuneEffect.number(seconds * strength));
    }

    @Override
    public void onDestroyed(ActiveFormation formation, ServerPlayer victim, float strength) {
        FormationStun.hold(victim, seconds * strength * formation.efficiency());
    }
}
