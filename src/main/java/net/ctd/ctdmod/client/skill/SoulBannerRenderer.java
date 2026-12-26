package net.ctd.ctdmod.client.skill;

import com.mojang.blaze3d.vertex.PoseStack;

import net.ctd.ctdmod.client.combat.anim.BannerBearer;
import net.ctd.ctdmod.core.definition.CTDItems;
import net.ctd.ctdmod.skill.SoulBannerItem;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;

/** The banner as an item: it shows more faces the more souls it keeps. */
public final class SoulBannerRenderer extends BlockEntityWithoutLevelRenderer {
    /** Of the banner, to be as high as a block. */
    private static final float SCALE = 1 / SoulBannerModel.HEIGHT;
    private static final long AGAIN = 1_000_000;

    private SoulBannerRenderer() {
        super(Minecraft.getInstance().getBlockEntityRenderDispatcher(), Minecraft.getInstance().getEntityModels());
    }

    @Override
    public void renderByItem(ItemStack banner, ItemDisplayContext context, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        // the one of a hand that has just planted it is in the ground
        if (BannerBearer.isDrawingOne() && (context == ItemDisplayContext.THIRD_PERSON_LEFT_HAND || context == ItemDisplayContext.THIRD_PERSON_RIGHT_HAND)) {
            return;
        }
        pose.pushPose();
        pose.translate(0.5f, 0, 0.5f);
        pose.scale(SCALE, SCALE, SCALE);
        SoulBannerModel.draw(pose, buffers, light, overlay, SoulBannerItem.store(banner).count(), time(), 1);
        pose.popPose();
    }

    /** In seconds. */
    public static float time() {
        return Util.getMillis() % AGAIN / 1000f;
    }

    public static void register(RegisterClientExtensionsEvent event) {
        event.registerItem(new IClientItemExtensions() {
            private SoulBannerRenderer renderer;

            @Override
            public BlockEntityWithoutLevelRenderer getCustomRenderer() {
                if (renderer == null) {
                    renderer = new SoulBannerRenderer();
                }
                return renderer;
            }
        }, CTDItems.SOUL_BANNER.get());
    }
}
