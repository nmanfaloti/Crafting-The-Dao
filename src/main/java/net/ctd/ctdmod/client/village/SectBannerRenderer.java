package net.ctd.ctdmod.client.village;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import java.util.HashMap;
import java.util.Map;
import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.village.murim.block.SectBannerBlock;
import net.ctd.ctdmod.village.murim.block.SectBannerEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/** The cloth of a sect banner, which a slow wave goes down, and its mast. */
final class SectBannerRenderer implements BlockEntityRenderer<SectBannerEntity> {
    static final ModelResourceLocation SMALL_MAST = SwayingRenderer.model("banner_mast_small");
    static final ModelResourceLocation GREAT_MAST = SwayingRenderer.model("banner_mast_great");

    /** Seen from afar: it tells who holds the village. */
    private static final int VIEW_DISTANCE = 160;
    /** The cloth, in blocks, and the height it hangs from on a mast, as in tools/village/murim/blocks.py. */
    private static final Size SMALL = new Size(1, 3, 60 / 16f, 9, SMALL_MAST);
    private static final Size GREAT = new Size(2, 6, 116 / 16f, 16, GREAT_MAST);
    private static final float SPEED = 0.08f;
    /** How far the end of the cloth goes, in blocks for each block of height, and radians of the wave for each block. */
    private static final float SWING = 0.045f;
    private static final float WAVE = 1.1f;

    private final Map<String, RenderType> cloths = new HashMap<>();

    private record Size(float width, float height, float onMast, int strips, ModelResourceLocation mast) {
    }

    SectBannerRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public void render(SectBannerEntity entity, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        BlockState state = entity.getBlockState();
        if (!(state.getBlock() instanceof SectBannerBlock banner)) {
            return;
        }
        boolean mast = state.getValue(SectBannerBlock.MAST);
        Size size = state.getValue(SectBannerBlock.GREAT) ? GREAT : SMALL;
        pose.pushPose();
        pose.translate(0.5, 0, 0.5);
        // The front of the models is to the east
        float turn = state.getValue(SectBannerBlock.FACING).toYRot() + 90;
        pose.mulPose(Axis.YN.rotationDegrees(turn));
        if (mast) {
            pose.pushPose();
            pose.translate(-0.5, 0, -0.5);
            MovingModel.draw(Minecraft.getInstance().getModelManager().getModel(size.mast), state, turn, entity.getLevel(), pose.last(), buffers, light);
            pose.popPose();
        }
        BlockPos pos = entity.getBlockPos();
        float time = (entity.getLevel().getGameTime() % 72000 + partialTick) * SPEED + (pos.getX() + pos.getZ()) * 0.6f;
        String texture = banner.sect() + (size == GREAT ? "_great" : "");
        VertexConsumer cloth = buffers.getBuffer(cloths.computeIfAbsent(texture,
                name -> RenderType.entityCutoutNoCull(ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "textures/entity/sect_banner/" + name + ".png"))));
        cloth(cloth, pose.last(), size, mast ? 4.25f / 16 : -6.5f / 16, mast ? size.onMast : 1, time, light);
        pose.popPose();
    }

    private static void cloth(VertexConsumer buffer, PoseStack.Pose pose, Size size, float front, float top, float time, int light) {
        float half = size.width / 2;
        for (int i = 0; i < size.strips; i++) {
            float from = (float) i / size.strips;
            float to = (float) (i + 1) / size.strips;
            float a = from * size.height;
            float b = to * size.height;
            float outA = front + swing(a, time);
            float outB = front + swing(b, time);
            // Seen from the front, which is the east, the left is to the south
            vertex(buffer, pose, outA, top - a, half, 0, from, light);
            vertex(buffer, pose, outB, top - b, half, 0, to, light);
            vertex(buffer, pose, outB, top - b, -half, 1, to, light);
            vertex(buffer, pose, outA, top - a, -half, 1, from, light);
        }
    }

    /** Always outwards, so that the cloth does not go into the wall. */
    private static float swing(float depth, float time) {
        return depth * SWING * (1 + Mth.sin(time - depth * WAVE));
    }

    /** Lit from above whatever its side: the colours of a sect are the same everywhere. */
    private static void vertex(VertexConsumer buffer, PoseStack.Pose pose, float x, float y, float z, float u, float v, int light) {
        buffer.addVertex(pose, x, y, z).setColor(-1).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, 0, 1, 0);
    }

    @Override
    public AABB getRenderBoundingBox(SectBannerEntity entity) {
        Size size = entity.getBlockState().getValue(SectBannerBlock.GREAT) ? GREAT : SMALL;
        AABB box = new AABB(entity.getBlockPos()).inflate(size.width / 2, 0, size.width / 2);
        return entity.getBlockState().getValue(SectBannerBlock.MAST) ? box.expandTowards(0, size.onMast, 0) : box.expandTowards(0, -size.height, 0);
    }

    @Override
    public int getViewDistance() {
        return VIEW_DISTANCE;
    }
}
