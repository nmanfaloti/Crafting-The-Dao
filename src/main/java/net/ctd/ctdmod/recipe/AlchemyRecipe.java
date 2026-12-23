package net.ctd.ctdmod.recipe;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import javax.annotation.Nullable;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import com.mojang.serialization.Codec;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.alchemy.RefiningProfile;
import net.ctd.ctdmod.alchemy.pill.PillItem;
import net.ctd.ctdmod.core.definition.CTDRecipeTypes;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.crafting.SizedIngredient;
import net.neoforged.neoforge.fluids.crafting.SizedFluidIngredient;

/**
 * Shapeless, timed alchemy recipe, loaded from {@code data/<namespace>/recipe/*.json} with
 * {@code "type": "ctdmod:alchemy"}.
 * <p>
 * The order of the ingredients is the one the Fusion asks for (see {@link net.ctd.ctdmod.alchemy.FusionOrder}).
 * Each ingredient needs <i>at least</i> its count, possibly spread over several slots; only that
 * count is consumed. Every non-empty slot must match one of the ingredients.
 * <p>
 * The result is refined through the refining mini-game: {@link #craftTime()} is the number of
 * ticks to spend in the green zone, {@link #rank()} the pill rank (1 to 4, the flame must be strong
 * enough) and {@link #refining()} the tuning of the game.
 * <p>
 * This class holds data only. Rendering lives client-side and is looked up by {@link #animation()}.
 *
 * <pre>{@code
 * {
 *   "type": "ctdmod:alchemy",
 *   "ingredients": [ { "ingredient": { "item": "minecraft:gold_ingot" }, "count": 1 } ],
 *   "result": { "id": "minecraft:diamond" },
 *   "craft_time": 100,              // optional
 *   "rank": 1,                      // optional, 1-4
 *   "refining": { ... },            // optional, see RefiningProfile
 *   "animation": "ctdmod:spiral",   // optional
 *   "on_complete": "ctdmod:lightning" // optional
 * }
 * }</pre>
 */
