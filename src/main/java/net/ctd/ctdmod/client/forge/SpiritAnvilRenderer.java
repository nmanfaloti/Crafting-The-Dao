package net.ctd.ctdmod.client.forge;

import java.util.List;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.client.forge.weapon.ForgeScene;
import net.ctd.ctdmod.client.mesh.Meshes;
import net.ctd.ctdmod.forge.ForgingGame.Stage;
import net.ctd.ctdmod.forge.Forge;
import net.ctd.ctdmod.forge.ForgeStationBlock;
import net.ctd.ctdmod.forge.ForgeStationEntity;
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
 * For the three stations: what lies on the anvil or turns over the fire and the water, and the hammer that the Qi of the smith
 * holds while the piece is shaped. {@link ForgeScene} draws the light and the weapon.
 */
public class SpiritAnvilRenderer implements BlockEntityRenderer<ForgeStationEntity> {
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
    public void render(ForgeStationEntity anvil, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        Stage stage = anvil.stage();
        if (stage != null) {
            ForgeScene.watch(anvil);
        }
        float time = anvil.getLevel().getGameTime() % 24000 + partialTick;
        float since = anvil.sinceStruck(partialTick);
        pose.pushPose();
        pose.translate(0.5, 0, 0.5);
        ForgeScene.burn(anvil, partialTick, pose);
        pose.mulPose(Axis.YP.rotationDegrees(-anvil.getBlockState().getValue(ForgeStationBlock.FACING).toYRot()));
        if (stage == null || stage == Stage.MELTING) {
            materials(anvil, stage != null || !anvil.getBlockState().is(Forge.SPIRIT_ANVIL.get()), time, pose, buffers, light);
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

    /** Lying side by side on the anvil, or turning over the rest until they are melted. */
    private static void materials(ForgeStationEntity anvil, boolean floating, float time, PoseStack pose, MultiBufferSource buffers, int light) {
        List<ItemStack> stacks = anvil.contents();
        for (int i = anvil.stage() == Stage.MELTING ? ForgeScene.melted(anvil) : 0; i < stacks.size(); i++) {
            pose.pushPose();
            if (floating) {
                float far = anvil.stage() == Stage.MELTING ? 0.8f : stacks.size() > 1 ? 0.3f : 0;
                float angle = time * 0.06f + i * Mth.TWO_PI / stacks.size();
                pose.translate(far * Mth.cos(angle), ForgeScene.top(anvil) + (far > 0.5f ? 0.55f : 0.3f) + 0.06f * Mth.sin(time * 0.1f + i * 2), far * Mth.sin(angle));
                pose.mulPose(Axis.YP.rotation(time * 0.08f + i));
            } else {
                pose.translate((i - (stacks.size() - 1) / 2f) * 0.8f / Math.max(3, stacks.size()), ForgeScene.TOP + 0.02f + 0.004f * i, 0);
                pose.mulPose(Axis.XP.rotationDegrees(90));
                pose.mulPose(Axis.ZP.rotationDegrees(25 * (i % 3 - 1)));
            }
            pose.scale(0.36f, 0.36f, 0.36f);
            Minecraft.getInstance().getItemRenderer().renderStatic(stacks.get(i), ItemDisplayContext.FIXED,
                    floating ? LightTexture.FULL_BRIGHT : light, OverlayTexture.NO_OVERLAY, pose, buffers, anvil.getLevel(), i);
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
    public AABB getRenderBoundingBox(ForgeStationEntity anvil) {
        return new AABB(anvil.getBlockPos()).inflate(1.5);
    }
}
