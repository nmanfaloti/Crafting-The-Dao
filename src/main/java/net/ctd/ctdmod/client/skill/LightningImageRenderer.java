package net.ctd.ctdmod.client.skill;

import com.mojang.blaze3d.vertex.PoseStack;

import net.ctd.ctdmod.skill.effect.LightningImage;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;

/** An image looks like its owner when they left it. It has no name. */
public final class LightningImageRenderer extends EntityRenderer<LightningImage> {
    /** Of a player. */
    private static final float SHADOW = 0.5f;
    /** Its author still stands in it when nearer than this, in blocks: it would hide everything from them. */
    private static final double INSIDE = 0.9;

    public LightningImageRenderer(EntityRendererProvider.Context context) {
        super(context);
        shadowRadius = SHADOW;
    }

    @Override
    public void render(LightningImage image, float yaw, float partialTick, PoseStack stack, MultiBufferSource buffers, int light) {
        if (LikenessKeeper.isOwn(image) && image.position().subtract(entityRenderDispatcher.camera.getPosition()).horizontalDistance() < INSIDE) {
            return;
        }
        Likeness likeness = LikenessKeeper.of(image, partialTick);
        if (likeness != null) {
            likeness.draw(stack.last(), buffers, light);
        }
    }

    /** It has those of its owner. */
    @Override
    public ResourceLocation getTextureLocation(LightningImage image) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}
