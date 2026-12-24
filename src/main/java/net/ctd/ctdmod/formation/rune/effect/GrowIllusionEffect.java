package net.ctd.ctdmod.formation.rune.effect;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.network.chat.Component;
import net.minecraft.util.ExtraCodecs;

/**
 * Some trees and plants stand on the terrain that hides a zone, whatever its strength.
 *
 * @param plantChance   chance that a block of ground has a plant
 * @param blocksPerTree one tree for this many blocks of ground
 */
public record GrowIllusionEffect(float plantChance, int blocksPerTree) implements RuneEffect {
    public static final MapCodec<GrowIllusionEffect> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            Codec.floatRange(0, 1).fieldOf("plant_chance").forGetter(GrowIllusionEffect::plantChance),
            ExtraCodecs.POSITIVE_INT.fieldOf("blocks_per_tree").forGetter(GrowIllusionEffect::blocksPerTree)
    ).apply(instance, GrowIllusionEffect::new));

    @Override
    public MapCodec<GrowIllusionEffect> codec() {
        return CODEC;
    }

    @Override
    public Component describe(float strength) {
        return RuneEffect.line("grow_illusion");
    }
}
