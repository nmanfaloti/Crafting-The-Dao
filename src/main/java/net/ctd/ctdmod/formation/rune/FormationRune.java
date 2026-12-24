package net.ctd.ctdmod.formation.rune;

import java.util.Optional;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.ctd.ctdmod.core.definition.CTDRegistries;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.TextColor;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;

/**
 * A rune that can be added to a formation, loaded from datapack JSON in
 * {@code data/<namespace>/ctdmod/formation_rune/<name>.json}. What it does is chosen by each formation, see
 * {@link RuneSupport}. Its name is {@code formation_rune.<namespace>.<name>}, and its pictures are
 * {@code rune_<name>_ink}, {@code rune_<name>_lit} and {@code ring_<name>} in {@code textures/entity/formation}.
 *
 * @param ingredient used up to draw it, held in the other hand than the brush
 * @param order      from the inside to the outside, the place of its ring among those of the other runes
 * @param nourishes  the rune in harmony with this one that comes after it, if any
 * @param opposes    a rune in conflict with this one, if any
 */
public record FormationRune(Item ingredient, TextColor color, ParticleOptions particle, int order,
        Optional<ResourceKey<FormationRune>> nourishes, Optional<ResourceKey<FormationRune>> opposes) {
    public static final Codec<ResourceKey<FormationRune>> KEY_CODEC =
            ResourceKey.codec(CTDRegistries.FORMATION_RUNE);

    public static final Codec<FormationRune> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            BuiltInRegistries.ITEM.byNameCodec().fieldOf("ingredient").forGetter(FormationRune::ingredient),
            TextColor.CODEC.fieldOf("color").forGetter(FormationRune::color),
            ParticleTypes.CODEC.fieldOf("particle").forGetter(FormationRune::particle),
            Codec.INT.optionalFieldOf("order", 0).forGetter(FormationRune::order),
            KEY_CODEC.optionalFieldOf("nourishes").forGetter(FormationRune::nourishes),
            KEY_CODEC.optionalFieldOf("opposes").forGetter(FormationRune::opposes)
    ).apply(instance, FormationRune::new));

    /** Name of a rune, in its colour. */
    public Component displayName(ResourceKey<FormationRune> key) {
        return nameOf("formation_rune", key).withStyle(style -> style.withColor(color));
    }

    static MutableComponent nameOf(String kind, ResourceKey<?> key) {
        ResourceLocation id = key.location();
        return Component.translatable(kind + "." + id.getNamespace() + "." + id.getPath());
    }
}
