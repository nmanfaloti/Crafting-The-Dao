package net.ctd.ctdmod.client.cuisine;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.core.definition.CTDBlockEntities;
import net.ctd.ctdmod.core.definition.CTDBlocks;
import net.ctd.ctdmod.core.definition.CTDCuisine;
import net.ctd.ctdmod.core.definition.CTDDataComponents;
import net.ctd.ctdmod.cuisine.Dish;
import net.ctd.ctdmod.cuisine.DishItem;
import net.ctd.ctdmod.cuisine.Feast;
import net.ctd.ctdmod.cuisine.Quality;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;

/** How the pot and the feast look. */
public final class CuisineClient {
    /** Grey, for the colour of what is in it. */
    static final ModelResourceLocation BROTH = model("broth");
    static final ModelResourceLocation BOWL = model("bowl");
    static final ModelResourceLocation BOWL_CONTENT = model("bowl_content");
    static final ModelResourceLocation TUREEN = model("tureen");
    static final ModelResourceLocation TUREEN_CONTENT = model("tureen_content");

    private CuisineClient() {
    }

    private static ModelResourceLocation model(String name) {
        return ModelResourceLocation.standalone(ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "cuisine/" + name));
    }

    private static float isFull(ItemStack stack) {
        return stack.has(CTDDataComponents.FEAST.get()) ? 1 : 0;
    }

    private static void registerProperties() {
        ItemProperties.register(CTDBlocks.FEAST.block().asItem(), ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "full"),
                (stack, level, holder, seed) -> isFull(stack));
        ResourceLocation burnt = ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "burnt");
        for (Dish dish : Dish.values()) {
            ItemProperties.register(CTDCuisine.dish(dish), burnt, (stack, level, holder, seed) -> DishItem.quality(stack) == Quality.BURNT ? 1 : 0);
        }
    }

    /** What is on the table in the hand. */
    private static int color(ItemStack stack) {
        Feast feast = stack.get(CTDDataComponents.FEAST.get());
        return feast == null ? -1 : FastColor.ARGB32.opaque(feast.meal().dish().color());
    }

    public static void register(IEventBus modEventBus) {
        modEventBus.addListener((FMLClientSetupEvent event) -> event.enqueueWork(CuisineClient::registerProperties));
        modEventBus.addListener((RegisterColorHandlersEvent.Item event) -> event.register((stack, tint) -> color(stack), CTDBlocks.FEAST.block()));
        modEventBus.addListener((ModelEvent.RegisterAdditional event) -> {
            event.register(BROTH);
            event.register(BOWL);
            event.register(BOWL_CONTENT);
            event.register(TUREEN);
            event.register(TUREEN_CONTENT);
        });
        modEventBus.addListener((EntityRenderersEvent.RegisterRenderers event) -> {
            event.registerBlockEntityRenderer(CTDBlockEntities.COOKING_POT.get(), CookingPotRenderer::new);
            event.registerBlockEntityRenderer(CTDBlockEntities.FEAST.get(), FeastRenderer::new);
        });
    }
}
