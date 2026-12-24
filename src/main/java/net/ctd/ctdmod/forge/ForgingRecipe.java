package net.ctd.ctdmod.forge;

import java.util.List;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.ctd.ctdmod.forge.weapon.SpiritWeaponItem;
import net.minecraft.core.HolderLookup;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;

/**
 * What a weapon is forged from, loaded from {@code data/<namespace>/recipe/forging/*.json}. Materials of one recipe must
 * not overlap; the element is chosen freely by the smith and is no part of the recipe.
 *
 * <pre>{@code
 * {
 *   "type": "ctdmod:forging",
 *   "materials": [ { "ingredient": { "item": "minecraft:iron_ingot" }, "count": 3, "heat": 0.6 } ],   // heat it melts at, 0-1
 *   "result": { "id": "ctdmod:mortal_sword" }                                                        // a forged weapon
 * }
 * }</pre>
 */
public record ForgingRecipe(List<Material> materials, ItemStack result) implements Recipe<ForgingRecipe.Contents> {
    public record Material(Ingredient ingredient, int count, float heat) {
        private static final Codec<Material> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Ingredient.CODEC_NONEMPTY.fieldOf("ingredient").forGetter(Material::ingredient),
                ExtraCodecs.intRange(1, 64).optionalFieldOf("count", 1).forGetter(Material::count),
                Codec.floatRange(0.1f, 0.95f).fieldOf("heat").forGetter(Material::heat)
        ).apply(instance, Material::new));
        private static final StreamCodec<RegistryFriendlyByteBuf, Material> STREAM_CODEC = StreamCodec.composite(
                Ingredient.CONTENTS_STREAM_CODEC, Material::ingredient, ByteBufCodecs.VAR_INT, Material::count,
                ByteBufCodecs.FLOAT, Material::heat, Material::new);

        /** Its name after a count, the one of its first item when several fit. */
        public Component displayName(int count) {
            return Component.literal(count + " ").append(ingredient.getItems()[0].getHoverName());
        }

        int missing(List<ItemStack> contents) {
            return count - contents.stream().filter(ingredient).mapToInt(ItemStack::getCount).sum();
        }
    }

    /** What lies on the anvil. */
    public record Contents(List<ItemStack> stacks) implements RecipeInput {
        @Override
        public ItemStack getItem(int index) {
            return stacks.get(index);
        }

        @Override
        public int size() {
            return stacks.size();
        }
    }

    public static final MapCodec<ForgingRecipe> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            ExtraCodecs.nonEmptyList(Material.CODEC.listOf(1, 6)).fieldOf("materials").forGetter(ForgingRecipe::materials),
            ItemStack.STRICT_CODEC.validate(stack -> stack.getItem() instanceof SpiritWeaponItem ? DataResult.success(stack)
                    : DataResult.error(() -> "Not a forged weapon: " + stack)).fieldOf("result").forGetter(ForgingRecipe::result)
    ).apply(instance, ForgingRecipe::new));
    public static final StreamCodec<RegistryFriendlyByteBuf, ForgingRecipe> STREAM_CODEC = StreamCodec.composite(
            Material.STREAM_CODEC.apply(ByteBufCodecs.list()), ForgingRecipe::materials,
            ItemStack.STREAM_CODEC, ForgingRecipe::result, ForgingRecipe::new);

    public SpiritWeaponItem weapon() {
        return (SpiritWeaponItem) result.getItem();
    }

    public static List<ForgingRecipe> all(Level level) {
        return level.getRecipeManager().getAllRecipesFor(Forge.FORGING_RECIPE.get()).stream().map(holder -> holder.value()).toList();
    }

    /** Whether what lies on the anvil is a part of this recipe, complete or not. */
    public boolean canComeFrom(List<ItemStack> contents) {
        return contents.stream().allMatch(stack -> materials.stream().anyMatch(m -> m.ingredient.test(stack) && m.missing(contents) >= 0));
    }

    @Override
    public boolean matches(Contents contents, Level level) {
        return canComeFrom(contents.stacks) && materials.stream().allMatch(m -> m.missing(contents.stacks) == 0);
    }

    /** Heat at which something of this recipe melts. */
    public float heatOf(ItemStack stack) {
        return materials.stream().filter(m -> m.ingredient.test(stack)).findFirst().map(Material::heat).orElse(0.5f);
    }

    @Override
    public ItemStack assemble(Contents contents, HolderLookup.Provider registries) {
        return result.copy();
    }

    @Override
    public ItemStack getResultItem(HolderLookup.Provider registries) {
        return result;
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
        return Forge.FORGING_SERIALIZER.get();
    }

    @Override
    public RecipeType<?> getType() {
        return Forge.FORGING_RECIPE.get();
    }

    public static class Serializer implements RecipeSerializer<ForgingRecipe> {
        @Override
        public MapCodec<ForgingRecipe> codec() {
            return CODEC;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, ForgingRecipe> streamCodec() {
            return STREAM_CODEC;
        }
    }
}
