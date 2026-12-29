package net.ctd.ctdmod.client.season.beast;

import com.mojang.blaze3d.vertex.PoseStack;
import net.ctd.ctdmod.season.beast.TigerBlade;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** A great sword in the ground: it quivers when it has just fallen. */
public class TigerBladeRenderer extends EntityRenderer<TigerBlade> {
    private static final float QUIVERS = 14;

    public TigerBladeRenderer(EntityRendererProvider.Context context) {
        super(context);
        shadowRadius = 0.5f;
    }

    /** How much it leans; the one that falls leans as the one it leaves. */
    static float tilt(double x, double z) {
        return 7 * Mth.sin((float) (x * 3.1 + z * 1.7));
    }

    static float turn(double x, double z) {
        return (float) Mth.positiveModulo(x * 97 + z * 57, 360);
    }

    @Override
    public void render(TigerBlade blade, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        float now = blade.tickCount + partialTick;
        float quiver = 5 * Mth.sin(now * 2.4f) * Mth.clamp(1 - now / QUIVERS, 0, 1);
        new TigerPainter(pose, buffers, blade.isLit() ? LightTexture.FULL_BRIGHT : light, OverlayTexture.NO_OVERLAY)
                .blade(0, turn(blade.getX(), blade.getZ()), tilt(blade.getX(), blade.getZ()) + quiver, 1);
        super.render(blade, yaw, partialTick, pose, buffers, light);
    }

    @Override
    public ResourceLocation getTextureLocation(TigerBlade blade) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}
