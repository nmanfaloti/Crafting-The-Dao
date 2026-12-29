package net.ctd.ctdmod.client.cuisine;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.ctd.ctdmod.core.definition.CTDCuisine;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.AABB;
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
    private static final ResourceLocation FIRE = ResourceLocation.withDefaultNamespace("block/fire_0");
    private static final int WATER = 0x3F76E4;
    /** Of things that lead nowhere. */
    private static final int MURKY = 0x5E6A4A;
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
            return pot.inside().isEmpty() || Dish.isStart(pot.inside()) ? WATER : MURKY;
        }
        if (pot.doneness() == Doneness.BURNT) {
            return BURNT;
        }
        float late = Mth.clamp((pot.progress() * CookingSettings.PERFECT - CookingSettings.LATE) / (CookingSettings.BURNT - CookingSettings.LATE), 0, 1);
        int cooked = FastColor.ARGB32.lerp(Mth.clamp(pot.progress(), 0, 1), FastColor.ARGB32.opaque(WATER), FastColor.ARGB32.opaque(dish.color()));
        // It darkens each time it sticks
        return FastColor.ARGB32.lerp(Math.min(0.75f, late * 0.7f + 0.17f * pot.caught()), cooked, FastColor.ARGB32.opaque(BURNT)) & 0xFFFFFF;
    }

    /** Its steam goes higher than the block. */
    @Override
    public AABB getRenderBoundingBox(CookingPotEntity pot) {
        return new AABB(pot.getBlockPos()).inflate(0.8).expandTowards(0, 1.6, 0);
    }

    @Override
    public void render(CookingPotEntity pot, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        if (pot.isHot()) {
            flames(pot.heat(), pose, buffers);
        }
        float taken = pot.bowls() == 0 ? 0 : 1 - (float) pot.bowls() / CookingSettings.BOWLS;
        float top = CookingPotEntity.SURFACE - taken * LOWEST;
        KitchenLight.pot(pot, top, pot.dish().map(Dish::color).orElse(WATER), partialTick, pose, buffers);
        if (!pot.hasWater()) {
            return;
        }
        pose.pushPose();
        pose.translate(0, top, 0);
        MortarRenderer.draw(CuisineClient.BROTH, color(pot), pose, buffers, light, overlay);
        pose.popPose();
        ladle(pot, top, partialTick, pose, buffers, light, overlay);
        if (pot.doneness() != Doneness.BURNT) {
            floating(pot, top, pot.getLevel().getGameTime() % 100_000 + partialTick, pose, buffers, light, overlay);
        }
    }

    /** It goes round once, then is gone. */
    private static void ladle(CookingPotEntity pot, float top, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        float since = pot.getLevel().getGameTime() - pot.stirred() + partialTick;
        if (pot.stirred() == 0 || since < 0 || since >= CookingSettings.STIR) {
            return;
        }
        float part = since / CookingSettings.STIR;
        pose.pushPose();
        pose.translate(0.5, top + 0.42f + 0.25f * Mth.square(Math.max(0, 5 * part - 4)), 0.5);
        pose.mulPose(Axis.YP.rotationDegrees(-540 * part));
        pose.translate(0.16, 0, 0);
        // The bowl of the picture is at its lower left: straight up, then a little aslant
        pose.mulPose(Axis.ZP.rotationDegrees(45 - 18));
        Minecraft.getInstance().getItemRenderer().renderStatic(CTDCuisine.LADLE.get().getDefaultInstance(), ItemDisplayContext.NONE, light, overlay, pose, buffers, pot.getLevel(), 0);
        pose.popPose();
    }

    /** Tongues of fire that lick the sides of the pot, higher when the fire is strong. */
    private static void flames(float heat, PoseStack pose, MultiBufferSource buffers) {
        float high = 0.42f * (heat - 0.75f);
        if (high <= 0) {
            return;
        }
        TextureAtlasSprite fire = Minecraft.getInstance().getTextureAtlas(TextureAtlas.LOCATION_BLOCKS).apply(FIRE);
        VertexConsumer out = buffers.getBuffer(RenderType.entityCutoutNoCull(TextureAtlas.LOCATION_BLOCKS));
        for (int side = 0; side < 4; side++) {
            pose.pushPose();
            pose.translate(0.5, -0.3, 0.5);
            pose.mulPose(Axis.YP.rotationDegrees(90 * side));
            PoseStack.Pose at = pose.last();
            corner(out, at, -0.42f, 0, 0.36f, fire.getU0(), fire.getV1());
            corner(out, at, 0.42f, 0, 0.36f, fire.getU1(), fire.getV1());
            corner(out, at, 0.42f, 0.3f + high, 0.53f, fire.getU1(), fire.getV0());
            corner(out, at, -0.42f, 0.3f + high, 0.53f, fire.getU0(), fire.getV0());
            pose.popPose();
        }
    }

    private static void corner(VertexConsumer out, PoseStack.Pose at, float x, float y, float z, float u, float v) {
        out.addVertex(at, x, y, z).setColor(0xFFFFFFFF).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(at, 0, 1, 0);
    }

    private static void floating(CookingPotEntity pot, float top, float time, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        List<ItemStack> inside = pot.inside();
        // The ladle sends it all round
        float turn = pot.isHot() ? time * 1.2f : 0;
        float since = pot.getLevel().getGameTime() - pot.stirred();
        if (pot.stirred() > 0 && since < CookingSettings.STIR) {
            turn += 360 * Mth.sin((since + time % 1) / CookingSettings.STIR * Mth.HALF_PI);
        }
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
