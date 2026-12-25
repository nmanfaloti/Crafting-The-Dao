package net.ctd.ctdmod.client.render.formation;

import org.joml.Vector3f;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.ctd.ctdmod.CTDMod;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;

/** Drawing shared by the renderers of the formation blocks. */
public final class FormationVertices {
    /** Size of a pixel of a block model, in blocks. */
    static final float PIXEL = 1 / 16f;
    private static final int DISC_SLICES = 32;

    private FormationVertices() {}

    /** Both sides of a texture, without its transparent pixels. */
    static RenderType renderType(String texture) {
        return RenderType.entityCutoutNoCull(texture(texture));
    }

    /** The same, for what is see-through. */
    static RenderType translucentType(String texture) {
        return RenderType.entityTranslucent(texture(texture));
    }

    /** Full path of a texture of the mod. */
    static ResourceLocation texture(String name) {
        return ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "textures/" + name + ".png");
    }

    /** Full path of a texture of the formations, also of another mod. */
    public static ResourceLocation formationTexture(ResourceLocation name) {
        return name.withPath(path -> "textures/entity/formation/" + path + ".png");
    }

    /** The normal always points up, so that only {@code shade} darkens the texture. */
    static void add(VertexConsumer buffer, PoseStack.Pose pose, float x, float y, float z, float u, float v,
            float shade, int light) {
        add(buffer, pose, x, y, z, u, v, shade, 1, light);
    }

    static void add(VertexConsumer buffer, PoseStack.Pose pose, float x, float y, float z, float u, float v,
            float shade, float alpha, int light) {
        addColored(buffer, pose, x, y, z, u, v, FastColor.ARGB32.colorFromFloat(alpha, shade, shade, shade), light);
    }

    /**
     * Not called {@code add}, or a shade written {@code 1} would be taken for a colour, which is black.
     *
     * @param color what multiplies the texture, with its alpha
     */
    static void addColored(VertexConsumer buffer, PoseStack.Pose pose, float x, float y, float z, float u, float v,
            int color, int light) {
        Vector3f place = pose.pose().transformPosition(x, y, z, new Vector3f());
        Vector3f normal = pose.transformNormal(0, 1, 0, new Vector3f());
        // All at once: the game has a much faster way for it
        buffer.addVertex(place.x, place.y, place.z, color, u, v, OverlayTexture.NO_OVERLAY, light, normal.x, normal.y, normal.z);
    }

    /**
     * Draws a round picture lying flat around the origin.
     *
     * @param shown the part to show, from 0 to 1, going round clockwise from the north
     */
    static void addDisc(VertexConsumer buffer, PoseStack.Pose pose, float radius, float shown, float alpha,
            int light) {
        for (int i = 0; i < DISC_SLICES; i++) {
            float from = (float) i / DISC_SLICES;
            if (from >= shown) {
                return;
            }
            float to = Math.min(shown, (float) (i + 1) / DISC_SLICES);
            addDiscPoint(buffer, pose, 0, 0, alpha, light);
            addDiscPoint(buffer, pose, 0, 0, alpha, light);
            addDiscPoint(buffer, pose, radius, from, alpha, light);
            addDiscPoint(buffer, pose, radius, to, alpha, light);
        }
    }

    private static void addDiscPoint(VertexConsumer buffer, PoseStack.Pose pose, float radius, float turn,
            float alpha, int light) {
        float x = Mth.sin(turn * Mth.TWO_PI);
        float z = -Mth.cos(turn * Mth.TWO_PI);
        boolean middle = radius == 0;
        add(buffer, pose, x * radius, 0, z * radius, middle ? 0.5f : 0.5f + x / 2, middle ? 0.5f : 0.5f + z / 2, 1,
                alpha, light);
    }
}
