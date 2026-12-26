package net.ctd.ctdmod.client.render.formation.phantom;

import java.util.Collection;

import javax.annotation.Nullable;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexBuffer;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexSorting;

import net.ctd.ctdmod.client.multiblock.GhostBlocks;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.client.renderer.block.ModelBlockRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * All the blocks of a wall, see-through, given once to the graphics card while its owner places them. Without it, each
 * frame would prepare hundreds of blocks again.
 */
final class PhantomMesh implements AutoCloseable {
    /** Made again after that long, in ticks, as the light may have changed. */
    private static final int LIFETIME = 20;
    /** How far the camera goes before the faces are sorted again, in blocks. The game does the same for water. */
    private static final double SORT_DISTANCE = 1;
    private static final int FIRST_SIZE = 1 << 16;

    @Nullable
    private VertexBuffer buffer;
    @Nullable
    private MeshData.SortState faces;
    private BlockPos origin = BlockPos.ZERO;
    private Vec3 sortedFrom = Vec3.ZERO;
    private long madeAt;
    private boolean outdated = true;

    void markOutdated() {
        outdated = true;
    }

    void draw(Collection<PhantomCell> cells, Level level, Vec3 camera) {
        long time = level.getGameTime();
        if (outdated || time - madeAt >= LIFETIME) {
            close();
            make(cells, level, camera);
            madeAt = time;
            outdated = false;
        } else if (buffer != null && camera.distanceToSqr(sortedFrom) > SORT_DISTANCE * SORT_DISTANCE) {
            sort(camera);
        }
        if (buffer != null) {
            show(camera);
        }
    }

    private void make(Collection<PhantomCell> cells, Level level, Vec3 camera) {
        if (cells.isEmpty()) {
            return;
        }
        origin = cells.iterator().next().pos;
        PhantomView view = new PhantomView(level);
        PoseStack poseStack = new PoseStack();
        try (ByteBufferBuilder memory = new ByteBufferBuilder(FIRST_SIZE);
                ByteBufferBuilder sorting = new ByteBufferBuilder(FIRST_SIZE)) {
            BufferBuilder builder = new BufferBuilder(memory, VertexFormat.Mode.QUADS, DefaultVertexFormat.BLOCK);
            ModelBlockRenderer.enableCaching();
            for (PhantomCell cell : cells) {
                PhantomWallRenderer.draw(cell, GhostBlocks.ALPHA, view, Vec3.atLowerCornerOf(origin), poseStack,
                        builder);
            }
            ModelBlockRenderer.clearCache();
            MeshData data = builder.build();
            if (data == null) {
                return;
            }
            faces = data.sortQuads(sorting, orderFrom(camera));
            buffer = new VertexBuffer(VertexBuffer.Usage.DYNAMIC);
            buffer.bind();
            buffer.upload(data);
            VertexBuffer.unbind();
        }
    }

    private void sort(Vec3 camera) {
        try (ByteBufferBuilder sorting = new ByteBufferBuilder(FIRST_SIZE)) {
            ByteBufferBuilder.Result order = faces.buildSortedIndexBuffer(sorting, orderFrom(camera));
            if (order != null) {
                buffer.bind();
                buffer.uploadIndexBuffer(order);
                VertexBuffer.unbind();
            }
        }
    }

    /** The farthest first, for the others to be seen over it. */
    private VertexSorting orderFrom(Vec3 camera) {
        sortedFrom = camera;
        return VertexSorting.byDistance(camera.subtract(Vec3.atLowerCornerOf(origin)).toVector3f());
    }

    private void show(Vec3 camera) {
        RenderType type = RenderType.translucent();
        type.setupRenderState();
        ShaderInstance shader = RenderSystem.getShader();
        // Not in the matrix: the fog needs the true distance
        if (shader.CHUNK_OFFSET != null) {
            shader.CHUNK_OFFSET.set((float) (origin.getX() - camera.x), (float) (origin.getY() - camera.y),
                    (float) (origin.getZ() - camera.z));
        }
        buffer.bind();
        buffer.drawWithShader(RenderSystem.getModelViewMatrix(), RenderSystem.getProjectionMatrix(), shader);
        VertexBuffer.unbind();
        if (shader.CHUNK_OFFSET != null) {
            shader.CHUNK_OFFSET.set(0f, 0f, 0f);
        }
        type.clearRenderState();
    }

    /** Frees the graphics card. It can still be drawn again. */
    @Override
    public void close() {
        if (buffer != null) {
            buffer.close();
            buffer = null;
        }
        faces = null;
        outdated = true;
    }
}
