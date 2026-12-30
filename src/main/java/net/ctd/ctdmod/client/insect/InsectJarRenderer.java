package net.ctd.ctdmod.client.insect;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.ctd.ctdmod.herb.HerbStage;
import net.ctd.ctdmod.insect.InsectJarEntity;
import net.ctd.ctdmod.insect.InsectKind;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;

/** The insect in its jar, that walks round on its moss. */
public class InsectJarRenderer implements BlockEntityRenderer<InsectJarEntity> {
    /** Height of the moss. */
    private static final float FLOOR = 3.05f / 16;
    /** One turn of the jar, in ticks. */
    private static final int TURN = 700;

    public InsectJarRenderer(BlockEntityRendererProvider.Context context) {
    }

    /** So that the oldest one just fits. */
    private static float size(InsectKind kind, HerbStage stage) {
        float full = switch (kind) {
            case AZURE_CENTIPEDE -> 0.36f;
            case BLACK_SCORPION -> 0.44f;
            case ICE_SILKWORM -> 0.58f;
        };
        return full * (stage == HerbStage.ANCESTRAL ? 1 : stage == HerbStage.MATURE ? 0.84f : 0.68f);
    }

    @Override
    public void render(InsectJarEntity jar, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        jar.insect().ifPresent(insect -> {
            float age = jar.getLevel().getGameTime() % 72000 + partialTick + (jar.getBlockPos().hashCode() & 0xFF);
            // It walks for a while, then rests; it sleeps while it digests
            boolean awake = insect.isHungry() || insect.isReady(jar.getLevel().getGameTime());
            float pace = awake ? 0.55f : 0;
            float size = size(insect.kind(), insect.stage());
            pose.pushPose();
            pose.translate(0.5, FLOOR, 0.5);
            pose.mulPose(Axis.YP.rotationDegrees(awake ? age % TURN / TURN * 360 : 35 + 3 * Mth.sin(age * 0.02f)));
            pose.scale(size, size, size);
            new InsectPainter(pose, buffers, light, OverlayTexture.NO_OVERLAY).draw(insect.kind(), age * 0.25f * pace, pace, age);
            pose.popPose();
        });
    }
}
