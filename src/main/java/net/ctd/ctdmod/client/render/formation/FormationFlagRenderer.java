package net.ctd.ctdmod.client.render.formation;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.ctd.ctdmod.block.formation.FormationFlagBlock;
import net.ctd.ctdmod.blockentity.formation.FormationFlagEntity;
import net.ctd.ctdmod.client.multiblock.GhostVertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.client.model.data.ModelData;

/**
 * Draws a flag: the pole, which is the block model, and the pennant, a strip of cloth waving in the wind. While its
 * formation runs, the flag is almost invisible, unless someone breaks it.
 * Every pennant points east, as if blown by the same wind.
 * Sizes come from {@code art/formations/design.py}.
 */
public class FormationFlagRenderer implements BlockEntityRenderer<FormationFlagEntity> {
    private static final String CLOTH_TEXTURE = "block/formation/cloth";
    private static final String GLOW_TEXTURE = "entity/formation/cloth_glow";
    private static final RenderType CLOTH = FormationVertices.renderType(CLOTH_TEXTURE);
    private static final RenderType GLOW = FormationVertices.renderType(GLOW_TEXTURE);
    private static final RenderType FADED_CLOTH = FormationVertices.translucentType(CLOTH_TEXTURE);
    private static final RenderType FADED_GLOW = FormationVertices.translucentType(GLOW_TEXTURE);
    /** What is left of a flag while its formation runs. */
    private static final float ACTIVE_ALPHA = 0.1f;
    /** Like the poles of a base seen from far away. */
    private static final int VIEW_DISTANCE = 256;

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
        float activation = flag.activation(partialTick);
        float swing = Mth.lerp(activation, CALM_SWING, ACTIVE_SWING);
        float alpha = AttackBlink.isAttacked(flag) ? 1 : Mth.lerp(activation, 1, ACTIVE_ALPHA);
        // Shifted by the position, so that the flags do not all move together
        int shift = Math.floorMod(flag.getBlockPos().hashCode(), WAVE_TICKS);
        float time = ((flag.getLevel().getGameTime() + shift) % WAVE_TICKS + partialTick) / WAVE_TICKS;
        boolean faded = alpha < 1;
        drawPole(flag.getBlockState(), poseStack, buffers, alpha, packedLight, packedOverlay);
        startCloth(poseStack);
        drawCloth(buffers.getBuffer(faded ? FADED_CLOTH : CLOTH), poseStack.last(), time, swing, alpha, packedLight);
        if (flag.getBlockState().getValue(FormationFlagBlock.LIT) && !AttackBlink.isOut(flag)) {
            // Same shape drawn after the cloth: covers it exactly
            drawCloth(buffers.getBuffer(faded ? FADED_GLOW : GLOW), poseStack.last(), time, swing, alpha,
                    LightTexture.FULL_BRIGHT);
        }
        poseStack.popPose();
    }

    /** Draws a pennant that hangs still, see-through, for a flag that is not there. */
    static void drawGhostCloth(PoseStack poseStack, MultiBufferSource buffers, float alpha) {
        startCloth(poseStack);
        drawCloth(buffers.getBuffer(FADED_CLOTH), poseStack.last(), 0, CALM_SWING, alpha, LightTexture.FULL_BRIGHT);
        poseStack.popPose();
    }

    private static void drawPole(BlockState state, PoseStack poseStack, MultiBufferSource buffers, float alpha,
            int light, int overlay) {
        BlockRenderDispatcher dispatcher = Minecraft.getInstance().getBlockRenderer();
        VertexConsumer buffer = alpha < 1
                ? new GhostVertexConsumer(buffers.getBuffer(Sheets.translucentCullBlockSheet()), 1, 1, 1, alpha)
                : buffers.getBuffer(Sheets.cutoutBlockSheet());
        dispatcher.getModelRenderer().renderModel(poseStack.last(), buffer, state, dispatcher.getBlockModel(state),
                1, 1, 1, light, overlay, ModelData.EMPTY, null);
    }

    /** Pushes a pose in pixels, around the pole. */
    private static void startCloth(PoseStack poseStack) {
        poseStack.pushPose();
        poseStack.translate(0.5, 0, 0.5);
        poseStack.scale(FormationVertices.PIXEL, FormationVertices.PIXEL, FormationVertices.PIXEL);
    }

    private static void drawCloth(VertexConsumer buffer, PoseStack.Pose pose, float time, float swing,
            float alpha, int light) {
        for (int i = 0; i < SEGMENTS; i++) {
            float from = (float) i / SEGMENTS;
            float to = (float) (i + 1) / SEGMENTS;
            addPoint(buffer, pose, from, false, time, swing, alpha, light);
            addPoint(buffer, pose, to, false, time, swing, alpha, light);
            addPoint(buffer, pose, to, true, time, swing, alpha, light);
            addPoint(buffer, pose, from, true, time, swing, alpha, light);
        }
    }

    /** @param along from 0 at the pole to 1 at the tip */
    private static void addPoint(VertexConsumer buffer, PoseStack.Pose pose, float along, boolean top, float time,
            float swing, float alpha, int light) {
        float angle = Mth.TWO_PI * (time - along * WAVES);
        float side = Mth.sin(angle) * swing * along;
        float shade = 1 - FOLD_SHADE * (1 + Mth.cos(angle) * along);
        FormationVertices.add(buffer, pose,
                START + LENGTH * along, (top ? TOP : BOTTOM) - SAG * along * along, side,
                MAX_U * along, top ? 0 : MAX_V, light == LightTexture.FULL_BRIGHT ? 1 : shade, alpha, light);
    }

    /** The pennant goes out of the block, to the side and above. */
    @Override
    public AABB getRenderBoundingBox(FormationFlagEntity flag) {
        return new AABB(flag.getBlockPos()).expandTowards(1, 1, 0);
    }

    @Override
    public int getViewDistance() {
        return VIEW_DISTANCE;
    }
}
