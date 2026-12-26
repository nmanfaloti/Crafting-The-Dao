package net.ctd.ctdmod.client.render.formation;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.VertexSorting;
import java.util.Map;

import com.google.common.collect.MapMaker;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import it.unimi.dsi.fastutil.floats.FloatArrayList;
import net.ctd.ctdmod.client.render.formation.rift.ShaderPacks;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.model.data.ModelData;
import org.joml.Vector3f;

/**
 * The points of a block model, read once: the game would read each side of it again each time it is drawn. For models
 * that never change, without tint or light of their own.
 */
final class ModelPoints {
    /** For each point: its place, the place in the picture and the normal. */
    private static final int VALUES = 8;
    private static final int POINTS_PER_SIDE = 4;
    /** How far behind a side the eyes must be for it to look away, in blocks: they move a little with the steps. */
    private static final float AWAY = 0.2f;
    /** The models are made again when the resources are loaded again. */
    private static final Map<BakedModel, ModelPoints> KNOWN = new MapMaker().weakKeys().makeMap();

    private final float[] values;

    private ModelPoints(float[] values) {
        this.values = values;
    }

    static ModelPoints of(BlockState state) {
        BlockRenderDispatcher dispatcher = Minecraft.getInstance().getBlockRenderer();
        return KNOWN.computeIfAbsent(dispatcher.getBlockModel(state), model -> read(dispatcher, state, model));
    }

    private static ModelPoints read(BlockRenderDispatcher dispatcher, BlockState state, BakedModel model) {
        Reader reader = new Reader(new FloatArrayList());
        dispatcher.getModelRenderer().renderModel(new PoseStack().last(), reader, state, model, 1, 1, 1, 0,
                OverlayTexture.NO_OVERLAY, ModelData.EMPTY, null);
        return new ModelPoints(reader.values.toFloatArray());
    }

    /** The sides that look away are left out: the game would sort them, then not show them. */
    void draw(PoseStack.Pose pose, VertexConsumer buffer, int color, int light, int overlay) {
        boolean fromEyes = isSeenFromEyes();
        Vector3f place = new Vector3f();
        Vector3f normal = new Vector3f();
        for (int i = 0; i < values.length; i += VALUES) {
            if (i % (VALUES * POINTS_PER_SIDE) == 0) {
                pose.transformNormal(values[i + 5], values[i + 6], values[i + 7], normal);
                pose.pose().transformPosition(values[i], values[i + 1], values[i + 2], place);
                if (fromEyes && normal.dot(place) > AWAY) {
                    i += VALUES * (POINTS_PER_SIDE - 1);
                    continue;
                }
            }
            pose.pose().transformPosition(values[i], values[i + 1], values[i + 2], place);
            buffer.addVertex(place.x, place.y, place.z, color, values[i + 3], values[i + 4], overlay, light, normal.x,
                    normal.y, normal.z);
        }
    }

    /** Whether the eyes are at the origin of the pose: not in the shadows of a shader pack, nor on a flat screen. */
    private static boolean isSeenFromEyes() {
        return !ShaderPacks.isInUse() && RenderSystem.getVertexSorting() != VertexSorting.ORTHOGRAPHIC_Z;
    }

    /** Keeps the points instead of drawing them. The game gives them all at once. */
    private record Reader(FloatArrayList values) implements VertexConsumer {
        @Override
        public void addVertex(float x, float y, float z, int color, float u, float v, int overlay, int light,
                float normalX, float normalY, float normalZ) {
            values.addElements(values.size(), new float[] {x, y, z, u, v, normalX, normalY, normalZ});
        }

        @Override
        public VertexConsumer addVertex(float x, float y, float z) {
            throw new UnsupportedOperationException();
        }

        @Override
        public VertexConsumer setColor(int red, int green, int blue, int alpha) {
            throw new UnsupportedOperationException();
        }

        @Override
        public VertexConsumer setUv(float u, float v) {
            throw new UnsupportedOperationException();
        }

        @Override
        public VertexConsumer setUv1(int u, int v) {
            throw new UnsupportedOperationException();
        }

        @Override
        public VertexConsumer setUv2(int u, int v) {
            throw new UnsupportedOperationException();
        }

        @Override
        public VertexConsumer setNormal(float x, float y, float z) {
            throw new UnsupportedOperationException();
        }
    }
}
