package net.ctd.ctdmod.client.render.formation;

import java.util.List;

import com.mojang.blaze3d.vertex.PoseStack;

import net.ctd.ctdmod.blockentity.formation.FormationRuneEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.world.phys.AABB;

/** Draws a corner rune. */
public class FormationRuneRenderer implements BlockEntityRenderer<FormationRuneEntity> {
    private static final RunePicture PICTURE = RunePicture.of("rune_corner", 0.8f);
    static final List<RenderType> TYPES = List.of(PICTURE.ink(), PICTURE.lit());

    public FormationRuneRenderer(BlockEntityRendererProvider.Context context) {}

    @Override
    public void render(FormationRuneEntity rune, float partialTick, PoseStack poseStack, MultiBufferSource buffers,
            int packedLight, int packedOverlay) {
        poseStack.pushPose();
        poseStack.translate(0.5, RunePicture.HEIGHT, 0.5);
        PICTURE.draw(poseStack, buffers, rune, partialTick, packedLight);
        poseStack.popPose();
    }

    /** Draws a see-through rune where there is none, around the origin of the pose. */
    static void drawGhost(PoseStack poseStack, MultiBufferSource buffers, float alpha) {
        poseStack.pushPose();
        poseStack.translate(0.5, RunePicture.HEIGHT, 0.5);
        PICTURE.drawGhost(poseStack, buffers, alpha);
        poseStack.popPose();
    }

    /** The halo goes a little out of the block. */
    @Override
    public AABB getRenderBoundingBox(FormationRuneEntity rune) {
        return new AABB(rune.getBlockPos()).inflate(PICTURE.radius(), 0, PICTURE.radius());
    }
}
