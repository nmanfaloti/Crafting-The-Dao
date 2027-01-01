package net.ctd.ctdmod.client.village;

import com.mojang.blaze3d.vertex.PoseStack;
import net.ctd.ctdmod.village.murim.block.SlidingDoorBlock;
import net.ctd.ctdmod.village.murim.block.SlidingDoorEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;

/** The door on its way. At rest, it is drawn like any block. */
final class SlidingDoorRenderer implements BlockEntityRenderer<SlidingDoorEntity> {
    /** Blocks it goes by: the edge of the open door still shows. As in tools/village/murim/blocks.py. */
    private static final float WAY = 13 / 16f;

    private final BlockRenderDispatcher blocks;

    SlidingDoorRenderer(BlockEntityRendererProvider.Context context) {
        blocks = context.getBlockRenderDispatcher();
    }

    @Override
    public void render(SlidingDoorEntity entity, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        BlockState state = entity.getBlockState();
        if (!(state.getBlock() instanceof SlidingDoorBlock) || !entity.moving()) {
            return;
        }
        BlockState closed = state.setValue(SlidingDoorBlock.SLIDING, false).setValue(SlidingDoorBlock.OPEN, false);
        Direction way = SlidingDoorBlock.way(state);
        float gone = entity.opening(partialTick) * WAY;
        pose.pushPose();
        pose.translate(way.getStepX() * gone, 0, way.getStepZ() * gone);
        // The game has already turned this model
        MovingModel.draw(blocks.getBlockModel(closed), closed, 0, entity.getLevel(), pose.last(), buffers, light);
        pose.popPose();
    }
}
