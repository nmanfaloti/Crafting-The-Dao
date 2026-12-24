package net.ctd.ctdmod.formation.rune.effect;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.ctd.ctdmod.core.definition.CTDMobEffects;
import net.ctd.ctdmod.formation.ActiveFormation;
import net.ctd.ctdmod.formation.effect.StrikeEchoes;
import net.minecraft.network.chat.Component;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.entity.LivingEntity;

/** The hits of the formation come again once, with a share of the damage. */
public record EchoEffect(float seconds, float share) implements StrikeEffect {
    public static final MapCodec<EchoEffect> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("seconds").forGetter(EchoEffect::seconds),
            Codec.floatRange(0, 1).fieldOf("share").forGetter(EchoEffect::share)
    ).apply(instance, EchoEffect::new));

    @Override
    public MapCodec<EchoEffect> codec() {
        return CODEC;
    }

    @Override
    public Component describe(float strength) {
        return RuneEffect.line("echo", RuneEffect.number(seconds), RuneEffect.number(share * strength * 100));
    }

    @Override
    public void onStrike(ActiveFormation formation, LivingEntity target, float dealt, float power) {
        if (target.isAlive()) {
            StrikeEchoes.add(formation, target, dealt * share * power, CTDMobEffects.ticks(seconds));
        }
    }
}