public record AlchemyRecipe(
        List<SizedIngredient> ingredients,
        Optional<SizedFluidIngredient> fluid,
        ItemStack result,
        int craftTime,
        int rank,
        RefiningProfile refining,
        ResourceLocation animation,
        Optional<CompletionEffect> onComplete
) implements CTDTimedRecipe<AlchemyInput> {

    public static final ResourceLocation DEFAULT_ANIMATION =
            ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "spiral");
    public static final int DEFAULT_CRAFT_TIME = 100;

    public static final MapCodec<AlchemyRecipe> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            ExtraCodecs.nonEmptyList(SizedIngredient.NESTED_CODEC.listOf()).fieldOf("ingredients").forGetter(AlchemyRecipe::ingredients),
            SizedFluidIngredient.NESTED_CODEC.optionalFieldOf("fluid").forGetter(AlchemyRecipe::fluid),
            ItemStack.STRICT_CODEC.fieldOf("result").forGetter(AlchemyRecipe::result),
            ExtraCodecs.POSITIVE_INT.optionalFieldOf("craft_time", DEFAULT_CRAFT_TIME).forGetter(AlchemyRecipe::craftTime),
            Codec.intRange(1, 4).optionalFieldOf("rank", 1).forGetter(AlchemyRecipe::rank),
            RefiningProfile.CODEC.optionalFieldOf("refining", RefiningProfile.DEFAULT).forGetter(AlchemyRecipe::refining),
            ResourceLocation.CODEC.optionalFieldOf("animation", DEFAULT_ANIMATION).forGetter(AlchemyRecipe::animation),
            CompletionEffect.CODEC.optionalFieldOf("on_complete").forGetter(AlchemyRecipe::onComplete)
    ).apply(instance, AlchemyRecipe::new));

    private static final StreamCodec<RegistryFriendlyByteBuf, List<SizedIngredient>> INGREDIENTS_STREAM_CODEC =
            SizedIngredient.STREAM_CODEC.apply(ByteBufCodecs.list());
    private static final StreamCodec<RegistryFriendlyByteBuf, Optional<SizedFluidIngredient>> FLUID_STREAM_CODEC =
            ByteBufCodecs.optional(SizedFluidIngredient.STREAM_CODEC);
    private static final StreamCodec<RegistryFriendlyByteBuf, Optional<CompletionEffect>> EFFECT_STREAM_CODEC =
            ByteBufCodecs.optional(CompletionEffect.STREAM_CODEC);

    /** Written by hand: {@code StreamCodec.composite} stops at 6 fields. */
    public static final StreamCodec<RegistryFriendlyByteBuf, AlchemyRecipe> STREAM_CODEC = StreamCodec.of(
            (buf, recipe) -> {
                INGREDIENTS_STREAM_CODEC.encode(buf, recipe.ingredients());
                FLUID_STREAM_CODEC.encode(buf, recipe.fluid());
                ItemStack.STREAM_CODEC.encode(buf, recipe.result());
                ByteBufCodecs.VAR_INT.encode(buf, recipe.craftTime());
                ByteBufCodecs.VAR_INT.encode(buf, recipe.rank());
                RefiningProfile.STREAM_CODEC.encode(buf, recipe.refining());
                ResourceLocation.STREAM_CODEC.encode(buf, recipe.animation());
                EFFECT_STREAM_CODEC.encode(buf, recipe.onComplete());
            },
            buf -> new AlchemyRecipe(
                    INGREDIENTS_STREAM_CODEC.decode(buf),
                    FLUID_STREAM_CODEC.decode(buf),
                    ItemStack.STREAM_CODEC.decode(buf),
                    ByteBufCodecs.VAR_INT.decode(buf),
                    ByteBufCodecs.VAR_INT.decode(buf),
                    RefiningProfile.STREAM_CODEC.decode(buf),
                    ResourceLocation.STREAM_CODEC.decode(buf),
                    EFFECT_STREAM_CODEC.decode(buf)));

    // MATCHING

    @Override
    public boolean matches(AlchemyInput input, Level level) {
        if (fluid.isPresent() && !fluid.get().test(input.fluid())) {
            return false;
        }
        return computeConsumption(input) != null;
    }

    /**
     * Works out how many items to take from each slot.
     *
     * @return the amount to consume per slot, or {@code null} if the input does not match
     */
    @Nullable
    public int[] computeConsumption(AlchemyInput input) {
        int slots = input.size();
        int[] owner = new int[slots];
        int[] available = assignToIngredients(input, owner);
        if (available == null || Arrays.stream(owner).allMatch(i -> i == -1)) {
            return null; // A foreign item, or no item at all
        }

        int[] remaining = new int[ingredients.size()];
        for (int i = 0; i < ingredients.size(); i++) {
            remaining[i] = ingredients.get(i).count();
            if (available[i] < remaining[i]) {
                return null;
            }
        }

        int[] consumption = new int[slots];
        for (int slot = 0; slot < slots; slot++) {
            int i = owner[slot];
            if (i >= 0 && remaining[i] > 0) {
                int take = Math.min(remaining[i], input.getItem(slot).getCount());
                consumption[slot] = take;
                remaining[i] -= take;
            }
        }
        return consumption;
    }

    /** What the input holds for each ingredient, in the order of the recipe and with the count it needs. */
    public List<ItemStack> stacksInOrder(AlchemyInput input) {
        return ingredients.stream().map(needed -> {
            for (int slot = 0; slot < input.size(); slot++) {
                if (needed.ingredient().test(input.getItem(slot))) {
                    return input.getItem(slot).copyWithCount(needed.count());
                }
            }
            return ItemStack.EMPTY;
        }).filter(stack -> !stack.isEmpty()).toList();
    }

    /** Whether it makes pills: only those are drawn at the Opening, and can come out by two or three. */
    public boolean makesPills() {
        return result.getItem() instanceof PillItem;
    }

    /**
     * How many of each ingredient are still missing, for players who are filling the cauldron.
     *
     * @return the missing count per ingredient (0 when there are enough), or {@code null} if the
     * input holds an item that is not part of this recipe
     */
    @Nullable
    public int[] computeMissing(AlchemyInput input) {
        int[] available = assignToIngredients(input, new int[input.size()]);
        if (available == null) {
            return null;
        }
        int[] missing = new int[ingredients.size()];
        for (int i = 0; i < ingredients.size(); i++) {
            missing[i] = Math.max(0, ingredients.get(i).count() - available[i]);
        }
        return missing;
    }

    /**
     * Assigns every stack to the first ingredient it matches.
     *
     * @param owner filled with the ingredient index of each slot, -1 for empty slots
     * @return the item count available per ingredient, or {@code null} if a stack matches no ingredient
     */
    @Nullable
    private int[] assignToIngredients(AlchemyInput input, int[] owner) {
        Arrays.fill(owner, -1);
        int[] available = new int[ingredients.size()];
        for (int slot = 0; slot < input.size(); slot++) {
            ItemStack stack = input.getItem(slot);
            if (stack.isEmpty()) {
                continue;
            }
            for (int i = 0; i < ingredients.size(); i++) {
                if (ingredients.get(i).ingredient().test(stack)) {
                    owner[slot] = i;
                    available[i] += stack.getCount();
                    break;
                }
            }
            if (owner[slot] == -1) {
                return null;
            }
        }
        return available;
    }

    // RESULT

    @Override
    public ItemStack assemble(AlchemyInput input, HolderLookup.Provider registries) {
        return result.copy();
    }

    @Override
    public ItemStack getResultItem(HolderLookup.Provider registries) {
        return result;
    }

    @Override
    public NonNullList<Ingredient> getIngredients() {
        NonNullList<Ingredient> list = NonNullList.create();
        ingredients.forEach(sized -> list.add(sized.ingredient()));
        return list;
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return true;
    }

    /** Not shown in the vanilla recipe book. */
    @Override
    public boolean isSpecial() {
        return true;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return CTDRecipeTypes.ALCHEMY_SERIALIZER.get();
    }

    @Override
    public RecipeType<?> getType() {
        return CTDRecipeTypes.ALCHEMY_TYPE.get();
    }

    public static class Serializer implements RecipeSerializer<AlchemyRecipe> {
        @Override
        public MapCodec<AlchemyRecipe> codec() {
            return CODEC;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, AlchemyRecipe> streamCodec() {
            return STREAM_CODEC;
        }
    }
}
