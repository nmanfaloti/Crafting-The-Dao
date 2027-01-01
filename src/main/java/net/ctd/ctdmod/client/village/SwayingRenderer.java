package net.ctd.ctdmod.client.village;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.village.murim.block.Swaying;
import net.ctd.ctdmod.village.murim.block.SwayingEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/** Lanterns and signs that swing, near the player. */
final class SwayingRenderer implements BlockEntityRenderer<SwayingEntity> {
    private static final int VIEW_DISTANCE = 40;
    /** Degrees, and radians per tick. */
    private static final float ANGLE = 5;
    private static final float SPEED = 0.07f;
    /** Asked for every image, by each thing that sways. */
    private static final Map<String, ModelResourceLocation> MODELS = new ConcurrentHashMap<>();

    SwayingRenderer(BlockEntityRendererProvider.Context context) {
    }

    static ModelResourceLocation model(String name) {
        return MODELS.computeIfAbsent(name, known -> ModelResourceLocation.standalone(ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "block/murim/" + known)));
    }

    @Override
    public void render(SwayingEntity entity, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        BlockState state = entity.getBlockState();
        if (!(state.getBlock() instanceof Swaying swaying) || swaying.swinging(state) == null) {
            return;
        }
        float strength = Wind.strength(entity, Minecraft.getInstance().gameRenderer.getMainCamera().getPosition(), partialTick);
        if (!entity.swinging()) {
            return;
        }
        pose.pushPose();
        pose.translate(0.5, 0, 0.5);
        pose.mulPose(Axis.YN.rotationDegrees(swaying.turn(state)));
        pose.translate(-0.5, 0, -0.5);
        if (swaying.still(state) != null) {
            draw(swaying.still(state), entity, swaying.turn(state), pose, buffers, light);
        }
        BlockPos pos = entity.getBlockPos();
        // The wind goes over the street: neighbours are nearly together
        float phase = (pos.getX() + pos.getZ()) * 0.6f + pos.getY();
        float time = (entity.getLevel().getGameTime() % 72000 + partialTick) * SPEED;
        pose.translate(0.5, swaying.pivot(), 0.5);
        pose.mulPose(Axis.XP.rotationDegrees(strength * ANGLE * (Mth.sin(time - phase) + 0.4f * Mth.sin(time * 2.3f + phase)) / 1.4f));
        pose.translate(-0.5, -swaying.pivot(), -0.5);
        draw(swaying.swinging(state), entity, swaying.turn(state), pose, buffers, light);
        pose.popPose();
    }

    private static void draw(String name, SwayingEntity entity, float turn, PoseStack pose, MultiBufferSource buffers, int light) {
        MovingModel.draw(Minecraft.getInstance().getModelManager().getModel(model(name)), entity.getBlockState(), turn, entity.getLevel(), pose.last(), buffers, light);
    }

    /** Ropes and lanterns go beyond their block. */
    @Override
    public AABB getRenderBoundingBox(SwayingEntity entity) {
        return new AABB(entity.getBlockPos()).inflate(1);
    }

    @Override
    public int getViewDistance() {
        return VIEW_DISTANCE;
    }
}
