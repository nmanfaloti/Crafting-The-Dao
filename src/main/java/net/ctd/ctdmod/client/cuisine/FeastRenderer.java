package net.ctd.ctdmod.client.cuisine;

import com.mojang.blaze3d.vertex.PoseStack;
import net.ctd.ctdmod.client.remedy.MortarRenderer;
import net.ctd.ctdmod.cuisine.CookingSettings;
import net.ctd.ctdmod.cuisine.FeastEntity;
import net.ctd.ctdmod.cuisine.Quality;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.util.Mth;

/** A tureen in the middle, and a full bowl for each serving left. */
public class FeastRenderer implements BlockEntityRenderer<FeastEntity> {
    private static final int PLAIN = 0xFFFFFF;
    private static final float TABLE = 6f / 16;
    /** Two bowls on each side: how far they are from the middle, and from each other. */
    private static final float EDGE = 5.9f / 16;
    private static final float APART = 2.4f / 16;

    public FeastRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public void render(FeastEntity table, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        table.feast().ifPresent(feast -> {
            int color = feast.meal().dish().color();
            pose.pushPose();
            pose.translate(0, TABLE, 0);
            MortarRenderer.draw(CuisineClient.TUREEN, PLAIN, pose, buffers, light, overlay);
            MortarRenderer.draw(CuisineClient.TUREEN_CONTENT, color, pose, buffers, light, overlay);
            KitchenLight.feast(table.getBlockPos(), 0.24f, color, feast.meal().quality() == Quality.HEAVENLY, table.getLevel().getGameTime() % 100_000 + partialTick, pose, buffers);
            for (int i = 0; i < Math.min(feast.servings(), CookingSettings.FEAST); i++) {
                float side = i % 4 * Mth.HALF_PI;
                float along = i < 4 ? APART : -APART;
                pose.pushPose();
                pose.translate(Mth.cos(side) * EDGE - Mth.sin(side) * along, 0, Mth.sin(side) * EDGE + Mth.cos(side) * along);
                MortarRenderer.draw(CuisineClient.BOWL, PLAIN, pose, buffers, light, overlay);
                MortarRenderer.draw(CuisineClient.BOWL_CONTENT, color, pose, buffers, light, overlay);
                pose.popPose();
            }
            pose.popPose();
        });
    }
}
