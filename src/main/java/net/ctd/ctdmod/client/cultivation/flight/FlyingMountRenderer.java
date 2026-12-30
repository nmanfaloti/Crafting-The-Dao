package net.ctd.ctdmod.client.cultivation.flight;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.ctd.ctdmod.client.forge.weapon.FlyingSwords;
import net.ctd.ctdmod.cultivation.flight.FlyingMount;
import net.ctd.ctdmod.cultivation.flight.Leaning;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;

/** Draws a flying sword lying flat, leaning as it flies. It rises and sinks a little while it waits. */
public final class FlyingMountRenderer extends EntityRenderer<FlyingMount> {
    private static final float SWAY = 0.04f;
    private static final float PACE = 0.08f;
    /** Of the sword, large enough to stand on. Its rider stands ahead of the guard, on the blade. */
    private static final float SIZE = 1.7f;
    private static final float GUARD = 0.55f;
    private static final float UNDER = 0.03f;
    /** From here on, in blocks, its small details are no larger than a point of the screen. */
    private static final double FAR = 20;

    public FlyingMountRenderer(EntityRendererProvider.Context context) {
        super(context);
        shadowRadius = 0.5f;
    }

    @Override
    public void render(FlyingMount mount, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        Leaning leaning = mount.leaning();
        pose.pushPose();
        pose.translate(0, FlyingMount.HEIGHT + (mount.isVehicle() ? 0 : SWAY * Mth.sin((mount.tickCount + partialTick) * PACE)), 0);
        pose.mulPose(Axis.YP.rotationDegrees(180 - yaw));
        pose.mulPose(Axis.XP.rotationDegrees(-leaning.pitch(partialTick)));
        pose.mulPose(Axis.ZP.rotationDegrees(-leaning.roll(partialTick)));
        pose.translate(0, -UNDER, GUARD);
        pose.mulPose(Axis.XP.rotationDegrees(-90));
        pose.scale(SIZE, SIZE, SIZE);
        FlyingSwords.draw(mount.artifact(), pose, light, isFar(mount));
        pose.popPose();
        super.render(mount, yaw, partialTick, pose, buffers, light);
    }

    private boolean isFar(FlyingMount mount) {
        Player player = Minecraft.getInstance().player;
        return entityRenderDispatcher.distanceToSqr(mount) > FAR * FAR && (player == null || !player.isScoping());
    }

    @Override
    public ResourceLocation getTextureLocation(FlyingMount mount) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}
