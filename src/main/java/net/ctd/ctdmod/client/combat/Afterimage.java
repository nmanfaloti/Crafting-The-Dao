package net.ctd.ctdmod.client.combat;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import it.unimi.dsi.fastutil.floats.FloatArrayList;
import net.ctd.ctdmod.client.fx.FxBrush;
import net.ctd.ctdmod.client.fx.WorldEffect;
import net.ctd.ctdmod.client.fx.WorldEffects;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/** What is left of someone where a blow should have found them: their body as it was, pale, that fades. */
public final class Afterimage implements WorldEffect {
    /** Ticks. */
    private static final int LENGTH = 14;
    private static final int PALE = 0xCFE0FF;
    private static final float STRENGTH = 0.6f;
    /** Numbers kept for each corner: place, texture, normal. */
    private static final int KEPT = 8;

    private final LivingEntity body;
    private final Vec3 at;
    private FloatArrayList shape;
    private ResourceLocation skin;
    private int age;

    private Afterimage(LivingEntity body, Vec3 at) {
        this.body = body;
        this.at = at;
    }

    public static void leave(LivingEntity body, Vec3 at) {
        WorldEffects.add(new Afterimage(body, at));
        WorldEffects.sound(at, SoundEvents.ILLUSIONER_MIRROR_MOVE, 0.6f, 1.5f);
    }

    @Override
    public void tick() {
        age++;
    }

    @Override
    public boolean isOver() {
        return age >= LENGTH;
    }

    @Override
    public void render(FxBrush fx, float partialTick) {
        if (shape == null) {
            take(partialTick);
        }
        Vector3f from = fx.local(at);
        PoseStack.Pose pose = fx.pose().last();
        VertexConsumer corners = fx.buffers().getBuffer(RenderType.entityTranslucentEmissive(skin));
        float left = Math.max(0, 1 - (age + partialTick) / LENGTH);
        int color = (int) (255 * STRENGTH * left) << 24 | PALE;
        for (int i = 0; i + KEPT <= shape.size(); i += KEPT) {
            corners.addVertex(pose, from.x + shape.getFloat(i), from.y + shape.getFloat(i + 1), from.z + shape.getFloat(i + 2)).setColor(color)
                    .setUv(shape.getFloat(i + 3), shape.getFloat(i + 4)).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT)
                    .setNormal(pose, shape.getFloat(i + 5), shape.getFloat(i + 6), shape.getFloat(i + 7));
        }
    }

    /** Draws the body once, aside, and keeps the shape of what wears its skin. */
    private void take(float partialTick) {
        EntityRenderDispatcher dispatcher = Minecraft.getInstance().getEntityRenderDispatcher();
        skin = dispatcher.getRenderer(body).getTextureLocation(body);
        Shape kept = new Shape();
        VertexConsumer nothing = new Shape();
        dispatcher.render(body, 0, 0, 0, Mth.rotLerp(partialTick, body.yRotO, body.getYRot()), partialTick, new PoseStack(),
                type -> type.toString().contains(skin.toString()) ? kept : nothing, LightTexture.FULL_BRIGHT);
        shape = kept.corners;
    }

    @Override
    public Vec3 center() {
        return at;
    }

    @Override
    public double reach() {
        return 48;
    }

    /** Remembers the corners it is given. */
    private static final class Shape implements VertexConsumer {
        private final FloatArrayList corners = new FloatArrayList();

        @Override
        public VertexConsumer addVertex(float x, float y, float z) {
            corners.add(x);
            corners.add(y);
            corners.add(z);
            for (int i = 3; i < KEPT; i++) {
                corners.add(0);
            }
            return this;
        }

        private void set(int from, float... values) {
            for (int i = 0; i < values.length; i++) {
                corners.set(corners.size() - KEPT + from + i, values[i]);
            }
        }

        @Override
        public VertexConsumer setUv(float u, float v) {
            set(3, u, v);
            return this;
        }

        @Override
        public VertexConsumer setNormal(float x, float y, float z) {
            set(5, x, y, z);
            return this;
        }

        @Override
        public VertexConsumer setColor(int red, int green, int blue, int alpha) {
            return this;
        }

        @Override
        public VertexConsumer setUv1(int u, int v) {
            return this;
        }

        @Override
        public VertexConsumer setUv2(int u, int v) {
            return this;
        }
    }
}
