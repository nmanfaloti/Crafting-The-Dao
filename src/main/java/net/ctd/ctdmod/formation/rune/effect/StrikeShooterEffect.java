package net.ctd.ctdmod.formation.rune.effect;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.ctd.ctdmod.formation.effect.FormationBolt;
import net.minecraft.network.chat.Component;
import net.minecraft.util.ExtraCodecs;

/** A {@link FormationBolt} falls on the enemy whose projectile bounces off the dome, if they are close enough. */
public record StrikeShooterEffect(float damage, int range) implements RuneEffect {
    public static final MapCodec<StrikeShooterEffect> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("damage").forGetter(StrikeShooterEffect::damage),
            ExtraCodecs.POSITIVE_INT.fieldOf("range").forGetter(StrikeShooterEffect::range)
    ).apply(instance, StrikeShooterEffect::new));

    @Override
    public MapCodec<StrikeShooterEffect> codec() {
        return CODEC;
    }

    @Override
    public Component describe(float strength) {
        return RuneEffect.line("strike_shooter", RuneEffect.number(damage * strength), range);
    }
}
