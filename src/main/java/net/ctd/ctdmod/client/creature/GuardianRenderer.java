package net.ctd.ctdmod.client.creature;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.Map;
import java.util.WeakHashMap;
import net.ctd.ctdmod.herb.HerbStage;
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
    private static final int DYING = 20;
    private static final float HEAD_TURNS = 55;
    /** Ticks it takes to lie down or to rise. */
    private static final float LIES_DOWN = 12;

    /** How each one lies, and when it was last seen: it changes little by little. */
    private final Map<HerbGuardian, float[]> lying = new WeakHashMap<>();

    public GuardianRenderer(EntityRendererProvider.Context context) {
        super(context);
        shadowRadius = 0.8f;
    }

    private static float size(HerbStage stage) {
        return stage == HerbStage.ANCESTRAL ? 1.35f : stage == HerbStage.MATURE ? 1.12f : 1;
    }

    private float lying(HerbGuardian guardian, float now) {
        float wanted = guardian.isLying() ? 1 : 0;
        float[] state = lying.computeIfAbsent(guardian, first -> new float[] {wanted, now});
        state[0] = Mth.approach(state[0], wanted, Math.max(0, now - state[1]) / LIES_DOWN);
        state[1] = now;
        return state[0] * state[0] * (3 - 2 * state[0]);
    }

    @Override
    public void render(HerbGuardian guardian, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        pose.pushPose();
        float body = Mth.rotLerp(partialTick, guardian.yBodyRotO, guardian.yBodyRot);
        float head = Mth.rotLerp(partialTick, guardian.yHeadRotO, guardian.yHeadRot);
        pose.mulPose(Axis.YP.rotationDegrees(-body));
        float size = size(guardian.stage());
        if (guardian.deathTime > 0) {                                                       // it falls on its side
            float fall = Math.min(1, Mth.sqrt((guardian.deathTime + partialTick) / DYING * 1.6f));
            pose.translate(0.3f * fall * size, 0.3f * fall * size, 0);
            pose.mulPose(Axis.ZP.rotationDegrees(85 * fall));
        }
        pose.scale(size, size, size);
        float now = guardian.tickCount + partialTick;
        float drawn = guardian.drawnBack(partialTick);
        new BeastPainter(pose, buffers, light, LivingEntityRenderer.getOverlayCoords(guardian, 0)).draw(guardian.kind(), new BeastPainter.Pose(
                guardian.walkAnimation.position(partialTick), Math.min(1, guardian.walkAnimation.speed(partialTick)), now,
                -Mth.clamp(Mth.wrapDegrees(head - body), -HEAD_TURNS, HEAD_TURNS), Mth.lerp(partialTick, guardian.xRotO, guardian.getXRot()) - 34 * Math.max(0, drawn),
                lying(guardian, now), Math.max(guardian.getAttackAnim(partialTick), 0.5f * Math.max(0, -drawn))));
        pose.popPose();
        super.render(guardian, yaw, partialTick, pose, buffers, light);
    }

    @Override
    public ResourceLocation getTextureLocation(HerbGuardian guardian) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}
