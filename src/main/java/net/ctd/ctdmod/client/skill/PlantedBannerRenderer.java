package net.ctd.ctdmod.client.skill;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import net.ctd.ctdmod.skill.effect.PlantedBanner;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;

/** The banner once it stands in the ground; before, it is drawn in the hands of its owner: see {@code BannerBearer}. */
public final class PlantedBannerRenderer extends EntityRenderer<PlantedBanner> {
    /** How deep it stands, in blocks. */
    private static final float SUNK = 0.12f;
    private static final float SHINE = 1.15f;
    /** For its owner, it stands this much farther to their left: at the edge of the view, not over it. */
    private static final float ASIDE = 0.38f;

    public PlantedBannerRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(PlantedBanner banner, float yaw, float partialTick, PoseStack stack, MultiBufferSource buffers, int light) {
        if (banner.state() == PlantedBanner.State.RAISED) {
            return;
        }
        stack.pushPose();
        stack.mulPose(Axis.YP.rotationDegrees(-banner.getYRot()));
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.options.getCameraType().isFirstPerson() && minecraft.getCameraEntity() != null && minecraft.getCameraEntity().getId() == banner.owner()) {
            stack.translate(0, 0, ASIDE);
        }
        float gone = banner.state() == PlantedBanner.State.LEAVES ? Math.min(1, (banner.since() + partialTick) / PlantedBanner.LEAVING) : 0;
        stack.translate(0, -SUNK - gone * gone * SoulBannerModel.HEIGHT, 0);
        SoulBannerModel.draw(stack, buffers, light, OverlayTexture.NO_OVERLAY, banner.souls(), SoulBannerRenderer.time(), SHINE);
        stack.popPose();
    }

    /** It has only colours. */
    @Override
    public ResourceLocation getTextureLocation(PlantedBanner banner) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}
