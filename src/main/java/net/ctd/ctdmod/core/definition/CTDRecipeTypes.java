package net.ctd.ctdmod.core.definition;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.recipe.AlchemyRecipe;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Recipe types and serializers of the mod. The recipes themselves are JSON files in
 * {@code data/ctdmod/recipe/}.
 */
public class CTDRecipeTypes {
    public static final DeferredRegister<RecipeType<?>> TYPES =
            DeferredRegister.create(Registries.RECIPE_TYPE, CTDMod.MODID);
    public static final DeferredRegister<RecipeSerializer<?>> SERIALIZERS =
            DeferredRegister.create(Registries.RECIPE_SERIALIZER, CTDMod.MODID);

    public static final DeferredHolder<RecipeType<?>, RecipeType<AlchemyRecipe>> ALCHEMY_TYPE =
            TYPES.register("alchemy", () -> RecipeType.<AlchemyRecipe>simple(
                    ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "alchemy")));

    public static final DeferredHolder<RecipeSerializer<?>, AlchemyRecipe.Serializer> ALCHEMY_SERIALIZER =
            SERIALIZERS.register("alchemy", AlchemyRecipe.Serializer::new);

    public static void register(IEventBus eventBus) {
        TYPES.register(eventBus);
        SERIALIZERS.register(eventBus);
    }
}
