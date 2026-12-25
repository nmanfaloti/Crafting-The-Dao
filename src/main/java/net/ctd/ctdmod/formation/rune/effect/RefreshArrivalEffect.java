package net.ctd.ctdmod.formation.rune.effect;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.ctd.ctdmod.formation.FormationHealing;
import net.minecraft.network.chat.Component;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.entity.LivingEntity;

/**
 * Heals those who arrive and puts out their fire.
 *
 * @param health points given back
 */
public record RefreshArrivalEffect(float health) implements ArrivalEffect {
    public static final MapCodec<RefreshArrivalEffect> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("health").forGetter(RefreshArrivalEffect::health)
    ).apply(instance, RefreshArrivalEffect::new));

    @Override
    public MapCodec<RefreshArrivalEffect> codec() {
        return CODEC;
    }

    @Override
    public Component describe(float strength) {
        return RuneEffect.line("refresh_arrival", RuneEffect.number(health * strength));
    }

    @Override
    public void onArrival(LivingEntity traveler, float strength) {
        FormationHealing.heal(traveler, health * strength);
        traveler.clearFire();
    }
}
