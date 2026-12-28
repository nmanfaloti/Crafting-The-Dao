package net.ctd.ctdmod.client.cuisine;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.List;
import net.ctd.ctdmod.client.remedy.MortarRenderer;
import net.ctd.ctdmod.cuisine.CookingPotEntity;
import net.ctd.ctdmod.cuisine.CookingSettings;
import net.ctd.ctdmod.cuisine.Dish;
import net.ctd.ctdmod.cuisine.Doneness;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/** The broth, which takes the colour of the dish, and what floats on it and goes round. */
public class CookingPotRenderer implements BlockEntityRenderer<CookingPotEntity> {
    private static final int WATER = 0x3F76E4;
    private static final int BURNT = 0x2A1C14;
    private static final float SIZE = 0.34f;
    private static final float AROUND = 0.19f;
    /** How deep the broth is when only one bowl is left, in blocks. */
    private static final float LOWEST = 4f / 16;

    public CookingPotRenderer(BlockEntityRendererProvider.Context context) {
    }

    private static int color(CookingPotEntity pot) {
        Dish dish = pot.dish().orElse(null);
        if (dish == null) {
            return WATER;
        }
        if (pot.doneness() == Doneness.BURNT) {
            return BURNT;
        }
        float late = Mth.clamp((pot.progress() * CookingSettings.PERFECT - CookingSettings.LATE) / (CookingSettings.BURNT - CookingSettings.LATE), 0, 1);
        int cooked = FastColor.ARGB32.lerp(Mth.clamp(pot.progress(), 0, 1), FastColor.ARGB32.opaque(WATER), FastColor.ARGB32.opaque(dish.color()));
        return FastColor.ARGB32.lerp(late * 0.7f, cooked, FastColor.ARGB32.opaque(BURNT)) & 0xFFFFFF;
    }

    @Override
    public void render(CookingPotEntity pot, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        if (!pot.hasWater()) {
            return;
        }
        float taken = pot.bowls() == 0 ? 0 : 1 - (float) pot.bowls() / CookingSettings.BOWLS;
        float top = CookingPotEntity.SURFACE - taken * LOWEST;
        pose.pushPose();
        pose.translate(0, top, 0);
        MortarRenderer.draw(CuisineClient.BROTH, color(pot), pose, buffers, light, overlay);
        pose.popPose();
        if (pot.doneness() != Doneness.BURNT) {
            floating(pot, top, pot.getLevel().getGameTime() % 100_000 + partialTick, pose, buffers, light, overlay);
        }
    }

    private static void floating(CookingPotEntity pot, float top, float time, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        List<ItemStack> inside = pot.inside();
        float turn = pot.isHot() ? time * 1.2f : 0;
        // They melt into the broth
        float size = SIZE * (1 - 0.35f * Mth.clamp(pot.progress(), 0, 1));
        for (int i = 0; i < inside.size(); i++) {
            pose.pushPose();
            pose.translate(0.5, top + 0.02f + (pot.isHot() ? 0.012f * Mth.sin(time * 0.15f + i * 2) : 0) + i * 0.004f, 0.5);
            pose.mulPose(Axis.YP.rotationDegrees(turn + i * 360f / inside.size()));
            pose.translate(inside.size() == 1 ? 0 : AROUND, 0, 0);
            pose.mulPose(Axis.YP.rotationDegrees(i * 70));
            pose.mulPose(Axis.XP.rotationDegrees(78));
            pose.scale(size, size, size);
            Minecraft.getInstance().getItemRenderer().renderStatic(inside.get(i), ItemDisplayContext.FIXED, light, overlay, pose, buffers, pot.getLevel(), i);
            pose.popPose();
        }
    }
}
