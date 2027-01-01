package net.ctd.ctdmod.client.render;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.joml.Matrix4f;
import org.joml.Vector3f;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexBuffer;
import com.mojang.blaze3d.vertex.VertexFormat;

import net.ctd.ctdmod.block.living.LivingBuildEntity;
import net.ctd.ctdmod.block.living.LivingBuildEntity.Motion;
import net.ctd.ctdmod.block.living.LivingBuildEntity.Part;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.ColorResolver;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.lighting.LevelLightEngine;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.model.data.ModelData;

/** Draws the parts of a living build. Each is made once, like a piece of terrain, then only its matrix changes. */
public final class LivingBuildRenderer {
    private static final int VIEW_DISTANCE = 384;
    /** The light of the world is taken again after this many ticks. */
    private static final int REFRESH = 6000;
    /** The first drawing is often made before the light of the last chunks has come. */
    private static final int FIRST_REFRESH = 100;
    /** While a part of it is out of the loaded chunks. */
    private static final int FAR_REFRESH = 1200;

    private LivingBuildRenderer() {
    }

    /**
     * Not a renderer of block entities: the game never prepares the sections that rock hides on every side, and the block is hidden in the build.
     */
    public static void render(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_BLOCK_ENTITIES) {
            return;
        }
        var level = Minecraft.getInstance().level;
        Vec3 camera = event.getCamera().getPosition();
        for (LivingBuildEntity build : LivingBuildEntity.shown()) {
            if (build.getLevel() == level && !build.isRemoved() && build.bounds().distanceToSqr(camera) < VIEW_DISTANCE * VIEW_DISTANCE
                    && event.getFrustum().isVisible(build.bounds())) {
                draw(build, event.getPartialTick().getGameTimeDeltaPartialTick(false), camera, event.getModelViewMatrix(), event.getProjectionMatrix());
            }
        }
    }

    private record Drawing(List<VertexBuffer> buffers, long until) implements AutoCloseable {
        @Override
        public void close() {
            RenderSystem.recordRenderCall(() -> buffers.forEach(buffer -> {
                if (buffer != null) {
                    buffer.close();
                }
            }));
        }
    }

    private static void draw(LivingBuildEntity build, float partialTick, Vec3 camera, Matrix4f view, Matrix4f projection) {
        long time = build.getLevel().getGameTime();
        Drawing made = (Drawing) build.drawing();
        if (made == null || time > made.until()) {
            made = new Drawing(bakeAll(build), time + (made == null ? FIRST_REFRESH : loaded(build) ? REFRESH : FAR_REFRESH));
            build.setDrawing(made);
        }
        List<Part> parts = build.parts();
        Vector3f corner = Vec3.atLowerCornerOf(build.getBlockPos()).subtract(camera).toVector3f();
        RenderType type = RenderType.cutoutMipped();
        type.setupRenderState();
        var shader = RenderSystem.getShader();
        var offset = shader.CHUNK_OFFSET;
        // The shader measures the fog from here
        if (offset != null) {
            offset.set(corner.x, corner.y, corner.z);
        }
        for (int i = 0; i < parts.size(); i++) {
            VertexBuffer buffer = made.buffers().get(i);
            if (buffer != null) {
                buffer.bind();
                buffer.drawWithShader(new Matrix4f(view).mul(move(parts.get(i), corner, time, partialTick)),
                        projection, shader);
            }
        }
        VertexBuffer.unbind();
        if (offset != null) {
            offset.set(0f, 0f, 0f);
        }
        type.clearRenderState();
    }

    private static Matrix4f move(Part part, Vector3f corner, long time, float partialTick) {
        float amount = part.phase(time, partialTick) * part.strength();
        Vector3f pivot = new Vector3f(corner).add(part.pivot());
        Vector3f axis = part.axis();
        Matrix4f matrix = new Matrix4f().translate(pivot);
        if (part.motion() == Motion.SWAY) {
            matrix.rotate(amount, axis);
        } else if (part.motion() == Motion.SNAP) {
            matrix.translate(axis.x * amount, axis.y * amount, axis.z * amount);
        } else if (part.motion() == Motion.BEAT) {
            matrix.scale(1 + amount);
        } else {
            // Larger across the axis, the same along it
            matrix.mul(new Matrix4f(
                    1 + amount * (1 - axis.x * axis.x), -amount * axis.x * axis.y, -amount * axis.x * axis.z, 0,
                    -amount * axis.x * axis.y, 1 + amount * (1 - axis.y * axis.y), -amount * axis.y * axis.z, 0,
                    -amount * axis.x * axis.z, -amount * axis.y * axis.z, 1 + amount * (1 - axis.z * axis.z), 0,
                    0, 0, 0, 1));
        }
        return matrix.translate(-pivot.x, -pivot.y, -pivot.z);
    }

    private static boolean loaded(LivingBuildEntity build) {
        var box = build.bounds();
        return build.getLevel().hasChunksAt(BlockPos.containing(box.minX, box.minY, box.minZ), BlockPos.containing(box.maxX, box.maxY, box.maxZ));
    }

    /** With a {@code null} for each empty part. */
    private static List<VertexBuffer> bakeAll(LivingBuildEntity build) {
        List<VertexBuffer> made = new ArrayList<>();
        for (Part part : build.parts()) {
            made.add(bake(build, part));
        }
        return made;
    }

    private static VertexBuffer bake(LivingBuildEntity build, Part part) {
        BlockPos origin = build.getBlockPos();
        Map<BlockPos, BlockState> blocks = new HashMap<>();
        for (int i = 0; i < part.places().length; i++) {
            blocks.put(part.places()[i].offset(origin), part.states()[i]);
        }
        var around = new Around(build.getLevel(), blocks);
        var dispatcher = Minecraft.getInstance().getBlockRenderer();
        RenderType type = RenderType.cutoutMipped();
        RandomSource random = RandomSource.create();
        PoseStack pose = new PoseStack();
        try (ByteBufferBuilder memory = new ByteBufferBuilder(type.bufferSize())) {
            BufferBuilder builder = new BufferBuilder(memory, VertexFormat.Mode.QUADS, DefaultVertexFormat.BLOCK);
            blocks.forEach((pos, state) -> {
                pose.pushPose();
                pose.translate(pos.getX() - origin.getX(), pos.getY() - origin.getY(), pos.getZ() - origin.getZ());
                dispatcher.getModelRenderer().tesselateBlock(around, dispatcher.getBlockModel(state), state, pos, pose, builder, true,
                        random, state.getSeed(pos), OverlayTexture.NO_OVERLAY, ModelData.EMPTY, null);
                pose.popPose();
            });
            MeshData mesh = builder.build();
            if (mesh == null) {
                return null;
            }
            VertexBuffer buffer = new VertexBuffer(VertexBuffer.Usage.STATIC);
            buffer.bind();
            buffer.upload(mesh);
            VertexBuffer.unbind();
            return buffer;
        }
    }

    /** The world with the blocks of a part in it. */
    private record Around(Level level, Map<BlockPos, BlockState> blocks) implements BlockAndTintGetter {
        @Override
        public BlockState getBlockState(BlockPos pos) {
            BlockState state = blocks.get(pos);
            return state != null ? state : level.getBlockState(pos);
        }

        @Override
        public FluidState getFluidState(BlockPos pos) {
            return getBlockState(pos).getFluidState();
        }

        @Override
        public BlockEntity getBlockEntity(BlockPos pos) {
            return null;
        }

        @Override
        public float getShade(Direction direction, boolean shade) {
            return level.getShade(direction, shade);
        }

        @Override
        public LevelLightEngine getLightEngine() {
            return level.getLightEngine();
        }

        @Override
        public int getBlockTint(BlockPos pos, ColorResolver resolver) {
            return level.getBlockTint(pos, resolver);
        }

        @Override
        public int getHeight() {
            return level.getHeight();
        }

        @Override
        public int getMinBuildHeight() {
            return level.getMinBuildHeight();
        }
    }
}
