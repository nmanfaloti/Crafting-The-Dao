package net.ctd.ctdmod.client.creature;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.Map;
import java.util.WeakHashMap;
import net.ctd.ctdmod.herb.HerbStage;
import net.ctd.ctdmod.herb.guardian.GuardianKind;
import net.ctd.ctdmod.herb.guardian.HerbGuardian;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** A guardian of herbs, larger by a strong herb. */
public class GuardianRenderer extends EntityRenderer<HerbGuardian> {
    private static final float DYING = 20;

    /** How each one moved when it was last seen. */
    private final Map<HerbGuardian, BeastMotion> motions = new WeakHashMap<>();

    public GuardianRenderer(EntityRendererProvider.Context context) {
        super(context);
        shadowRadius = 0.8f;
    }

    private static float size(HerbStage stage) {
        return stage == HerbStage.ANCESTRAL ? 1.35f : stage == HerbStage.MATURE ? 1.12f : 1;
    }

    /** Its legs give way, then it falls on its side, faster and faster, and hardly bounces. */
    static float fallen(float dying) {
        float t = Mth.clamp((dying - 0.2f) / 0.5f, 0, 1);
        float bounce = Mth.clamp((dying - 0.7f) / 0.2f, 0, 1);
        return t * t - 0.05f * Mth.sin(bounce * Mth.PI);
    }

    @Override
    public void render(HerbGuardian guardian, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        float size = size(guardian.stage());
        BeastPose now = motions.computeIfAbsent(guardian, first -> new BeastMotion()).now(guardian, partialTick, BeastPainter.hip(guardian.kind()) * size, size);
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(-Mth.rotLerp(partialTick, guardian.yBodyRotO, guardian.yBodyRot)));
        if (guardian.deathTime > 0) {
            float fall = fallen(Math.min(1, (guardian.deathTime + partialTick) / DYING));
            pose.translate(0.3f * fall * size, (guardian.kind() == GuardianKind.JADE_SERPENT ? 0.42f : 0.33f) * fall * size, 0);
            pose.mulPose(Axis.ZP.rotationDegrees((guardian.kind() == GuardianKind.JADE_SERPENT ? 150 : 86) * fall));
        }
        pose.scale(size, size, size);
        new BeastPainter(pose, buffers, light, LivingEntityRenderer.getOverlayCoords(guardian, 0)).draw(guardian.kind(), now);
        pose.popPose();
        super.render(guardian, yaw, partialTick, pose, buffers, light);
    }

    @Override
    public ResourceLocation getTextureLocation(HerbGuardian guardian) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}
