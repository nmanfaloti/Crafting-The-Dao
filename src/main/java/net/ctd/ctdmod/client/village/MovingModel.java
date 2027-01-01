package net.ctd.ctdmod.client.village;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.model.data.ModelData;

/** Draws a block that moves in the same light as when it is still, so that nothing is seen when it starts or stops. */
final class MovingModel {
    private static final Direction[] SIDES = {Direction.DOWN, Direction.UP, Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST, null};
    private static final int QUARTER = 90;

    private MovingModel() {
    }

    /** turn: degrees the pose has already turned the model by, clockwise seen from above. */
    static void draw(BakedModel model, BlockState state, float turn, BlockAndTintGetter level, PoseStack.Pose pose, MultiBufferSource buffers, int light) {
        VertexConsumer buffer = buffers.getBuffer(RenderType.cutout());
        RandomSource random = RandomSource.create(0);
        for (Direction side : SIDES) {
            for (BakedQuad quad : model.getQuads(state, side, random, ModelData.EMPTY, null)) {
                float shade = level.getShade(turned(quad.getDirection(), turn), quad.isShade());
                buffer.putBulkData(pose, quad, shade, shade, shade, 1, light, OverlayTexture.NO_OVERLAY);
            }
        }
    }

    private static Direction turned(Direction side, float turn) {
        return side.getAxis().isVertical() ? side : Direction.from2DDataValue(side.get2DDataValue() + Math.round(turn / QUARTER));
    }
}
