package net.ctd.ctdmod.formation.rune.effect;

import com.mojang.serialization.MapCodec;

import net.ctd.ctdmod.core.definition.CTDMobEffects;
import net.ctd.ctdmod.formation.ActiveFormation;
import net.ctd.ctdmod.formation.FormationHealing;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;

/** Gives regeneration to the players the formation saves. */
public record RegenerateEffect(float seconds) implements RebirthEffect {
    public static final MapCodec<RegenerateEffect> CODEC = ExtraCodecs.POSITIVE_FLOAT.fieldOf("seconds")
            .xmap(RegenerateEffect::new, RegenerateEffect::seconds);

    @Override
    public MapCodec<RegenerateEffect> codec() {
        return CODEC;
    }

    @Override
    public Component describe(float strength) {
        return RuneEffect.line("regenerate", RuneEffect.number(seconds * strength));
    }

    @Override
    public void onRebirth(ActiveFormation formation, ServerPlayer player, float power) {
        if (FormationHealing.canHeal(player)) {
            player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, CTDMobEffects.ticks(seconds * power)));
        }
    }
}
