package net.ctd.ctdmod.client.render.formation.rift;

import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Queue;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;

import javax.annotation.Nullable;

import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexBuffer;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;

import net.ctd.ctdmod.formation.teleportation.RiftView;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.block.ModelBlockRenderer;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.neoforged.neoforge.client.model.data.ModelData;

/**
 * The blocks of a {@link RiftView}, ready to be drawn again and again. Prepared in the background, then given to the
 * graphics card piece by piece so that no frame waits.
 */
final class RiftMesh {
    /** Side of a piece, in blocks. */
    private static final int PIECE = 13;
    private static final int BUFFER_SIZE = 1 << 16;
    /** Time given to the graphics card per frame, in nanoseconds. */
    private static final long UPLOAD_TIME = 500_000;

    /** A piece that is not on the graphics card yet. */
    private record Pending(RenderType type, MeshData data, ByteBufferBuilder memory) {
        void free() {
            data.close();
            memory.close();
        }
    }

    /** A part of the blocks, that can be made again alone. */
    private static final class Piece {
        /** Lowest corner, from the origin of the view. */
        private final int x;
        private final int z;
        private boolean outdated;
        private Map<RenderType, VertexBuffer> drawn = Map.of();
        /** What will replace it once whole. */
        private final Map<RenderType, VertexBuffer> next = new HashMap<>();
        @Nullable
        private CompletableFuture<Queue<Pending>> preparation;

        Piece(int x, int z) {
            this.x = x;
            this.z = z;
        }

        private void close() {
            drawn.values().forEach(VertexBuffer::close);
            next.values().forEach(VertexBuffer::close);
            drawn = Map.of();
            next.clear();
            if (preparation != null) {
                preparation.thenAcceptAsync(pending -> pending.forEach(Pending::free), Minecraft.getInstance());
                preparation = null;
            }
        }
    }

    private static final int PIECES_WIDE = Mth.positiveCeilDiv(RiftView.WIDTH, PIECE);

    private final Piece[] pieces = new Piece[PIECES_WIDE * PIECES_WIDE];

    RiftMesh() {
        for (int i = 0; i < pieces.length; i++) {
            pieces[i] = new Piece(i % PIECES_WIDE * PIECE, i / PIECES_WIDE * PIECE);
        }
    }

    void markAll() {
        for (Piece piece : pieces) {
            piece.outdated = true;
        }
    }

    /** A place changed: its piece must be made again, and the ones it touches. */
    void mark(int place) {
        int x = place % RiftView.WIDTH;
        int z = place / RiftView.WIDTH % RiftView.WIDTH;
        for (int nearZ = pieceAt(z - 1); nearZ <= pieceAt(z + 1); nearZ++) {
            for (int nearX = pieceAt(x - 1); nearX <= pieceAt(x + 1); nearX++) {
                pieces[nearZ * PIECES_WIDE + nearX].outdated = true;
            }
        }
    }

    private static int pieceAt(int place) {
        return Mth.clamp(place / PIECE, 0, PIECES_WIDE - 1);
    }

    /** Goes on with the preparation and the upload. Returns whether everything can be drawn. */
    boolean update(RiftView view, ClientLevel level) {
        long end = Util.getNanos() + UPLOAD_TIME;
        boolean whole = true;
        for (Piece piece : pieces) {
            if (piece.outdated && piece.preparation == null) {
                piece.outdated = false;
                RiftScene scene = new RiftScene(view, level);
                BlockPos origin = view.origin();
                piece.preparation = CompletableFuture.supplyAsync(() -> {
                    Queue<Pending> pending = new ArrayDeque<>();
                    preparePiece(scene, origin, origin.offset(piece.x, 0, piece.z), pending::add);
                    return pending;
                }, Util.backgroundExecutor());
            }
            if (piece.preparation != null) {
                upload(piece, end);
                whole &= piece.preparation == null || !piece.drawn.isEmpty();
            }
        }
        return whole;
    }

    private static void upload(Piece piece, long end) {
        if (!piece.preparation.isDone()) {
            return;
        }
        if (piece.preparation.isCompletedExceptionally()) {
            piece.preparation = null;
            return;
        }
        Queue<Pending> pending = piece.preparation.join();
        while (!pending.isEmpty() && Util.getNanos() < end) {
            Pending one = pending.poll();
            VertexBuffer buffer = new VertexBuffer(VertexBuffer.Usage.STATIC);
            buffer.bind();
            buffer.upload(one.data()); // Also closes the data
            VertexBuffer.unbind();
            one.memory().close();
            piece.next.put(one.type(), buffer);
        }
        if (pending.isEmpty()) {
            piece.drawn.values().forEach(VertexBuffer::close);
            piece.drawn = new HashMap<>(piece.next);
            piece.next.clear();
            piece.preparation = null;
        }
    }

