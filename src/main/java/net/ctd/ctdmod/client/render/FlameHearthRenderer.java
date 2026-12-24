package net.ctd.ctdmod.client.render;

import com.mojang.blaze3d.vertex.PoseStack;

import net.ctd.ctdmod.alchemy.flame.FlameHearthEntity;
import net.ctd.ctdmod.client.vfx.Aura;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.AABB;

/** The flame in the hearth: a tall one through the opening on top, and one licking out of each side. */
public class FlameHearthRenderer implements BlockEntityRenderer<FlameHearthEntity> {
    /** Height of the coal. */
    private static final float BED = 0.25f;
    private static final float TALL = 0.62f;
    private static final float SMALL = 0.24f;
    /** Distance from the middle of the block to the side flames. */
    private static final float SIDE = 0.43f;
    /** Low enough for the flames, which add up, to keep their colour. */
    private static final float TALL_STRENGTH = 0.55f;
    private static final float SMALL_STRENGTH = 0.4f;
    private static final float GLOW_STRENGTH = 0.4f;

    public FlameHearthRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public void render(FlameHearthEntity hearth, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        hearth.flame().ifPresent(flame -> {
            int color = flame.value().color();
            int seed = hearth.getBlockPos().hashCode() & 0x7F;
            pose.pushPose();
            pose.translate(0.5, 0, 0.5);
            Aura.draw(Aura.Effect.GLOW, pose, buffers, 0, BED, 0, 0.55f, 0, color, GLOW_STRENGTH, seed);
            Aura.draw(Aura.Effect.FLAME, pose, buffers, 0, BED + TALL, 0, TALL, 0, color, TALL_STRENGTH, seed);
            Aura.draw(Aura.Effect.SPARKS, pose, buffers, 0, 1.1f, 0, 0.5f, 0, color, 0.8f, seed);
            for (Direction side : Direction.Plane.HORIZONTAL) {
                Aura.draw(Aura.Effect.FLAME, pose, buffers, side.getStepX() * SIDE, BED + SMALL, side.getStepZ() * SIDE, SMALL,
                        0, color, SMALL_STRENGTH, seed + 1 + side.get2DDataValue());
            }
            pose.popPose();
        });
    }

    @Override
    public AABB getRenderBoundingBox(FlameHearthEntity hearth) {
        return new AABB(hearth.getBlockPos()).inflate(1);
    }
}
