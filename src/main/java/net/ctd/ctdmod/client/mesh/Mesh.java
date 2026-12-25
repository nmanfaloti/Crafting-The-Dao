package net.ctd.ctdmod.client.mesh;

import java.io.BufferedReader;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import it.unimi.dsi.fastutil.floats.FloatArrayList;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.FastColor;

/**
 * A 3D model made of smooth-shaded quads, in blocks. Minecraft's own models only know boxes; these come
 * from Blender (see {@code tools/models3d}) as OBJ files.
 */
public final class Mesh {
    /** Per vertex: position, texture coordinates, normal. */
    private static final int STRIDE = 8;
    private static final int QUAD = 4;

    private final float[] vertices;

    private Mesh(float[] vertices) {
        this.vertices = vertices;
    }

    public int faces() {
        return vertices.length / STRIDE / QUAD;
    }

    int vertexCount() {
        return vertices.length / STRIDE;
    }

    /** Receives the points of a mesh, four for each face. */
    @FunctionalInterface
    public interface Visitor {
        void point(float x, float y, float z, float u, float v, float nx, float ny, float nz);
    }

    public void visit(Visitor visitor) {
        for (int i = 0; i < vertices.length; i += STRIDE) {
            visitor.point(vertices[i], vertices[i + 1], vertices[i + 2], vertices[i + 3], 1 - vertices[i + 4],
                    vertices[i + 5], vertices[i + 6], vertices[i + 7]);
        }
    }

    /** Writes the mesh as it is, in {@link MeshBuffer#FORMAT}. */
    void write(VertexConsumer out) {
        for (int i = 0; i < vertices.length; i += STRIDE) {
            out.addVertex(vertices[i], vertices[i + 1], vertices[i + 2]).setUv(vertices[i + 3], vertices[i + 4])
                    .setNormal(vertices[i + 5], vertices[i + 6], vertices[i + 7]);
        }
    }

    /** Reads triangles and quads; a triangle becomes a quad with its last corner twice. */
    public static Mesh parse(BufferedReader reader) throws IOException {
        List<float[]> positions = new ArrayList<>();
        List<float[]> uvs = new ArrayList<>();
        List<float[]> normals = new ArrayList<>();
        FloatArrayList out = new FloatArrayList();
        String line;
        while ((line = reader.readLine()) != null) {
            String[] parts = line.trim().split("\\s+");
            switch (parts[0]) {
                case "v" -> positions.add(numbers(parts));
                case "vt" -> uvs.add(numbers(parts));
                case "vn" -> normals.add(numbers(parts));
                case "f" -> {
                    if (parts.length < 4 || parts.length > 5) {
                        throw new IOException("Only triangles and quads are supported: " + line);
                    }
                    for (int i = 0; i < QUAD; i++) {
                        String[] corner = parts[Math.min(i + 1, parts.length - 1)].split("/");
                        out.addElements(out.size(), positions.get(Integer.parseInt(corner[0]) - 1));
                        float[] uv = uvs.get(Integer.parseInt(corner[1]) - 1);
                        out.add(uv[0]);
                        out.add(1 - uv[1]);
                        out.addElements(out.size(), normals.get(Integer.parseInt(corner[2]) - 1));
                    }
                }
                default -> {
                }
            }
        }
        return new Mesh(out.toFloatArray());
    }

    private static float[] numbers(String[] parts) {
        float[] values = new float[parts.length - 1];
        for (int i = 0; i < values.length; i++) {
            values[i] = Float.parseFloat(parts[i + 1]);
        }
        return values;
    }

    /**
     * @param likeBlock shades the faces like those of blocks (bright on top, darker on the sides) instead of lighting them
     *                  like those of creatures
     */
    public void render(PoseStack.Pose pose, VertexConsumer consumer, int color, int light, int overlay, boolean likeBlock) {
        Matrix4f place = pose.pose();
        Matrix3f turn = pose.normal();
        Vector3f p = new Vector3f();
        Vector3f n = new Vector3f();
        float up = place.determinant3x3() < 0 ? -1 : 1;           // screens draw items with the height reversed
        for (int i = 0; i < vertices.length; i += STRIDE) {
            place.transformPosition(vertices[i], vertices[i + 1], vertices[i + 2], p);
            turn.transform(vertices[i + 5], vertices[i + 6], vertices[i + 7], n).normalize();
            int shaded = color;
            if (likeBlock) {
                int level = Math.round(255 * blockShade(n, up));
                shaded = FastColor.ARGB32.multiply(color, FastColor.ARGB32.color(255, level, level, level));
                n.set(0, up, 0);                                  // fully lit: the shade is in the colour
            }
            consumer.addVertex(p.x, p.y, p.z, shaded, vertices[i + 3], vertices[i + 4], overlay, light, n.x, n.y, n.z);
        }
    }

    /**
     * Draws the mesh as pure light, strongest at the bottom: metal glowing over a fire.
     *
     * @param height where the light has died out, in blocks above the origin of the mesh
     */
    public void renderHeat(PoseStack.Pose pose, VertexConsumer consumer, int rgb, float strength, float height) {
        Matrix4f place = pose.pose();
        Vector3f p = new Vector3f();
        for (int i = 0; i < vertices.length; i += STRIDE) {
            place.transformPosition(vertices[i], vertices[i + 1], vertices[i + 2], p);
            float heat = Math.clamp(strength * (1 - vertices[i + 1] / height), 0f, 1f);
            int color = FastColor.ARGB32.color(255, Math.round((rgb >> 16 & 0xFF) * heat), Math.round((rgb >> 8 & 0xFF) * heat),
                    Math.round((rgb & 0xFF) * heat));
            consumer.addVertex(p.x, p.y, p.z, color, vertices[i + 3], vertices[i + 4], OverlayTexture.NO_OVERLAY,
                    LightTexture.FULL_BRIGHT, 0, 1, 0);
        }
    }

    /** Minecraft's shade of block faces: 1 above, 0.8 north and south, 0.6 east and west, 0.5 below; blended in between. */
    private static float blockShade(Vector3f normal, float up) {
        return Math.min(1, normal.x * normal.x * 0.6f + normal.y * normal.y * (3 + up * normal.y) / 4 + normal.z * normal.z * 0.8f);
    }
}
