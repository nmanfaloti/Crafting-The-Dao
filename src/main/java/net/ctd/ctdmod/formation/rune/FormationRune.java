package net.ctd.ctdmod.formation.rune;

import java.util.Optional;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.ctd.ctdmod.core.definition.CTDRegistries;
import net.ctd.ctdmod.formation.FormationLevel;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.TextColor;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.item.Item;

/**
 * A rune that can be added to a formation, loaded from datapack JSON in
 * {@code data/<namespace>/ctdmod/formation_rune/<name>.json}. What it does is chosen by each formation, see
 * {@link RuneSupport}. Its name is {@code formation_rune.<namespace>.<name>}, and its pictures are
 * {@code rune_<name>_ink}, {@code rune_<name>_lit} and {@code ring_<name>} in {@code textures/entity/formation}.
 *
 * @param ingredient used up to draw it, held in the other hand than the brush
 * @param count      how many of them it takes
 * @param minLevel   mastery needed to draw it
 * @param rare       whether it is one of those that formations limit, see {@link RuneSupport}. Its ring floats
 * @param motion     how its ring turns
 * @param order      from the inside to the outside, the place of its ring among those of the other runes
 * @param nourishes  the rune in harmony with this one that comes after it, if any
 * @param opposes    a rune in conflict with this one, if any
 */
public record FormationRune(Item ingredient, int count, FormationLevel minLevel, boolean rare, TextColor color,
        ParticleOptions particle, RuneMotion motion, int order,
        Optional<ResourceKey<FormationRune>> nourishes, Optional<ResourceKey<FormationRune>> opposes) {
    public static final Codec<ResourceKey<FormationRune>> KEY_CODEC =
            ResourceKey.codec(CTDRegistries.FORMATION_RUNE);

    public static final Codec<FormationRune> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            BuiltInRegistries.ITEM.byNameCodec().fieldOf("ingredient").forGetter(FormationRune::ingredient),
            ExtraCodecs.POSITIVE_INT.optionalFieldOf("count", 1).forGetter(FormationRune::count),
            FormationLevel.CODEC.optionalFieldOf("min_level", FormationLevel.NOVICE)
                    .forGetter(FormationRune::minLevel),
            Codec.BOOL.optionalFieldOf("rare", false).forGetter(FormationRune::rare),
            TextColor.CODEC.fieldOf("color").forGetter(FormationRune::color),
            ParticleTypes.CODEC.fieldOf("particle").forGetter(FormationRune::particle),
            RuneMotion.CODEC.optionalFieldOf("motion", RuneMotion.DEFAULT).forGetter(FormationRune::motion),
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
