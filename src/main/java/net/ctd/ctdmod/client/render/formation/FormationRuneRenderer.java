package net.ctd.ctdmod.client.render.formation;

import com.mojang.blaze3d.vertex.PoseStack;

import net.ctd.ctdmod.blockentity.formation.FormationRuneEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.world.phys.AABB;

/** Draws a corner rune. */
public class FormationRuneRenderer implements BlockEntityRenderer<FormationRuneEntity> {
    private static final RunePicture PICTURE = RunePicture.of("rune_corner", 0.8f);

    public FormationRuneRenderer(BlockEntityRendererProvider.Context context) {}

    @Override
    public void render(FormationRuneEntity rune, float partialTick, PoseStack poseStack, MultiBufferSource buffers,
            int packedLight, int packedOverlay) {
        poseStack.pushPose();
        poseStack.translate(0.5, RunePicture.HEIGHT, 0.5);
        PICTURE.draw(poseStack, buffers, rune.animation(), partialTick, packedLight);
        poseStack.popPose();
    }

    /** The halo goes a little out of the block. */
    @Override
    public AABB getRenderBoundingBox(FormationRuneEntity rune) {
        return new AABB(rune.getBlockPos()).inflate(PICTURE.radius(), 0, PICTURE.radius());
    }
}
