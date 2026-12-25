package net.ctd.ctdmod.formation.rune.effect;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.ctd.ctdmod.formation.ActiveFormation;
import net.ctd.ctdmod.formation.effect.PlantGrowth;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ExtraCodecs;

/**
 * Makes the plants of the zone grow faster, see {@link PlantGrowth}.
 *
 * @param speed share of the normal speed added to it
 */
public record GrowPlantsEffect(float speed) implements RuneEffect {
    private static final int TICKS_PER_SECOND = 20;

    public static final MapCodec<GrowPlantsEffect> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("speed").forGetter(GrowPlantsEffect::speed)
    ).apply(instance, GrowPlantsEffect::new));

    @Override
    public MapCodec<GrowPlantsEffect> codec() {
        return CODEC;
    }

    @Override
    public Component describe(float strength) {
        return RuneEffect.line("grow_plants", RuneEffect.number(speed * strength * 100));
    }

    @Override
    public void tick(ActiveFormation formation, ServerLevel level, float strength) {
        PlantGrowth.grow(formation, level, speed * strength * formation.efficiency(), TICKS_PER_SECOND);
    }
}
