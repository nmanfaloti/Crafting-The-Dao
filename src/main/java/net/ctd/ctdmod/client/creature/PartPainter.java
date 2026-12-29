package net.ctd.ctdmod.client.creature;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.List;
import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.client.insect.InsectPainter;
import net.ctd.ctdmod.client.season.beast.DragonPainter;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.model.data.ModelData;

/**
 * Draws a creature made of parts, the models of one folder. Everything here is in pixels of the model, from its middle on the
 * ground; its head is towards +z.
 */
public abstract class PartPainter {
    protected static final float PIXEL = 1 / 16f;

    protected final PoseStack pose;
    private final MultiBufferSource buffers;
    private final int light;
    private final int overlay;
    private final String folder;

    /** @param pose at the middle of the creature, on the ground, in blocks */
    protected PartPainter(String folder, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        this.folder = folder;
        this.pose = pose;
        this.buffers = buffers;
        this.light = light;
        this.overlay = overlay;
    }

    public static void registerModels(ModelEvent.RegisterAdditional event) {
        register(event, InsectPainter.FOLDER, InsectPainter.PARTS);
        register(event, BeastPainter.FOLDER, BeastPainter.PARTS);
        register(event, DragonPainter.FOLDER, DragonPainter.PARTS);
    }

    private static void register(ModelEvent.RegisterAdditional event, String folder, List<String> parts) {
        parts.forEach(part -> event.register(model(folder, part)));
    }

    private static ModelResourceLocation model(String folder, String part) {
        return ModelResourceLocation.standalone(ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, folder + "/" + part));
    }

    protected final void turnX(float degrees) {
        pose.mulPose(Axis.XP.rotationDegrees(degrees));
    }

    protected final void turnY(float degrees) {
        pose.mulPose(Axis.YP.rotationDegrees(degrees));
    }

    protected final void part(String part, float x, float y, float z) {
        pose.pushPose();
        pose.translate(x, y, z);
        pose.scale(16, 16, 16);
        Minecraft game = Minecraft.getInstance();
        game.getBlockRenderer().getModelRenderer().renderModel(pose.last(), buffers.getBuffer(RenderType.entityCutoutNoCull(TextureAtlas.LOCATION_BLOCKS)), null,
                game.getModelManager().getModel(model(folder, part)), 1, 1, 1, light, overlay, ModelData.EMPTY, null);
        pose.popPose();
    }
}
