package net.ctd.ctdmod.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.block.decor.CultBannerBlock;
import net.ctd.ctdmod.block.decor.CultBannerBlock.Mount;
import net.ctd.ctdmod.block.decor.CultBannerBlock.Size;
import net.ctd.ctdmod.block.decor.CultBannerEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.client.model.data.ModelData;

/** The cloth of the banners of the cult: held by its bar, it swings more and more towards its torn end. Its folds are in the texture. */
public class CultBannerRenderer implements BlockEntityRenderer<CultBannerEntity> {
    private static final RenderType[] CLOTH = new RenderType[Size.values().length];
    private static final int COLUMNS = 4;
    /** Height of a row of the cloth, in sixteenths of a block. */
    private static final int ROW = 16;
    private static final int WAVE_TICKS = 90;
    /** Of the lower end, in sixteenths of a block. */
    private static final float SWING = 7;
    private static final float FOLD_SHADE = .2f;
    /** A banner is made to be seen from the other end of the fortress. */
    private static final int VIEW_DISTANCE = 256;

    static {
        for (Size size : Size.values()) {
            CLOTH[size.ordinal()] = RenderType.entityCutoutNoCull(
                    ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "textures/entity/cult_banner_" + size.getSerializedName() + ".png"));
        }
    }

    public CultBannerRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public void render(CultBannerEntity banner, float partialTick, PoseStack poseStack, MultiBufferSource buffers, int packedLight, int packedOverlay) {
        BlockState state = banner.getBlockState();
        Size size = state.getValue(CultBannerBlock.SIZE);
        boolean mast = state.getValue(CultBannerBlock.MOUNT) == Mount.MAST;
        int top = mast ? size.onMast : 8;
        var level = banner.getLevel();
        var pos = banner.getBlockPos().mutable();
        if (mast) {
            var dispatcher = Minecraft.getInstance().getBlockRenderer();
            int light = LevelRenderer.getLightColor(level, pos.above(top / 16));
            dispatcher.getModelRenderer().renderModel(poseStack.last(), buffers.getBuffer(Sheets.cutoutBlockSheet()), state,
                    dispatcher.getBlockModel(state), 1, 1, 1, light, packedOverlay, ModelData.EMPTY, null);
        }
        poseStack.pushPose();
        poseStack.translate(.5f, 0, .5f);
        poseStack.mulPose(Axis.YP.rotationDegrees(-state.getValue(CultBannerBlock.FACING).toYRot()));
        poseStack.scale(1 / 16f, 1 / 16f, 1 / 16f);
        VertexConsumer buffer = buffers.getBuffer(CLOTH[size.ordinal()]);
        // Shifted by the position, so that the banners do not all move together
        int shift = Math.floorMod(pos.hashCode(), WAVE_TICKS);
        float time = ((level.getGameTime() + shift) % WAVE_TICKS + partialTick) / WAVE_TICKS;
        float depth = mast ? 3 : -4;
        int rows = size.height / ROW;
        int light = lightAt(banner, top);
        for (int row = 0; row < rows; row++) {
            int next = lightAt(banner, top - (row + 1) * ROW);
            for (int column = 0; column < COLUMNS; column++) {
                point(buffer, poseStack.last(), size, column, row, rows, top, depth, time, light);
                point(buffer, poseStack.last(), size, column, row + 1, rows, top, depth, time, next);
                point(buffer, poseStack.last(), size, column + 1, row + 1, rows, top, depth, time, next);
                point(buffer, poseStack.last(), size, column + 1, row, rows, top, depth, time, light);
            }
            light = next;
        }
        poseStack.popPose();
    }

    private static int lightAt(CultBannerEntity banner, int height) {
        return LevelRenderer.getLightColor(banner.getLevel(), banner.getBlockPos().above(Math.floorDiv(height, 16)));
    }

    private static void point(VertexConsumer buffer, PoseStack.Pose pose, Size size, int column, int row, int rows, int top, float depth, float time, int light) {
        float across = (float) column / COLUMNS;
        float down = (float) row / rows;
        float angle = Mth.TWO_PI * (time - down * .8f - across * .35f);
        // Only forwards: behind it, there may be a wall
        float swing = SWING * down * (1 + Mth.sin(angle)) / 2;
        float shade = 1 - FOLD_SHADE * down * (1 + Mth.cos(angle)) / 2;
        buffer.addVertex(pose, (across - .5f) * size.width, top - down * size.height, depth + swing)
                .setColor(shade, shade, shade, 1)
                .setUv(across, down)
                .setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(light)
                .setNormal(0, 1, 0);
    }

    @Override
    public AABB getRenderBoundingBox(CultBannerEntity banner) {
        Size size = banner.getBlockState().getValue(CultBannerBlock.SIZE);
        AABB block = new AABB(banner.getBlockPos()).inflate(size.width / 32., 0, size.width / 32.);
        return banner.getBlockState().getValue(CultBannerBlock.MOUNT) == Mount.MAST
                ? block.expandTowards(0, size.onMast / 16. + 1, 0) : block.expandTowards(0, -size.height / 16., 0);
    }

    @Override
    public int getViewDistance() {
        return VIEW_DISTANCE;
    }
}
