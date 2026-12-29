package net.ctd.ctdmod.client.season.beast;

import com.mojang.blaze3d.vertex.PoseStack;
import net.ctd.ctdmod.season.beast.SpringBud;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** A lotus of life: it opens, breathes, and closes when it is cut. */
public class SpringBudRenderer extends EntityRenderer<SpringBud> {
    private static final float OPENS = 14;
    private static final float CLOSES = 16;

    public SpringBudRenderer(EntityRendererProvider.Context context) {
        super(context);
        shadowRadius = 0.6f;
    }

    @Override
    public void render(SpringBud bud, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        float now = bud.tickCount + partialTick;
        float left = bud.deathTime > 0 ? Mth.clamp(1 - (bud.deathTime + partialTick) / CLOSES, 0, 1) : 1;
        float grown = Mth.sin(Mth.HALF_PI * Math.min(1, now / OPENS)) * left * (1 + 0.05f * Mth.sin(now * 0.15f));
        if (grown > 0.01f) {
            new DragonPainter(pose, buffers, LightTexture.FULL_BRIGHT, LivingEntityRenderer.getOverlayCoords(bud, 0)).bud(grown, bud.getId() * 77 % 360);
        }
        super.render(bud, yaw, partialTick, pose, buffers, light);
    }

    @Override
    public ResourceLocation getTextureLocation(SpringBud bud) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}
