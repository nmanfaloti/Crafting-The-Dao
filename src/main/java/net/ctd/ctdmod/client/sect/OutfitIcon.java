package net.ctd.ctdmod.client.sect;

import org.joml.Vector3f;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import net.ctd.ctdmod.sect.outfit.OutfitItem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/** A piece of an outfit as an item: the piece itself, its front ahead, as big as an item can be. */
final class OutfitIcon extends BlockEntityWithoutLevelRenderer {
    /** Its longest side, as a share of an item. */
    private static final float SIZE = 0.95f;

    OutfitIcon() {
        super(Minecraft.getInstance().getBlockEntityRenderDispatcher(), Minecraft.getInstance().getEntityModels());
    }

    @Override
    public void renderByItem(ItemStack stack, ItemDisplayContext context, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        ResourceLocation outfit = OutfitItem.outfit(stack);
        OutfitPiece piece = outfit == null ? null : OutfitModel.of(outfit).map(model -> model.piece(((OutfitItem) stack.getItem()).getEquipmentSlot())).orElse(null);
        if (piece == null) {
            return;
        }
        pose.pushPose();
        pose.translate(0.5f, 0.5f, 0.5f);
        float scale = SIZE / piece.longest();
        pose.scale(scale, scale, scale);
        // models have their head down
        pose.mulPose(Axis.XP.rotationDegrees(180));
        Vector3f middle = piece.middle();
        pose.translate(-middle.x, -middle.y, -middle.z);
        RenderType type = RenderType.entityCutoutNoCull(OutfitItem.texture(outfit));
        piece.draw(pose, ItemRenderer.getFoilBuffer(buffers, type, true, stack.hasFoil()), OutfitPose.STILL, light, overlay, -1);
        piece.drawInked(pose, buffers, OutfitItem.texture(outfit), OutfitPose.STILL, light, overlay);
        pose.popPose();
    }
}
