package net.ctd.ctdmod.client.multiblock;

import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.client.model.data.ModelData;

/** Draws where blocks could go: see-through ones, and a red box around the spots taken by something else. */
public final class GhostBlocks {
    /** Ghost blocks are drawn a bit smaller than a block, see-through and a little blue. */
    private static final float SCALE = 0.85f;
    public static final float ALPHA = 0.5f;
    private static final float RED = 0.75f;
    private static final float GREEN = 0.9f;
    private static final float BLUE = 1f;
    /** Outline of an occupied spot (RGBA). */
    private static final float[] OCCUPIED_COLOR = {1f, 0.2f, 0.2f, 1f};
    private static final double OCCUPIED_INSET = 0.02;

    private GhostBlocks() {
    }

    /** @param poseStack at the origin of the world */
    public static void draw(BlockState state, BlockPos pos, PoseStack poseStack, MultiBufferSource buffers) {
        BlockRenderDispatcher dispatcher = Minecraft.getInstance().getBlockRenderer();
        poseStack.pushPose();
        poseStack.translate(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5);
        poseStack.scale(SCALE, SCALE, SCALE);
        poseStack.translate(-0.5, -0.5, -0.5);
        RenderType renderType = RenderType.translucent();
        dispatcher.getModelRenderer().renderModel(poseStack.last(),
                new GhostVertexConsumer(buffers.getBuffer(renderType), RED, GREEN, BLUE, ALPHA),
                state, dispatcher.getBlockModel(state), 1f, 1f, 1f, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY,
                ModelData.EMPTY, renderType);
        poseStack.popPose();
    }

    /** @param poseStack at the origin of the world */
    public static void drawOccupied(BlockPos pos, PoseStack poseStack, MultiBufferSource buffers) {
        LevelRenderer.renderLineBox(poseStack, buffers.getBuffer(RenderType.lines()),
                new AABB(pos).deflate(OCCUPIED_INSET),
                OCCUPIED_COLOR[0], OCCUPIED_COLOR[1], OCCUPIED_COLOR[2], OCCUPIED_COLOR[3]);
    }
}
