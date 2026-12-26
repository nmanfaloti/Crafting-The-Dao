package net.ctd.ctdmod.client.render.formation;

import org.joml.Vector3f;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.ctd.ctdmod.CTDMod;
import net.minecraft.client.renderer.LightTexture;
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
    /** The way to the edge of a disc at each slice, from its middle. */
    private static final float[] DISC_X = new float[DISC_SLICES + 1];
    private static final float[] DISC_Z = new float[DISC_SLICES + 1];

    /** Used again for each point: all is drawn by a single thread. */
    private static final Vector3f PLACE = new Vector3f();
    private static final Vector3f NORMAL = new Vector3f();

    static {
        for (int i = 0; i <= DISC_SLICES; i++) {
            DISC_X[i] = discX((float) i / DISC_SLICES);
            DISC_Z[i] = discZ((float) i / DISC_SLICES);
        }
    }

    private FormationVertices() {}

    /** Both sides of a texture, without its transparent pixels. */
    static RenderType renderType(String texture) {
        return RenderType.entityCutoutNoCull(texture(texture));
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
    public static void addColored(VertexConsumer buffer, PoseStack.Pose pose, float x, float y, float z, float u, float v,
            int color, int light) {
        Vector3f place = pose.pose().transformPosition(x, y, z, PLACE);
        Vector3f normal = pose.transformNormal(0, 1, 0, NORMAL);
        // All at once: the game has a much faster way for it
        buffer.addVertex(place.x, place.y, place.z, color, u, v, OverlayTexture.NO_OVERLAY, light, normal.x, normal.y, normal.z);
    }

    /** Draws a straight line of light turned to the eye. */
    public static void addLine(VertexConsumer buffer, PoseStack.Pose pose, Vector3f from, Vector3f to, Vector3f eye,
            float width, int color) {
        Vector3f side = new Vector3f(to).sub(from).cross(new Vector3f(eye).sub(from)).normalize(width / 2);
        addColored(buffer, pose, from.x + side.x, from.y + side.y, from.z + side.z, 0.5f, 0, color, LightTexture.FULL_BRIGHT);
        addColored(buffer, pose, from.x - side.x, from.y - side.y, from.z - side.z, 0.5f, 1, color, LightTexture.FULL_BRIGHT);
        addColored(buffer, pose, to.x - side.x, to.y - side.y, to.z - side.z, 0.5f, 1, color, LightTexture.FULL_BRIGHT);
        addColored(buffer, pose, to.x + side.x, to.y + side.y, to.z + side.z, 0.5f, 0, color, LightTexture.FULL_BRIGHT);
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
            boolean whole = shown >= (float) (i + 1) / DISC_SLICES;
            addDiscPoint(buffer, pose, radius, 0, 0, alpha, light);
            addDiscPoint(buffer, pose, radius, 0, 0, alpha, light);
            addDiscPoint(buffer, pose, radius, DISC_X[i], DISC_Z[i], alpha, light);
            addDiscPoint(buffer, pose, radius, whole ? DISC_X[i + 1] : discX(shown),
                    whole ? DISC_Z[i + 1] : discZ(shown), alpha, light);
        }
    }

    private static float discX(float turn) {
        return Mth.sin(turn * Mth.TWO_PI);
    }

    private static float discZ(float turn) {
        return -Mth.cos(turn * Mth.TWO_PI);
    }

    /** @param x the way from the middle, where 1 is the edge. The same for {@code z} */
    private static void addDiscPoint(VertexConsumer buffer, PoseStack.Pose pose, float radius, float x, float z,
            float alpha, int light) {
        add(buffer, pose, x * radius, 0, z * radius, 0.5f + x / 2, 0.5f + z / 2, 1, alpha, light);
    }
}
