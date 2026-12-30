package net.ctd.ctdmod.client.insect;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.ctd.ctdmod.herb.HerbStage;
import net.ctd.ctdmod.insect.VenomousInsect;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** A venomous insect in the world, larger with age. */
public class InsectRenderer extends EntityRenderer<VenomousInsect> {
    private static final int DYING = 20;

    public InsectRenderer(EntityRendererProvider.Context context) {
        super(context);
        shadowRadius = 0.35f;
    }

    static float size(HerbStage stage) {
        return stage == HerbStage.ANCESTRAL ? 0.75f : stage == HerbStage.MATURE ? 0.6f : 0.45f;
    }

    @Override
    public void render(VenomousInsect insect, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(-Mth.rotLerp(partialTick, insect.yBodyRotO, insect.yBodyRot)));
        float size = size(insect.stage());
        if (insect.deathTime > 0) {
            float fall = Math.min(1, Mth.sqrt((insect.deathTime + partialTick) / DYING * 1.6f));
            pose.translate(0, 0.25f * fall * size, 0);
            pose.mulPose(Axis.ZP.rotationDegrees(180 * fall));
        }
        pose.scale(size, size, size);
        new InsectPainter(pose, buffers, light, LivingEntityRenderer.getOverlayCoords(insect, 0)).draw(insect.kind(),
                insect.walkAnimation.position(partialTick), Math.min(1, insect.walkAnimation.speed(partialTick)), insect.tickCount + partialTick, insect.getAttackAnim(partialTick));
        pose.popPose();
        super.render(insect, yaw, partialTick, pose, buffers, light);
    }

    @Override
    public ResourceLocation getTextureLocation(VenomousInsect insect) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}
