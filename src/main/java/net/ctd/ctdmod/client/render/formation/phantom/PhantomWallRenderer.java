package net.ctd.ctdmod.client.render.formation.phantom;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.client.multiblock.GhostVertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

/** Draws the phantom blocks that are not in the world of the client: those that vanish, and all while placing. */
@EventBusSubscriber(modid = CTDMod.MODID, value = Dist.CLIENT)
public final class PhantomWallRenderer {
    /** The outline of the block the player aims at, as the one of the game (RGBA). */
    private static final float[] OUTLINE = {0, 0, 0, 0.4f};

    private static final RandomSource RANDOM = RandomSource.create();

    private PhantomWallRenderer() {
    }

    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS
                || PhantomWorld.walls().isEmpty()) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        Level level = minecraft.level;
        float partialTick = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        Vec3 camera = event.getCamera().getPosition();
        PoseStack poseStack = event.getPoseStack();
        MultiBufferSource.BufferSource buffers = minecraft.renderBuffers().bufferSource();
        PhantomView view = new PhantomView(level);
        for (PhantomWorld.Wall wall : PhantomWorld.walls().values()) {
            if (!wall.isPlacing() && wall.fading().isEmpty() || !event.getFrustum().isVisible(wall.bounds())) {
                continue;
            }
            if (wall.isPlacing()) {
                wall.mesh().draw(wall.cells(), level, camera);
                continue;
            }
            for (PhantomCell cell : wall.fading()) {
                float alpha = cell.alpha(level.getGameTime(), partialTick);
                if (alpha > 0) {
                    draw(cell, alpha, view, camera, poseStack, buffers.getBuffer(RenderType.translucent()));
                }
            }
            buffers.endBatch(RenderType.translucent());
        }
        PhantomPlacer.target().ifPresent(target -> {
            drawOutline(target, level, camera, poseStack, buffers);
            buffers.endBatch(RenderType.lines());
        });
    }

    static void draw(PhantomCell cell, float alpha, PhantomView view, Vec3 camera, PoseStack poseStack,
            VertexConsumer vertices) {
        BlockRenderDispatcher dispatcher = Minecraft.getInstance().getBlockRenderer();
        VertexConsumer buffer = new GhostVertexConsumer(vertices, 1, 1, 1, alpha);
        poseStack.pushPose();
        moveTo(cell.pos, camera, poseStack);
        Vec3 offset = cell.state.getOffset(view, cell.pos);
        poseStack.translate(offset.x, offset.y, offset.z);
        dispatcher.getModelRenderer().tesselateBlock(view, dispatcher.getBlockModel(cell.state), cell.state,
                cell.pos, poseStack, buffer, true, RANDOM, cell.state.getSeed(cell.pos), OverlayTexture.NO_OVERLAY);
        poseStack.popPose();
    }

    private static void drawOutline(PhantomCell cell, Level level, Vec3 camera, PoseStack poseStack,
            MultiBufferSource buffers) {
        VoxelShape shape = cell.state.getShape(level, cell.pos);
        poseStack.pushPose();
        moveTo(cell.pos, camera, poseStack);
        shape.toAabbs().forEach(box -> LevelRenderer.renderLineBox(poseStack, buffers.getBuffer(RenderType.lines()),
                box, OUTLINE[0], OUTLINE[1], OUTLINE[2], OUTLINE[3]));
        poseStack.popPose();
    }

    private static void moveTo(BlockPos pos, Vec3 camera, PoseStack poseStack) {
        poseStack.translate(pos.getX() - camera.x, pos.getY() - camera.y, pos.getZ() - camera.z);
    }
}
