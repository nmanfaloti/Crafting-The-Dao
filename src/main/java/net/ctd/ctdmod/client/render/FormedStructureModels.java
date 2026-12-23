package net.ctd.ctdmod.client.render;

import com.mojang.blaze3d.vertex.PoseStack;

import net.ctd.ctdmod.CTDMod;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.model.data.ModelData;

/**
 * The models of formed multiblock structures, drawn by their controller's renderer. Every model in
 * {@code assets/<namespace>/models/block/formed/} is loaded, so adding a structure needs no code.
 */
public final class FormedStructureModels {
    private static final String FOLDER = "models/block/formed";
    private static final String MODELS_PREFIX = "models/";
    private static final String JSON_SUFFIX = ".json";

    private FormedStructureModels() {
    }

    public static void register(ModelEvent.RegisterAdditional event) {
        Minecraft.getInstance().getResourceManager()
                .listResources(FOLDER, path -> path.getPath().endsWith(JSON_SUFFIX))
                .keySet()
                .forEach(file -> event.register(ModelResourceLocation.standalone(toModelId(file))));
        CTDMod.LOGGER.debug("Registered formed structure models from {}", FOLDER);
    }

    /** {@code ctdmod:models/block/formed/x.json} becomes {@code ctdmod:block/formed/x}. */
    private static ResourceLocation toModelId(ResourceLocation file) {
        String path = file.getPath();
        return file.withPath(path.substring(MODELS_PREFIX.length(), path.length() - JSON_SUFFIX.length()));
    }

    /**
     * Draws a formed model, enlarged by {@code scale} around the centre of the controller block
     * (block models are limited to 3 blocks across; bigger structures are modelled smaller).
     */
    public static void render(ResourceLocation model, float scale, PoseStack poseStack, MultiBufferSource buffers,
            int light, int overlay) {
        Minecraft minecraft = Minecraft.getInstance();
        BakedModel baked = minecraft.getModelManager().getModel(ModelResourceLocation.standalone(model));
        poseStack.pushPose();
        poseStack.translate(0.5, 0.5, 0.5);
        poseStack.scale(scale, scale, scale);
        poseStack.translate(-0.5, -0.5, -0.5);
        RenderType renderType = RenderType.cutout();
        minecraft.getBlockRenderer().getModelRenderer().renderModel(poseStack.last(), buffers.getBuffer(renderType),
                null, baked, 1f, 1f, 1f, light, overlay, ModelData.EMPTY, renderType);
        poseStack.popPose();
    }
}
