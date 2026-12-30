package net.ctd.ctdmod.client.village;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.ctd.ctdmod.village.murim.furniture.FurnitureBlock;
import net.ctd.ctdmod.village.murim.furniture.Struck;
import net.ctd.ctdmod.village.murim.furniture.StruckEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import org.joml.Vector3f;

/** Bags, dummies and gongs that swing after a blow. The rest of the time they are drawn with the ground, and cost nothing. */
final class StruckRenderer implements BlockEntityRenderer<StruckEntity> {
    /** Ticks: how long a swing lasts, how fast it fades, and how long it is still drawn while the ground takes the block back. */
    private static final float LASTS = 60;
    private static final float FADES = 12;
    private static final float HANDOVER = 10;
    /** Radians per tick. */
    private static final float SPEED = 0.5f;
    private static final double REACH = 2;

    StruckRenderer(BlockEntityRendererProvider.Context context) {
    }

    static ModelResourceLocation moving(Block block) {
        return model(block, "_moving");
    }

    /** Only for what is framed. */
    static ModelResourceLocation still(Block block) {
        return model(block, "_still");
    }

    private static ModelResourceLocation model(Block block, String part) {
        return SwayingRenderer.model("furniture/" + BuiltInRegistries.BLOCK.getKey(block).getPath() + part);
    }

    @Override
    public void render(StruckEntity entity, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        BlockState state = entity.getBlockState();
        float age = entity.getLevel().getGameTime() - entity.struckAt() + partialTick;
        if (entity.swinging() && age > LASTS) {
            entity.swing(false);
        }
        if (entity.struckAt() == 0 || age > LASTS + HANDOVER || !(state.getBlock() instanceof FurnitureBlock block) || !(block.role() instanceof Struck struck)) {
            return;
        }
        float turn = state.getValue(FurnitureBlock.FACING).toYRot();
        if (struck.framed()) {
            draw(still(block), entity, turn, pose, buffers, light);
        }
        pose.pushPose();
        float angle = age > LASTS ? 0 : struck.angle() * (float) Math.exp(-age / FADES) * Mth.sin(age * SPEED);
        Direction push = entity.push();
        // What hangs goes the way of the blow by its foot, what stands by its head
        float way = struck.pivot() == 0 ? -1 : 1;
        pose.translate(0.5, struck.pivot(), 0.5);
        pose.mulPose(Axis.of(new Vector3f(-push.getStepZ(), 0, push.getStepX())).rotationDegrees(way * angle));
        pose.translate(-0.5, -struck.pivot(), -0.5);
        draw(moving(block), entity, turn, pose, buffers, light);
        pose.popPose();
    }

    private static void draw(ModelResourceLocation model, StruckEntity entity, float turn, PoseStack pose, MultiBufferSource buffers, int light) {
        pose.pushPose();
        pose.translate(0.5, 0, 0.5);
        pose.mulPose(Axis.YN.rotationDegrees(turn));
        pose.translate(-0.5, 0, -0.5);
        MovingModel.draw(Minecraft.getInstance().getModelManager().getModel(model), entity.getBlockState(), turn, entity.getLevel(), pose.last(), buffers, light);
        pose.popPose();
    }

    @Override
    public AABB getRenderBoundingBox(StruckEntity entity) {
        return new AABB(entity.getBlockPos()).inflate(REACH);
    }
}
