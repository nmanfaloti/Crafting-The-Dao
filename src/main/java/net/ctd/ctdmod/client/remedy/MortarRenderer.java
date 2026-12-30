package net.ctd.ctdmod.client.remedy;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.core.definition.CTDRemedies;
import net.ctd.ctdmod.remedy.MortarEntity;
import net.ctd.ctdmod.remedy.Remedy;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.neoforged.neoforge.client.model.data.ModelData;

/** What is in the mortar, and its pestle: it leans on the edge, and turns when someone grinds. */
public class MortarRenderer implements BlockEntityRenderer<MortarEntity> {
    static final ModelResourceLocation PESTLE = model("pestle");
    static final ModelResourceLocation POWDER = model("powder");
    /** Ticks of one turn. */
    private static final float TURN = 8;
    private static final float FLOOR = 3.2f / 16;

    public MortarRenderer(BlockEntityRendererProvider.Context context) {
    }

    private static ModelResourceLocation model(String name) {
        return ModelResourceLocation.standalone(ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "remedy/" + name));
    }

    /** A model of its own, in this colour. */
    public static void draw(ModelResourceLocation model, int color, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        Minecraft game = Minecraft.getInstance();
        game.getBlockRenderer().getModelRenderer().renderModel(pose.last(), buffers.getBuffer(RenderType.entityCutout(TextureAtlas.LOCATION_BLOCKS)), null,
                game.getModelManager().getModel(model), (color >> 16 & 0xFF) / 255f, (color >> 8 & 0xFF) / 255f, (color & 0xFF) / 255f, light, overlay, ModelData.EMPTY, null);
    }

    @Override
    public void render(MortarEntity mortar, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        float ground = mortar.ground();
        mortar.remedy().ifPresent(remedy -> content(remedy, ground, mortar, pose, buffers, light, overlay));

        float since = mortar.getLevel().getGameTime() - mortar.lastGrind() + partialTick;
        float turn = mortar.lastGrind() > 0 && since >= 0 && since < TURN ? since / TURN : 0;
        // Up then down while it goes round
        float press = Mth.sin(turn * Mth.PI);
        pose.pushPose();
        pose.translate(0.5, FLOOR + 0.05f * press, 0.5);
        pose.mulPose(Axis.YP.rotationDegrees(40 + 360 * turn));
        pose.translate(0.1 - 0.05 * press, 0, 0);
        pose.mulPose(Axis.ZP.rotationDegrees(-24 + 10 * press));
        draw(PESTLE, 0xFFFFFF, pose, buffers, light, overlay);
        pose.popPose();
    }

    /** The herb goes as the powder comes. */
    private static void content(Remedy remedy, float ground, MortarEntity mortar, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        if (ground > 0) {
            pose.pushPose();
            pose.translate(0, (ground - 1) * 0.04f, 0);
            draw(POWDER, remedy.kind().color(), pose, buffers, light, overlay);
            pose.popPose();
        }
        if (ground < 1) {
            float size = 0.42f * (1 - 0.6f * ground);
            pose.pushPose();
            pose.translate(0.47, FLOOR + 0.07f, 0.5);
            pose.mulPose(Axis.XP.rotationDegrees(80));
            pose.scale(size, size, size);
            Minecraft.getInstance().getItemRenderer().renderStatic(CTDRemedies.DRIED_HERB.get().of(remedy, 1), ItemDisplayContext.FIXED, light, overlay, pose, buffers, mortar.getLevel(), 0);
            pose.popPose();
        }
    }
}
