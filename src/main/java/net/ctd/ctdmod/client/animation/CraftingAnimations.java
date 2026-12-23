package net.ctd.ctdmod.client.animation;

import java.util.HashMap;
import java.util.Map;

import javax.annotation.Nullable;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.blockentity.entity.alchemy.AlchemyCauldronEntity;
import net.ctd.ctdmod.blockentity.entity.alchemy.AlchemyCauldronRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.entity.BlockEntity;

/**
 * Client-side registry of crafting animations, keyed by the id used in recipe JSON.
 * An animation is registered for one block entity class; a recipe naming an unknown id,
 * or one made for another block, falls back to the block's default rendering.
 */
public final class CraftingAnimations {
    private record Entry(Class<?> blockEntityClass, CraftingAnimation<?> animation) {
    }

    private static final Map<ResourceLocation, Entry> ANIMATIONS = new HashMap<>();

    private CraftingAnimations() {
    }

    public static <T extends BlockEntity> void register(ResourceLocation id, Class<T> blockEntityClass,
            CraftingAnimation<T> animation) {
        if (ANIMATIONS.putIfAbsent(id, new Entry(blockEntityClass, animation)) != null) {
            throw new IllegalStateException("Duplicate crafting animation " + id);
        }
    }

    @SuppressWarnings("unchecked")
    @Nullable
    public static <T extends BlockEntity> CraftingAnimation<T> get(ResourceLocation id, Class<T> blockEntityClass) {
        Entry entry = ANIMATIONS.get(id);
        if (entry == null || !entry.blockEntityClass().isAssignableFrom(blockEntityClass)) {
            return null;
        }
        return (CraftingAnimation<T>) entry.animation();
    }

    /** Registers the animations of the mod. Called once during client setup. */
    public static void registerDefaults() {
        // Items spiral into the centre as the craft progresses
        register(ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "spiral"), AlchemyCauldronEntity.class,
                (be, partialTick, poseStack, buffers, light, overlay) -> {
                    var recipe = be.getCurrentRecipe();
                    float progress = recipe == null ? 0
                            : Math.min(1f, (be.getCraftProgress() + partialTick) / recipe.value().craftTime());
                    double radius = AlchemyCauldronRenderer.CIRCLE_RADIUS * (1.0 - progress);
                    AlchemyCauldronRenderer.renderItemCircle(be, radius, partialTick, poseStack, buffers, light);
                });
    }
}
