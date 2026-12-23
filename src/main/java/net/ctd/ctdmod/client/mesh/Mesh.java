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

    public void render(PoseStack.Pose pose, VertexConsumer consumer, int color, int light, int overlay) {
        Matrix4f place = pose.pose();
        Matrix3f turn = pose.normal();
        Vector3f p = new Vector3f();
        Vector3f n = new Vector3f();
        for (int i = 0; i < vertices.length; i += STRIDE) {
            place.transformPosition(vertices[i], vertices[i + 1], vertices[i + 2], p);
            turn.transform(vertices[i + 5], vertices[i + 6], vertices[i + 7], n).normalize();
            consumer.addVertex(p.x, p.y, p.z, color, vertices[i + 3], vertices[i + 4], overlay, light, n.x, n.y, n.z);
        }
    }
}
