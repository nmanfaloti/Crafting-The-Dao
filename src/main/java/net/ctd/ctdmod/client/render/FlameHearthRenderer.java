package net.ctd.ctdmod.client.render;

import com.mojang.blaze3d.vertex.PoseStack;

import net.ctd.ctdmod.alchemy.flame.FlameHearthEntity;
import net.ctd.ctdmod.client.vfx.Aura;
import net.ctd.ctdmod.client.vfx.LateBuffers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;

/** The flame of the brazier: one in the middle and shorter ones around it, kept under the belly of a cauldron. */
public class FlameHearthRenderer implements BlockEntityRenderer<FlameHearthEntity> {
    /** Height of the coal. */
    private static final float BED = 0.3f;
    /** Half heights of the flames. Under a cauldron, the tall one must not come out through the bottom of the pot. */
    private static final float TALL = 0.6f;
    private static final float TALL_COVERED = 0.36f;
    private static final float SMALL = 0.26f;
    private static final int SMALL_FLAMES = 5;
    /** Distance from the middle to the small flames. */
    private static final float SPREAD = 0.24f;
    /** Low enough for the flames, which add up, to keep their colour. */
    private static final float TALL_STRENGTH = 0.8f;
    private static final float SMALL_STRENGTH = 0.45f;
    private static final float GLOW_STRENGTH = 0.4f;
    private static final float SPARKS_STRENGTH = 0.7f;

    public FlameHearthRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public void render(FlameHearthEntity hearth, float partialTick, PoseStack pose, MultiBufferSource solid, int light, int overlay) {
        MultiBufferSource buffers = LateBuffers.get();
        hearth.flame().ifPresent(flame -> {
            int color = flame.value().color();
            int seed = hearth.getBlockPos().hashCode() & 0x7F;
            boolean covered = !hearth.getLevel().isEmptyBlock(hearth.getBlockPos().above());
            float tall = covered ? TALL_COVERED : TALL;
            pose.pushPose();
            pose.translate(0.5, 0, 0.5);
            Aura.draw(Aura.Effect.GLOW, pose, buffers, 0, BED, 0, 0.55f, 0, color, GLOW_STRENGTH, seed);
            Aura.draw(Aura.Effect.FLAME, pose, buffers, 0, BED + tall, 0, tall, 0, color, TALL_STRENGTH, seed);
            Aura.draw(Aura.Effect.SPARKS, pose, buffers, 0, BED + tall, 0, tall, 0, color, SPARKS_STRENGTH, seed);
            for (int i = 0; i < SMALL_FLAMES; i++) {
                float angle = Mth.TWO_PI * i / SMALL_FLAMES;
                Aura.draw(Aura.Effect.FLAME, pose, buffers, Mth.cos(angle) * SPREAD, BED + SMALL, Mth.sin(angle) * SPREAD, SMALL,
                        0, color, SMALL_STRENGTH, seed + 1 + i);
            }
            pose.popPose();
        });
    }

    @Override
    public AABB getRenderBoundingBox(FlameHearthEntity hearth) {
        return new AABB(hearth.getBlockPos()).inflate(1);
    }
}
