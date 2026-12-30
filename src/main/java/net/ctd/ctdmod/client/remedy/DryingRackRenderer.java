package net.ctd.ctdmod.client.remedy;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.ctd.ctdmod.remedy.DryingRackBlock;
import net.ctd.ctdmod.remedy.DryingRackEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/** The herbs on their hooks, head down, that sway a little. The picture of a dried one already hangs. */
public class DryingRackRenderer implements BlockEntityRenderer<DryingRackEntity> {
    private static final float FIRST = 3.5f / 16;
    private static final float APART = 3 / 16f;
    /** Where the twine holds them. */
    private static final float BAR = 13 / 16f;
    private static final float SIZE = 0.44f;
    private static final float SWAY = 2.5f;

    private final ItemRenderer items;

    public DryingRackRenderer(BlockEntityRendererProvider.Context context) {
        items = context.getItemRenderer();
    }

    @Override
    public void render(DryingRackEntity rack, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        float age = rack.getLevel().getGameTime() % 72000 + partialTick;
        pose.pushPose();
        pose.translate(0.5, 0, 0.5);
        pose.mulPose(Axis.YP.rotationDegrees(-rack.getBlockState().getValue(DryingRackBlock.FACING).toYRot()));
        for (int hook = 0; hook < DryingRackEntity.HOOKS; hook++) {
            ItemStack herb = rack.on(hook);
            if (!herb.isEmpty()) {
                pose.pushPose();
                pose.translate(FIRST + hook * APART - 0.5f, BAR, 0);
                pose.mulPose(Axis.XP.rotationDegrees(SWAY * Mth.sin(age * 0.05f + hook * 1.7f)));
                pose.translate(0, -SIZE / 2, 0);
                pose.mulPose(Axis.YP.rotationDegrees(hook % 2 == 0 ? 25 : -30));
                if (!rack.isDry(hook)) {
                    pose.mulPose(Axis.ZP.rotationDegrees(180));
                }
                pose.scale(SIZE, SIZE, SIZE);
                items.renderStatic(herb, ItemDisplayContext.FIXED, light, overlay, pose, buffers, rack.getLevel(), hook);
                pose.popPose();
            }
        }
        pose.popPose();
    }
}
