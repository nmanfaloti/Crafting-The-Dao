package net.ctd.ctdmod.client.forge;

import java.util.List;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.client.forge.weapon.ForgeScene;
import net.ctd.ctdmod.client.mesh.Meshes;
import net.ctd.ctdmod.forge.ForgingGame.Stage;
import net.ctd.ctdmod.forge.SpiritAnvilBlock;
import net.ctd.ctdmod.forge.SpiritAnvilEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;

/**
 * The materials lying on the anvil or floating around the fire, and the hammer that the Qi of the smith holds while the
 * piece is shaped. {@link ForgeScene} draws the light and the weapon.
 */
public class SpiritAnvilRenderer implements BlockEntityRenderer<SpiritAnvilEntity> {
    static final ResourceLocation HAMMER = ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "forge/hammer");
    /** Ticks between the strike and the moment the hammer hits the metal. */
    static final int FALL = 3;
    static final int HOT = 0xFF7A1E;
    static final int MAD = 0x3FA8FF;
    /** Height of the hand that would hold the hammer when it hits. */
    private static final float HAND = 19 / 16f;
    /** The handle points to the right of the anvil and a little to the front, in radians. */
    private static final float ASIDE = 0.44f;
    private static final float REST = 42;
    private static final float RAISED = 66;

    public SpiritAnvilRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public void render(SpiritAnvilEntity anvil, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        Stage stage = anvil.stage();
        if (stage != null) {
            ForgeScene.watch(anvil);
        }
        float time = anvil.getLevel().getGameTime() % 24000 + partialTick;
        float since = anvil.sinceStruck(partialTick);
        pose.pushPose();
        pose.translate(0.5, 0, 0.5);
        ForgeScene.burn(anvil, partialTick, pose);
        pose.mulPose(Axis.YP.rotationDegrees(-anvil.getBlockState().getValue(SpiritAnvilBlock.FACING).toYRot()));
        if (stage == null || stage == Stage.MELTING) {
            materials(anvil, stage != null, time, pose, buffers, light);
        }
        if (stage == Stage.SHAPING) {
            pose.translate(ForgeScene.across(anvil.struckAlong(Mth.clamp(since, 0, 1))), 0, 0);
            pose.translate(Mth.cos(ASIDE), HAND, Mth.sin(ASIDE));
            pose.mulPose(Axis.YP.rotation(Mth.PI - ASIDE));
            pose.mulPose(Axis.ZP.rotationDegrees(90 + lift(since, time)));
            pose.translate(0, -HAND, 0);
            Meshes.render(HAMMER, false, pose, buffers, light, OverlayTexture.NO_OVERLAY);
        }
        pose.popPose();
    }

    /** Lying side by side on the anvil, or turning around the fire until they are melted. */
    private static void materials(SpiritAnvilEntity anvil, boolean melting, float time, PoseStack pose, MultiBufferSource buffers, int light) {
        List<ItemStack> stacks = anvil.contents();
        for (int i = melting ? ForgeScene.melted(anvil) : 0; i < stacks.size(); i++) {
            pose.pushPose();
            if (melting) {
                float angle = time * 0.06f + i * Mth.TWO_PI / stacks.size();
                pose.translate(0.8f * Mth.cos(angle), ForgeScene.TOP + 0.62f + 0.1f * Mth.sin(time * 0.1f + i * 2), 0.8f * Mth.sin(angle));
                pose.mulPose(Axis.YP.rotation(time * 0.08f + i));
            } else {
                pose.translate((i - (stacks.size() - 1) / 2f) * 0.8f / Math.max(3, stacks.size()), ForgeScene.TOP + 0.02f + 0.004f * i, 0);
                pose.mulPose(Axis.XP.rotationDegrees(90));
                pose.mulPose(Axis.ZP.rotationDegrees(25 * (i % 3 - 1)));
            }
            pose.scale(0.36f, 0.36f, 0.36f);
            Minecraft.getInstance().getItemRenderer().renderStatic(stacks.get(i), ItemDisplayContext.FIXED,
                    melting ? LightTexture.FULL_BRIGHT : light, OverlayTexture.NO_OVERLAY, pose, buffers, anvil.getLevel(), i);
            pose.popPose();
        }
    }

    /** Angle of the hammer over the metal, in degrees. */
    private static float lift(float since, float time) {
        float rest = REST + 3 * Mth.sin(time * 0.12f);
        if (since < 1) {
            return Mth.lerp(since, REST, RAISED);
        }
        if (since < FALL) {
            float t = (since - 1) / (FALL - 1);
            return RAISED * (1 - t * t);
        }
        float t = Mth.clamp((since - FALL) / 7, 0, 1);
        return rest * t * t * (3 - 2 * t);
    }

    static int mix(float t, int from, int to) {
        return Mth.lerpInt(t, from >> 16 & 0xFF, to >> 16 & 0xFF) << 16 | Mth.lerpInt(t, from >> 8 & 0xFF, to >> 8 & 0xFF) << 8
                | Mth.lerpInt(t, from & 0xFF, to & 0xFF);
    }

    /** The hammer and the materials go out of the block. */
    @Override
    public AABB getRenderBoundingBox(SpiritAnvilEntity anvil) {
        return new AABB(anvil.getBlockPos()).inflate(1.5);
    }
}
