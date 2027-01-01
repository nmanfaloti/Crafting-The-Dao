package net.ctd.ctdmod.client.flame;


import com.mojang.blaze3d.vertex.PoseStack;

import net.ctd.ctdmod.alchemy.flame.FlameSeedItem;
import net.ctd.ctdmod.core.definition.CTDItems;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;

/** A flame seed looks like the flame it holds. */
public final class FlameSeedRenderer extends BlockEntityWithoutLevelRenderer {
    /** Height of the foot of the flame above the bottom of the item, and half its height. */
    private static final float FOOT = 0.08f;
    private static final float SIZE = 0.42f;

    private FlameSeedRenderer() {
        super(Minecraft.getInstance().getBlockEntityRenderDispatcher(), Minecraft.getInstance().getEntityModels());
    }

    @Override
    public void renderByItem(ItemStack seed, ItemDisplayContext context, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level != null) {
            FlameSeedItem.flame(seed, minecraft.level.registryAccess()).ifPresent(flame -> FlamePainter.burning(flame.value(),
                    FlamePainter.upright(pose, buffers, 0.5f, FOOT, 0.5f), SIZE, 1, 1, 0));
        }
    }

    public static void register(RegisterClientExtensionsEvent event) {
        event.registerItem(new IClientItemExtensions() {
            private FlameSeedRenderer renderer;

            @Override
            public BlockEntityWithoutLevelRenderer getCustomRenderer() {
                if (renderer == null) {
                    renderer = new FlameSeedRenderer();
                }
                return renderer;
            }
        }, CTDItems.FLAME_SEED.get());
    }
}
