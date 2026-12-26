package net.ctd.ctdmod.client.skill;

import java.util.LinkedHashMap;
import java.util.Map;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import it.unimi.dsi.fastutil.floats.FloatArrayList;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;

/** A body as it was drawn at one instant, with all that it wears and holds: it can be drawn again elsewhere, and does not move any more. */
final class Likeness {
    /** Numbers kept for each corner: place, texture, normal. */
    private static final int NUMBERS = 8;
    /** And whole ones: colour, light. */
    private static final int WHOLES = 2;

    private final Map<RenderType, Shape> shapes = new LinkedHashMap<>();

    private Likeness() {
    }

    /** Draws someone once, aside, whole even if all that is seen of them is their hands. */
    static Likeness of(LivingEntity body, float partialTick) {
        Likeness likeness = new Likeness();
        Shape nothing = new Shape();
        Options options = Minecraft.getInstance().options;
        CameraType view = options.getCameraType();
        try {
            options.setCameraType(CameraType.THIRD_PERSON_BACK);
            draw(body, partialTick, type -> likeness.shapes.computeIfAbsent(type, any -> new Shape()));
        } finally {
            options.setCameraType(view);
        }
        if (view.isFirstPerson() && body == Minecraft.getInstance().getCameraEntity()) {
            // so that their body is known to be out of sight again
            draw(body, partialTick, type -> nothing);
        }
        return likeness;
    }

    private static void draw(LivingEntity body, float partialTick, MultiBufferSource into) {
        EntityRenderer<? super LivingEntity> renderer = Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(body);
        renderer.render(body, Mth.rotLerp(partialTick, body.yRotO, body.getYRot()), partialTick, new PoseStack(), into, 0);
    }

    /** @param light of the place; what shines by itself still does */
    void draw(PoseStack.Pose pose, MultiBufferSource buffers, int light) {
        shapes.forEach((type, shape) -> shape.draw(pose, buffers.getBuffer(type), light));
    }

    /** Remembers the corners it is given. */
    private static final class Shape implements VertexConsumer {
        private final FloatArrayList numbers = new FloatArrayList();
        private final IntArrayList wholes = new IntArrayList();

        private void draw(PoseStack.Pose pose, VertexConsumer out, int light) {
            for (int i = 0, k = 0; i < numbers.size(); i += NUMBERS, k += WHOLES) {
                int own = wholes.getInt(k + 1);
                out.addVertex(pose, numbers.getFloat(i), numbers.getFloat(i + 1), numbers.getFloat(i + 2)).setColor(wholes.getInt(k))
                        .setUv(numbers.getFloat(i + 3), numbers.getFloat(i + 4)).setOverlay(OverlayTexture.NO_OVERLAY)
                        .setLight(LightTexture.pack(Math.max(LightTexture.block(own), LightTexture.block(light)), Math.max(LightTexture.sky(own), LightTexture.sky(light))))
                        .setNormal(pose, numbers.getFloat(i + 5), numbers.getFloat(i + 6), numbers.getFloat(i + 7));
            }
        }

        @Override
        public VertexConsumer addVertex(float x, float y, float z) {
            numbers.add(x);
            numbers.add(y);
            numbers.add(z);
            for (int i = 3; i < NUMBERS; i++) {
                numbers.add(0);
            }
            wholes.add(-1);
            wholes.add(0);
            return this;
        }

        private void set(int from, float... values) {
            for (int i = 0; i < values.length; i++) {
                numbers.set(numbers.size() - NUMBERS + from + i, values[i]);
            }
        }

        @Override
        public VertexConsumer setColor(int red, int green, int blue, int alpha) {
            wholes.set(wholes.size() - WHOLES, alpha << 24 | red << 16 | green << 8 | blue);
            return this;
        }

        @Override
        public VertexConsumer setUv(float u, float v) {
            set(3, u, v);
            return this;
        }

        @Override
        public VertexConsumer setUv1(int u, int v) {
            return this;
        }

        @Override
        public VertexConsumer setUv2(int u, int v) {
            wholes.set(wholes.size() - 1, v << 16 | u);
            return this;
        }

        @Override
        public VertexConsumer setNormal(float x, float y, float z) {
            set(5, x, y, z);
            return this;
        }
    }
}
