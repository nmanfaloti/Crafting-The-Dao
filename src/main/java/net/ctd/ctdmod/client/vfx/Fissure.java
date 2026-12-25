package net.ctd.ctdmod.client.vfx;

import java.util.ArrayList;
import java.util.List;

import org.joml.Matrix4f;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.math.Axis;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Ground broken by deep cracks with magma at the bottom, and clods of it thrown up. It lies on the top of the blocks,
 * whatever their height; the depth is only an illusion made by the {@code fissure} shader, and no block changes.
 */
public final class Fissure {
    /** Ground higher or lower than this from the centre is left whole, in blocks. */
    private static final int CLIMB = 3;
    /** Above the blocks, so as not to flicker with them. */
    private static final float LIFT = 0.008f;
    private static final int PACK = 4;
    /** Precision of the radius given to the shader. */
    private static final int RADIUS_STEPS = 8;
    private static final float CLODS_PER_BLOCK = 2.6f;

    /** The top of a block, or of what is left of it. */
    private record Tile(BlockPos block, double height) {
    }

    private static final class Type extends RenderType {
        private static final RenderType FISSURE = create("ctdmod_fissure", DefaultVertexFormat.POSITION_COLOR_TEX_LIGHTMAP,
                VertexFormat.Mode.QUADS, 1536, false, false, CompositeState.builder()
                        .setShaderState(new ShaderStateShard(CTDShaders::fissure))
                        .setTextureState(new TextureStateShard(Aura.NOISE, true, false))
                        .setTransparencyState(new TransparencyStateShard("ctdmod_fissure", () -> {
                            RenderSystem.enableBlend();
                            RenderSystem.blendFunc(GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);
                        }, () -> {
                            RenderSystem.disableBlend();
                            RenderSystem.defaultBlendFunc();
                        }))
                        .setLightmapState(LIGHTMAP)
                        .setLayeringState(VIEW_OFFSET_Z_LAYERING)
                        .setCullState(NO_CULL)
                        .setWriteMaskState(COLOR_WRITE)
                        .createCompositeState(false));

        private Type() {
            super("", DefaultVertexFormat.POSITION_COLOR_TEX_LIGHTMAP, VertexFormat.Mode.QUADS, 0, false, false, () -> { }, () -> { });
        }
    }

    private final Vec3 centre;
    private final float radius;
    private final int seed;
    private final List<Tile> tiles = new ArrayList<>();

    public Fissure(Level level, Vec3 centre, float radius, int seed) {
        this.centre = centre;
        this.radius = Math.max(1, Math.round(radius * RADIUS_STEPS)) / (float) RADIUS_STEPS;
        this.seed = seed & 0xFF;
        for (BlockPos column : BlockPos.betweenClosed(BlockPos.containing(centre.add(-radius, 0, -radius)), BlockPos.containing(centre.add(radius, 0, radius)))) {
            surface(level, column.immutable());
        }
    }

    private void surface(Level level, BlockPos column) {
        for (int dy = CLIMB; dy >= -CLIMB; dy--) {
            BlockPos pos = column.above(dy);
            VoxelShape shape = level.getBlockState(pos).getCollisionShape(level, pos);
            if (!shape.isEmpty()) {
                if (dy < CLIMB) {
                    tiles.add(new Tile(pos, pos.getY() + shape.max(Direction.Axis.Y)));
                }
                return;
            }
        }
    }

    /**
     * @param pose  at the centre
     * @param solid for the clods
     * @param late  for the cracks, drawn over the solid world
     * @param rgb   the light of the magma: black for cracks without any
     * @param open  0 (whole ground) to 1
     */
    public void render(PoseStack pose, MultiBufferSource solid, MultiBufferSource late, Level level, int rgb, float open) {
        Matrix4f place = pose.last().pose();
        VertexConsumer out = late.getBuffer(Type.FISSURE);
        int color = Math.clamp(Math.round(open * 255), 0, 255) << 24 | rgb & 0xFFFFFF;
        for (Tile tile : tiles) {
            int light = LevelRenderer.getLightColor(level, tile.block().above());
            float x = (float) (tile.block().getX() - centre.x);
            float y = (float) (tile.height() - centre.y) + LIFT;
            float z = (float) (tile.block().getZ() - centre.z);
            corner(out, place, x, y, z, color, light);
            corner(out, place, x, y, z + 1, color, light);
            corner(out, place, x + 1, y, z + 1, color, light);
            corner(out, place, x + 1, y, z, color, light);
        }
        clods(pose, solid, level, open);
    }

    private void corner(VertexConsumer out, Matrix4f place, float x, float y, float z, int color, int light) {
        out.addVertex(place, x, y, z).setColor(color).setUv(Math.round(radius * RADIUS_STEPS) * PACK + 2 + x / radius, seed * PACK + 2 + z / radius).setLight(light);
    }

    /** Pieces of the ground itself, tipped up by what pushes from below. */
    private void clods(PoseStack pose, MultiBufferSource solid, Level level, float open) {
        if (tiles.isEmpty()) {
            return;
        }
        RandomSource random = RandomSource.create(seed * 7919L);
        for (int i = 0; i < Math.round(radius * CLODS_PER_BLOCK); i++) {
            Tile tile = tiles.get(random.nextInt(tiles.size()));
            double x = tile.block().getX() + random.nextDouble() - centre.x;
            double z = tile.block().getZ() + random.nextDouble() - centre.z;
            float far = (float) Math.sqrt(x * x + z * z) / radius;
            float size = Mth.lerp(random.nextFloat(), 0.16f, 0.38f) * (1.1f - 0.5f * far);
            float turn = random.nextFloat() * 360;
            float tilt = 18 + 32 * random.nextFloat();
            float up = Mth.clamp((open * 1.35f - far) / 0.3f, 0, 1);              // as the cracks reach it
            BlockState state = level.getBlockState(tile.block());
            if (far > 0.9f || far < 0.2f || up <= 0 || state.getRenderShape() != RenderShape.MODEL) {
                continue;
            }
            pose.pushPose();
            pose.translate(x, tile.height() - centre.y - size * (1 - 0.72f * up), z);
            pose.mulPose(Axis.YP.rotationDegrees(turn));
            pose.mulPose(Axis.XP.rotationDegrees(tilt * up));
            pose.scale(size, size, size);
            pose.translate(-0.5, 0, -0.5);
            clod(pose, solid, level, tile.block(), state);
            pose.popPose();
        }
    }

    /** A piece of the ground, a whole block for the pose. */
    public static void clod(PoseStack pose, MultiBufferSource solid, Level level, BlockPos pos, BlockState state) {
        Minecraft minecraft = Minecraft.getInstance();
        int tint = minecraft.getBlockColors().getColor(state, level, pos, 0);
        minecraft.getBlockRenderer().getModelRenderer().renderModel(pose.last(), solid.getBuffer(Sheets.cutoutBlockSheet()), state,
                minecraft.getBlockRenderer().getBlockModel(state), (tint >> 16 & 0xFF) / 255f, (tint >> 8 & 0xFF) / 255f, (tint & 0xFF) / 255f,
                LevelRenderer.getLightColor(level, pos.above()), OverlayTexture.NO_OVERLAY);
    }
}
