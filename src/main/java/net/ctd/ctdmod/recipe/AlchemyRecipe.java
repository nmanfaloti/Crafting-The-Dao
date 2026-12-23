package net.ctd.ctdmod.recipe;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import javax.annotation.Nullable;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.core.definition.CTDRecipeTypes;
import net.ctd.ctdmod.items.GradedItemStack;
import net.ctd.ctdmod.items.ItemGrade;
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
 * Each ingredient needs <i>at least</i> its count, possibly spread over several slots; only that
 * count is consumed. Every non-empty slot must match one of the ingredients.
 * <p>
 * This class holds data only. Rendering lives client-side and is looked up by {@link #animation()}.
 */
public record AlchemyRecipe(
        List<SizedIngredient> ingredients,
        Optional<SizedFluidIngredient> fluid,
        ItemStack result,
        int craftTime,
        ResourceLocation animation,
        CompletionEffect onComplete
) implements CTDTimedRecipe<AlchemyInput> {

    public static final ResourceLocation DEFAULT_ANIMATION =
            ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "spiral");
    public static final int DEFAULT_CRAFT_TIME = 100;

    public static final MapCodec<AlchemyRecipe> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            ExtraCodecs.nonEmptyList(SizedIngredient.NESTED_CODEC.listOf()).fieldOf("ingredients").forGetter(AlchemyRecipe::ingredients),
            SizedFluidIngredient.NESTED_CODEC.optionalFieldOf("fluid").forGetter(AlchemyRecipe::fluid),
            ItemStack.STRICT_CODEC.fieldOf("result").forGetter(AlchemyRecipe::result),
            ExtraCodecs.POSITIVE_INT.optionalFieldOf("craft_time", DEFAULT_CRAFT_TIME).forGetter(AlchemyRecipe::craftTime),
            ResourceLocation.CODEC.optionalFieldOf("animation", DEFAULT_ANIMATION).forGetter(AlchemyRecipe::animation),
            CompletionEffect.CODEC.optionalFieldOf("on_complete", CompletionEffect.NONE).forGetter(AlchemyRecipe::onComplete)
    ).apply(instance, AlchemyRecipe::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, AlchemyRecipe> STREAM_CODEC = StreamCodec.composite(
            SizedIngredient.STREAM_CODEC.apply(ByteBufCodecs.list()), AlchemyRecipe::ingredients,
            ByteBufCodecs.optional(SizedFluidIngredient.STREAM_CODEC), AlchemyRecipe::fluid,
            ItemStack.STREAM_CODEC, AlchemyRecipe::result,
            ByteBufCodecs.VAR_INT, AlchemyRecipe::craftTime,
            ResourceLocation.STREAM_CODEC, AlchemyRecipe::animation,
            CompletionEffect.STREAM_CODEC, AlchemyRecipe::onComplete,
            AlchemyRecipe::new);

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
        Arrays.fill(owner, -1);
        int[] available = new int[ingredients.size()];
        boolean anyItem = false;

        // Assign every stack to the first ingredient it matches
        for (int slot = 0; slot < slots; slot++) {
            ItemStack stack = input.getItem(slot);
            if (stack.isEmpty()) {
                continue;
            }
            anyItem = true;
            for (int i = 0; i < ingredients.size(); i++) {
                if (ingredients.get(i).ingredient().test(stack)) {
                    owner[slot] = i;
                    available[i] += stack.getCount();
                    break;
                }
            }
            if (owner[slot] == -1) {
                return null; // An item that is not part of the recipe
            }
        }
        if (!anyItem) {
            return null;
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

    // RESULT

    @Override
    public ItemStack assemble(AlchemyInput input, HolderLookup.Provider registries) {
        return result.copy();
    }

    /**
     * Applies a grade to the result, from the average grade of the consumed ingredients plus a
     * random spread. Thunder steadies the brew and reduces the spread.
     */
    public ItemStack applyGrade(ItemStack stack, List<ItemStack> consumed, Level level) {
        float total = 0;
        int graded = 0;
        for (ItemStack ingredient : consumed) {
            int g = GradedItemStack.getGradeFromStack(ingredient);
            if (g > 0) {
                total += g;
                graded++;
            }
        }
        float average = graded > 0 ? total / graded : ItemGrade.MORTAL.level();

        float stability = level.isThundering() ? 0.7f : 0.5f;
        float spread = (float) level.random.nextGaussian() * (1.0f - stability) * 2.0f;
        int grade = Math.round(average + spread);

        return GradedItemStack.createFromStack(stack, grade).getStack();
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
