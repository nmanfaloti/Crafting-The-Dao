package net.ctd.ctdmod.client.render.formation;

import com.mojang.blaze3d.vertex.PoseStack;

import net.ctd.ctdmod.blockentity.formation.FormationCenterRuneEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Draws the central rune, and its formation around it while it runs. */
public class FormationCenterRuneRenderer implements BlockEntityRenderer<FormationCenterRuneEntity> {
    public FormationCenterRuneRenderer(BlockEntityRendererProvider.Context context) {}

    @Override
    public void render(FormationCenterRuneEntity rune, float partialTick, PoseStack poseStack,
            MultiBufferSource buffers, int packedLight, int packedOverlay) {
        poseStack.pushPose();
        poseStack.translate(0.5, RunePicture.HEIGHT, 0.5);
        FormationCircles.of(rune.runner().look()).centerRune()
                .draw(poseStack, buffers, rune, partialTick, packedLight);
        FormationDisplay.draw(rune, rune.formationAnimation(), partialTick, poseStack, buffers);
        poseStack.popPose();
    }

    /** The circle covers several chunks: it must not vanish with the chunk of its centre. */
    @Override
    public boolean shouldRenderOffScreen(FormationCenterRuneEntity rune) {
        return true;
    }

    @Override
    public boolean shouldRender(FormationCenterRuneEntity rune, Vec3 camera) {
        return FormationDisplay.isNear(rune, rune.formationAnimation(), camera, getViewDistance());
    }

    @Override
    public AABB getRenderBoundingBox(FormationCenterRuneEntity rune) {
        return FormationDisplay.bounds(rune, rune.formationAnimation());
    }
}
