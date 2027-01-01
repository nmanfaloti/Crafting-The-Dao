package net.ctd.ctdmod.combat.foe.path;

import java.util.Map;
import java.util.Optional;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.ctd.ctdmod.combat.foe.Odds;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.ExtraCodecs;

/**
 * The armour that those of one skill may wear on a {@link CultivatorPath}, instead of the plain clothes of their path.
 *
 * @param chance  that one of them has any
 * @param outfits how often each {@link net.ctd.ctdmod.sect.outfit.Outfit} is met, next to the others
 */
public record PathArmour(float chance, Map<ResourceLocation, Integer> outfits) {
    public static final Codec<PathArmour> CODEC = RecordCodecBuilder.create(in -> in.group(
            Codec.floatRange(0, 1).fieldOf("chance").forGetter(PathArmour::chance),
            Codec.unboundedMap(ResourceLocation.CODEC, ExtraCodecs.POSITIVE_INT).fieldOf("outfits").forGetter(PathArmour::outfits)).apply(in, PathArmour::new));

    /**
     * @param has   from 0 to 1, excluded: whether they have any
     * @param which from 0 to 1, excluded: the outfit
     */
    public Optional<ResourceLocation> pick(float has, float which) {
        return has < chance && !outfits.isEmpty() ? Optional.of(Odds.pick(outfits.keySet().stream().sorted().toList(), outfits::get, which)) : Optional.empty();
    }
}
