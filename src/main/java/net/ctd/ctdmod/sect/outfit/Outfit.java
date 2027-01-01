package net.ctd.ctdmod.sect.outfit;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.ctd.ctdmod.core.definition.CTDRegistries;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.item.ArmorItem;

/**
 * What the members of a sect wear, or armour that belongs to no sect, from {@code data/<namespace>/ctdmod/outfit/}. How it looks comes from {@code tools/outfits/sects}:
 * {@code outfits/<outfit>.json} and {@code textures/entity/outfit/<outfit>.png}.
 *
 * @param protection of each piece; the outfit has no other piece than these
 * @param toughness  of each piece
 * @param durability as that of the materials of the game: 15 for iron, 33 for diamond
 * @param drops      chance that the one who wore it leaves a piece of it
 */
public record Outfit(Map<ArmorItem.Type, Integer> protection, float toughness, int durability, float drops) {
    public static final Codec<Outfit> CODEC = RecordCodecBuilder.create(in -> in.group(
            Codec.unboundedMap(ArmorItem.Type.CODEC, ExtraCodecs.NON_NEGATIVE_INT).fieldOf("protection").forGetter(Outfit::protection),
            Codec.floatRange(0, Float.MAX_VALUE).optionalFieldOf("toughness", 0f).forGetter(Outfit::toughness),
            ExtraCodecs.POSITIVE_INT.fieldOf("durability").forGetter(Outfit::durability),
            Codec.floatRange(0, 1).optionalFieldOf("drops", 0f).forGetter(Outfit::drops)).apply(in, Outfit::new));

    /** Always in the same order. */
    public static Stream<Holder.Reference<Outfit>> all(HolderLookup.Provider registries) {
        return registries.lookupOrThrow(CTDRegistries.OUTFIT).listElements().sorted(Comparator.comparing(outfit -> outfit.key().location()));
    }

    public static ResourceKey<Outfit> key(ResourceLocation id) {
        return ResourceKey.create(CTDRegistries.OUTFIT, id);
    }

    public static Component title(ResourceLocation id) {
        return Component.translatable(id.toLanguageKey("outfit"));
    }

    /** Its pieces, from head to feet. */
    public List<ArmorItem.Type> pieces() {
        return Stream.of(ArmorItem.Type.values()).filter(protection::containsKey).toList();
    }
}
