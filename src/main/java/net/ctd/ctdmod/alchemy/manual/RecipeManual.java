package net.ctd.ctdmod.alchemy.manual;

import java.util.List;
import java.util.Optional;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.ctd.ctdmod.core.definition.CTDDataComponents;
import net.ctd.ctdmod.core.definition.CTDItems;
import net.ctd.ctdmod.core.definition.CTDRecipeTypes;
import net.ctd.ctdmod.recipe.AlchemyRecipe;
import net.minecraft.Util;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;

/**
 * What a recipe scroll teaches.
 *
 * @param recipe id of the alchemy recipe
 * @param pill   what it makes, to name the scroll
 * @param rank   rank of the recipe
 */
public record RecipeManual(ResourceLocation recipe, Holder<Item> pill, int rank) {
    public static final Codec<RecipeManual> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            ResourceLocation.CODEC.fieldOf("recipe").forGetter(RecipeManual::recipe),
            BuiltInRegistries.ITEM.holderByNameCodec().fieldOf("pill").forGetter(RecipeManual::pill),
            Codec.intRange(1, 4).fieldOf("rank").forGetter(RecipeManual::rank)
    ).apply(instance, RecipeManual::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, RecipeManual> STREAM_CODEC = StreamCodec.composite(
            ResourceLocation.STREAM_CODEC, RecipeManual::recipe,
            ByteBufCodecs.holderRegistry(Registries.ITEM), RecipeManual::pill,
            ByteBufCodecs.VAR_INT, RecipeManual::rank,
            RecipeManual::new);

    /** The scroll that teaches this recipe. */
    public static ItemStack scroll(RecipeHolder<AlchemyRecipe> recipe) {
        ItemStack scroll = CTDItems.RECIPE_SCROLL.stack(1);
        scroll.set(CTDDataComponents.RECIPE_MANUAL.get(), new RecipeManual(recipe.id(),
                recipe.value().result().getItemHolder(), recipe.value().rank()));
        return scroll;
    }

    /** Every pill recipe with a rank in this range, always in the same order. */
    public static List<RecipeHolder<AlchemyRecipe>> recipes(RecipeManager recipes, int minRank, int maxRank) {
        return recipes.getAllRecipesFor(CTDRecipeTypes.ALCHEMY_TYPE.get()).stream()
                .filter(recipe -> recipe.value().makesPills())
                .filter(recipe -> recipe.value().rank() >= minRank && recipe.value().rank() <= maxRank)
                .sorted(java.util.Comparator.<RecipeHolder<AlchemyRecipe>>comparingInt(recipe -> recipe.value().rank())
                        .thenComparing(RecipeHolder::id))
                .toList();
    }

    /** A scroll of a random recipe with a rank in this range, or empty when there is none. */
    public static Optional<ItemStack> randomScroll(RecipeManager recipes, int minRank, int maxRank, RandomSource random) {
        return Util.getRandomSafe(recipes(recipes, minRank, maxRank), random).map(RecipeManual::scroll);
    }
}
