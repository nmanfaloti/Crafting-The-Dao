package net.ctd.ctdmod.client.village;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.ctd.ctdmod.village.murim.furniture.FurnitureBlock;
import net.ctd.ctdmod.village.murim.furniture.Leaf;
import net.ctd.ctdmod.village.murim.furniture.StorageEntity;
import net.ctd.ctdmod.village.murim.furniture.Storing;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/** The doors, lids and drawers of what someone looks into. Closed, it is drawn with the ground, and costs nothing. */
final class StorageRenderer implements BlockEntityRenderer<StorageEntity> {
    private static final float PIXEL = 16;
    private static final double REACH = 2;

    StorageRenderer(BlockEntityRendererProvider.Context context) {
    }

    static ModelResourceLocation body(Block block) {
        return StruckRenderer.model(block, "_still");
    }

    static ModelResourceLocation leaf(Block block, Leaf leaf) {
        return StruckRenderer.model(block, "_" + leaf.name());
    }

    @Override
    public void render(StorageEntity entity, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        BlockState state = entity.getBlockState();
        if (!entity.isMoving() || !(state.getBlock() instanceof FurnitureBlock block) || !(block.role() instanceof Storing storing)) {
            return;
        }
        float opening = entity.opening(partialTick);
        float turn = state.getValue(FurnitureBlock.FACING).toYRot();
        pose.pushPose();
        pose.translate(0.5, 0, 0.5);
        pose.mulPose(Axis.YN.rotationDegrees(turn));
        pose.translate(-0.5, 0, -0.5);
        draw(body(block), entity, turn, pose, buffers, light);
        for (Leaf leaf : storing.leaves()) {
            pose.pushPose();
            pose.translate(leaf.slide().x * opening / PIXEL, leaf.slide().y * opening / PIXEL, leaf.slide().z * opening / PIXEL);
            pose.translate(leaf.hinge().x / PIXEL, leaf.hinge().y / PIXEL, leaf.hinge().z / PIXEL);
            pose.mulPose(axis(leaf).rotationDegrees(leaf.angle() * opening));
            pose.translate(-leaf.hinge().x / PIXEL, -leaf.hinge().y / PIXEL, -leaf.hinge().z / PIXEL);
            draw(leaf(block, leaf), entity, turn, pose, buffers, light);
            pose.popPose();
        }
        pose.popPose();
    }

    private static Axis axis(Leaf leaf) {
        return switch (leaf.axis()) {
            case X -> Axis.XP;
            case Y -> Axis.YP;
            case Z -> Axis.ZP;
        };
    }

    private static void draw(ModelResourceLocation model, StorageEntity entity, float turn, PoseStack pose, MultiBufferSource buffers, int light) {
        MovingModel.draw(Minecraft.getInstance().getModelManager().getModel(model), entity.getBlockState(), turn, entity.getLevel(), pose.last(), buffers, light);
    }

    @Override
    public AABB getRenderBoundingBox(StorageEntity entity) {
        return new AABB(entity.getBlockPos()).inflate(REACH);
    }
}
