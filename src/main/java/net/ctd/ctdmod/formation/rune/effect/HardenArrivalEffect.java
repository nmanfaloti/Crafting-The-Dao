package net.ctd.ctdmod.formation.rune.effect;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.ctd.ctdmod.core.definition.CTDMobEffects;
import net.minecraft.network.chat.Component;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.entity.LivingEntity;

/** Those who arrive take less damage for a moment. */
public record HardenArrivalEffect(float share, float seconds) implements ArrivalEffect {
    public static final MapCodec<HardenArrivalEffect> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            Codec.floatRange(0, 1).fieldOf("share").forGetter(HardenArrivalEffect::share),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("seconds").forGetter(HardenArrivalEffect::seconds)
    ).apply(instance, HardenArrivalEffect::new));

    @Override
    public MapCodec<HardenArrivalEffect> codec() {
        return CODEC;
    }

    @Override
    public Component describe(float strength) {
        return RuneEffect.line("harden_arrival", RuneEffect.number(share * strength * 100), RuneEffect.number(seconds));
    }

    @Override
    public void onArrival(LivingEntity traveler, float strength) {
        CTDMobEffects.give(traveler, CTDMobEffects.HARDENED, share * strength, CTDMobEffects.ticks(seconds));
    }
}
