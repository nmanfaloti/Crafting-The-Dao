package net.ctd.ctdmod.client.render.formation;

import com.mojang.blaze3d.vertex.PoseStack;

import net.ctd.ctdmod.blockentity.formation.FormationCenterRuneEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.world.phys.AABB;

/** Draws the central rune, and the great circle around it while the formation runs. */
public class FormationCenterRuneRenderer implements BlockEntityRenderer<FormationCenterRuneEntity> {
    private static final RunePicture PICTURE = RunePicture.of("rune_center", 1.3f);

    public FormationCenterRuneRenderer(BlockEntityRendererProvider.Context context) {}

    @Override
    public void render(FormationCenterRuneEntity rune, float partialTick, PoseStack poseStack,
            MultiBufferSource buffers, int packedLight, int packedOverlay) {
        float activation = rune.animation().activation(partialTick);
        int radius = rune.circleRadius();
        poseStack.pushPose();
        poseStack.translate(0.5, RunePicture.HEIGHT, 0.5);
        if (activation > 0 && radius > 0) {
            FormationCircle.draw(poseStack, buffers, radius, activation,
                    rune.getLevel().getGameTime(), partialTick);
        }
        PICTURE.draw(poseStack, buffers, rune.animation(), partialTick, packedLight);
        poseStack.popPose();
    }

    /** The circle covers several chunks: it must not vanish with the chunk of its centre. */
    @Override
    public boolean shouldRenderOffScreen(FormationCenterRuneEntity rune) {
        return true;
    }

    @Override
    public AABB getRenderBoundingBox(FormationCenterRuneEntity rune) {
        double reach = FormationCircle.reach(rune.circleRadius());
        return new AABB(rune.getBlockPos()).inflate(reach, 0, reach).expandTowards(0, FormationCircle.LIGHT_HEIGHT, 0);
    }
}