    /** Draws the pieces of a layer, whose render type and shader are already set. */
    void draw(RenderType type) {
        for (Piece piece : pieces) {
            VertexBuffer buffer = piece.drawn.get(type);
            if (buffer != null) {
                buffer.bind();
                buffer.draw();
            }
        }
    }

    boolean has(RenderType type) {
        return Arrays.stream(pieces).anyMatch(piece -> piece.drawn.containsKey(type));
    }

    /** Frees the memory, now or once the preparation is over. */
    void close() {
        for (Piece piece : pieces) {
            piece.close();
        }
    }

    // PREPARATION, in the background

    private static void preparePiece(RiftScene scene, BlockPos origin, BlockPos from, Consumer<Pending> result) {
        Map<RenderType, ByteBufferBuilder> memory = new HashMap<>();
        Map<RenderType, BufferBuilder> layers = new LinkedHashMap<>();
        BlockRenderDispatcher blocks = Minecraft.getInstance().getBlockRenderer();
        PoseStack pose = new PoseStack();
        RandomSource random = RandomSource.create();
        ModelBlockRenderer.enableCaching();
        for (BlockPos pos : BlockPos.betweenClosed(from, from.offset(PIECE - 1, RiftView.HEIGHT - 1, PIECE - 1))) {
            BlockState state = scene.getBlockState(pos);
            FluidState fluid = state.getFluidState();
            if (!fluid.isEmpty()) {
                // Minecraft places fluids inside their section
                VertexConsumer buffer = new MovedVertices(
                        layer(ItemBlockRenderTypes.getRenderLayer(fluid), layers, memory),
                        pos.getX() - origin.getX() - SectionPos.sectionRelative(pos.getX()),
                        pos.getY() - origin.getY() - SectionPos.sectionRelative(pos.getY()),
                        pos.getZ() - origin.getZ() - SectionPos.sectionRelative(pos.getZ()));
                blocks.renderLiquid(pos, scene, buffer, state, fluid);
            }
            if (state.getRenderShape() == RenderShape.MODEL) {
                BakedModel model = blocks.getBlockModel(state);
                random.setSeed(state.getSeed(pos));
                pose.pushPose();
                pose.translate(pos.getX() - origin.getX(), pos.getY() - origin.getY(), pos.getZ() - origin.getZ());
                for (RenderType type : model.getRenderTypes(state, random, ModelData.EMPTY)) {
                    blocks.renderBatched(state, pos, scene, pose, layer(type, layers, memory), true, random,
                            ModelData.EMPTY, type);
                }
                pose.popPose();
            }
        }
        ModelBlockRenderer.clearCache();
        layers.forEach((type, builder) -> {
            MeshData data = builder.build();
            if (data == null) {
                memory.get(type).close();
            } else {
                result.accept(new Pending(type, data, memory.get(type)));
            }
        });
    }

    private static BufferBuilder layer(RenderType type, Map<RenderType, BufferBuilder> layers,
            Map<RenderType, ByteBufferBuilder> memory) {
        return layers.computeIfAbsent(type, key -> new BufferBuilder(
                memory.computeIfAbsent(key, any -> new ByteBufferBuilder(BUFFER_SIZE)), VertexFormat.Mode.QUADS,
                DefaultVertexFormat.BLOCK));
    }

    /** Moves everything it draws. */
    private record MovedVertices(VertexConsumer buffer, float x, float y, float z) implements VertexConsumer {
        @Override
        public VertexConsumer addVertex(float vertexX, float vertexY, float vertexZ) {
            buffer.addVertex(vertexX + x, vertexY + y, vertexZ + z);
            return this;
        }

        @Override
        public VertexConsumer setColor(int red, int green, int blue, int alpha) {
            buffer.setColor(red, green, blue, alpha);
            return this;
        }

        @Override
        public VertexConsumer setUv(float u, float v) {
            buffer.setUv(u, v);
            return this;
        }

        @Override
        public VertexConsumer setUv1(int u, int v) {
            buffer.setUv1(u, v);
            return this;
        }

        @Override
        public VertexConsumer setUv2(int u, int v) {
            buffer.setUv2(u, v);
            return this;
        }

        @Override
        public VertexConsumer setNormal(float normalX, float normalY, float normalZ) {
            buffer.setNormal(normalX, normalY, normalZ);
            return this;
        }
    }
}
