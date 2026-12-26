package net.ctd.ctdmod.client.render.formation;

import java.util.List;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;

import net.ctd.ctdmod.block.CTDMultiBlockControllerBlock;
import net.ctd.ctdmod.blockentity.formation.FormationCoreEntity;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Draws the glowing taiji and the ring of trigrams of a running formation, turning in opposite directions. Some
 * formations show their great circle instead of the ring.
 * Sizes come from {@code art/formations/design.py}.
 */
public class FormationCoreRenderer implements BlockEntityRenderer<FormationCoreEntity> {
    private static final RenderType TAIJI = FormationVertices.renderType("entity/formation/taiji_on");
    private static final RenderType RING = FormationVertices.renderType("entity/formation/ring");
    static final List<RenderType> TYPES = List.of(TAIJI, RING);
    private static final float TAIJI_SIZE = 13;
    private static final float TAIJI_HEIGHT = 12.3f;
    private static final float RING_SIZE = 48;
    private static final float RING_HEIGHT = 8;
    /** Ticks for a full turn. */
    private static final int TURN_TICKS = 160;

    public FormationCoreRenderer(BlockEntityRendererProvider.Context context) {}

    @Override
    public void render(FormationCoreEntity core, float partialTick, PoseStack poseStack, MultiBufferSource buffers,
            int packedLight, int packedOverlay) {
        float angle = 360f * (core.getLevel().getGameTime() % TURN_TICKS + partialTick) / TURN_TICKS;
        if (core.getBlockState().getValue(CTDMultiBlockControllerBlock.ACTIVE) && !AttackBlink.isOut(core)
                && !HiddenPartsView.isHidden(core)) {
            drawFlat(TAIJI, TAIJI_SIZE, TAIJI_HEIGHT, angle, poseStack, buffers);
        }
        if (core.formationAnimation().look().circleWithFlags()) {
            poseStack.pushPose();
            poseStack.translate(0.5, RunePicture.HEIGHT, 0.5);
            FormationDisplay.draw(core, core.formationAnimation(), partialTick, poseStack, buffers);
            poseStack.popPose();
            return;
        }
        FormationDisplay.followSight(core, core.formationAnimation());
        float activation = core.activation(partialTick);
        if (activation > 0 && core.formationAnimation().isShown()) {
            drawFlat(RING, RING_SIZE * activation, RING_HEIGHT, -angle, poseStack, buffers);
        }
    }

    /** Draws a glowing square picture lying flat over the centre of the block. */
    private static void drawFlat(RenderType type, float size, float height, float angle, PoseStack poseStack,
            MultiBufferSource buffers) {
        poseStack.pushPose();
        poseStack.translate(0.5, height * FormationVertices.PIXEL, 0.5);
        poseStack.mulPose(Axis.YP.rotationDegrees(angle));
        float scale = size * FormationVertices.PIXEL;
        poseStack.scale(scale, scale, scale);
        VertexConsumer buffer = buffers.getBuffer(type);
        corner(buffer, poseStack.last(), 0, 0);
        corner(buffer, poseStack.last(), 0, 1);
        corner(buffer, poseStack.last(), 1, 1);
        corner(buffer, poseStack.last(), 1, 0);
        poseStack.popPose();
    }

    private static void corner(VertexConsumer buffer, PoseStack.Pose pose, float u, float v) {
        FormationVertices.add(buffer, pose, u - 0.5f, 0, v - 0.5f, u, v, 1, LightTexture.FULL_BRIGHT);
    }

    /** The great circle covers several chunks: it must not vanish with the chunk of the core. */
    @Override
    public boolean shouldRenderOffScreen(FormationCoreEntity core) {
        return core.formationAnimation().look().circleWithFlags();
    }

    @Override
    public boolean shouldRender(FormationCoreEntity core, Vec3 camera) {
        return FormationDisplay.isNear(core, core.formationAnimation(), camera, getViewDistance());
    }

    /** The ring goes out of the block: without this it would vanish as soon as the core leaves the screen. */
    @Override
    public AABB getRenderBoundingBox(FormationCoreEntity core) {
        if (core.formationAnimation().look().circleWithFlags()) {
            return FormationDisplay.bounds(core, core.formationAnimation());
        }
        double overhang = (RING_SIZE * FormationVertices.PIXEL - 1) / 2;
        return new AABB(core.getBlockPos()).inflate(overhang, 0, overhang);
    }
}
