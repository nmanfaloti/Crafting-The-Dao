package net.ctd.ctdmod.formation.rune.effect;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.ctd.ctdmod.formation.effect.FormationBolt;
import net.minecraft.network.chat.Component;
import net.minecraft.util.ExtraCodecs;

/** A {@link FormationBolt} comes with a hit of the owner of a Blood Sacrifice. */
public record StrikeOnHitEffect(float damage, int seconds) implements RuneEffect {
    public static final MapCodec<StrikeOnHitEffect> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("damage").forGetter(StrikeOnHitEffect::damage),
            ExtraCodecs.POSITIVE_INT.fieldOf("seconds").forGetter(StrikeOnHitEffect::seconds)
    ).apply(instance, StrikeOnHitEffect::new));

    @Override
    public MapCodec<StrikeOnHitEffect> codec() {
        return CODEC;
    }

    @Override
    public Component describe(float strength) {
        return RuneEffect.line("strike_on_hit", RuneEffect.number(damage * strength), seconds);
    }
}
