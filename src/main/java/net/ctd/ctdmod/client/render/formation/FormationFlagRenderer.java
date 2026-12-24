package net.ctd.ctdmod.client.render.formation;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.ctd.ctdmod.block.formation.FormationFlagBlock;
import net.ctd.ctdmod.blockentity.formation.FormationFlagEntity;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;

/**
 * Draws the pennant of a flag as a strip of cloth waving in the wind; the pole is the block model.
 * Every pennant points east, as if blown by the same wind.
 * Sizes come from {@code art/formations/design.py}.
 */
public class FormationFlagRenderer implements BlockEntityRenderer<FormationFlagEntity> {
    private static final RenderType CLOTH = FormationVertices.renderType("block/formation/cloth");
    private static final RenderType GLOW = FormationVertices.renderType("entity/formation/cloth_glow");

    // Pennant when flat, from the axis of the pole
    private static final float START = 1;
    private static final float LENGTH = 18;
    private static final float BOTTOM = 14.5f;
    private static final float TOP = 26.5f;
    /** Part of the texture filled by the pennant. */
    private static final float MAX_U = 36 / 64f;
    private static final float MAX_V = 24 / 32f;

    private static final int SEGMENTS = 9;
    private static final int WAVE_TICKS = 36;
    /** Waves along the cloth. */
    private static final float WAVES = 1.3f;
    /** Sideways swing of the tip, in pixels. */
    private static final float CALM_SWING = 1;
    private static final float ACTIVE_SWING = 2.4f;
    /** How far the weight of the cloth pulls the tip down, in pixels. */
    private static final float SAG = 1.2f;
    /** How much the folds darken the cloth. */
    private static final float FOLD_SHADE = 0.15f;

    public FormationFlagRenderer(BlockEntityRendererProvider.Context context) {}

    @Override
    public void render(FormationFlagEntity flag, float partialTick, PoseStack poseStack, MultiBufferSource buffers,
            int packedLight, int packedOverlay) {
        float swing = Mth.lerp(flag.activation(partialTick), CALM_SWING, ACTIVE_SWING);
        // Shifted by the position, so that the flags do not all move together
        int shift = Math.floorMod(flag.getBlockPos().hashCode(), WAVE_TICKS);
        float time = ((flag.getLevel().getGameTime() + shift) % WAVE_TICKS + partialTick) / WAVE_TICKS;

        poseStack.pushPose();
        poseStack.translate(0.5, 0, 0.5);
        poseStack.scale(FormationVertices.PIXEL, FormationVertices.PIXEL, FormationVertices.PIXEL);
        drawCloth(buffers.getBuffer(CLOTH), poseStack.last(), time, swing, packedLight);
        if (flag.getBlockState().getValue(FormationFlagBlock.LIT)) {
            // Same shape drawn after the cloth: covers it exactly
            drawCloth(buffers.getBuffer(GLOW), poseStack.last(), time, swing, LightTexture.FULL_BRIGHT);
        }
        poseStack.popPose();
    }

    private static void drawCloth(VertexConsumer buffer, PoseStack.Pose pose, float time, float swing, int light) {
        for (int i = 0; i < SEGMENTS; i++) {
            float from = (float) i / SEGMENTS;
            float to = (float) (i + 1) / SEGMENTS;
            addPoint(buffer, pose, from, false, time, swing, light);
            addPoint(buffer, pose, to, false, time, swing, light);
            addPoint(buffer, pose, to, true, time, swing, light);
            addPoint(buffer, pose, from, true, time, swing, light);
        }
    }

    /** @param along from 0 at the pole to 1 at the tip */
    private static void addPoint(VertexConsumer buffer, PoseStack.Pose pose, float along, boolean top, float time,
            float swing, int light) {
        float angle = Mth.TWO_PI * (time - along * WAVES);
        float side = Mth.sin(angle) * swing * along;
        float shade = 1 - FOLD_SHADE * (1 + Mth.cos(angle) * along);
        FormationVertices.add(buffer, pose,
                START + LENGTH * along, (top ? TOP : BOTTOM) - SAG * along * along, side,
                MAX_U * along, top ? 0 : MAX_V, light == LightTexture.FULL_BRIGHT ? 1 : shade, light);
    }

    /** The pennant goes out of the block, to the side and above. */
    @Override
    public AABB getRenderBoundingBox(FormationFlagEntity flag) {
        return new AABB(flag.getBlockPos()).expandTowards(1, 1, 0);
    }
}
