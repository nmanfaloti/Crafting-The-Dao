package net.ctd.ctdmod.client.vfx;

import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import java.util.List;
import org.joml.Vector3f;

/**
 * Keeps only what the camera sees through an opening. The game gives it whole faces, four corners at a time: it cuts them along the planes
 * that go from the camera through the sides of the opening.
 */
final class Opening implements VertexConsumer {
    private record Corner(float x, float y, float z, int color, float u, float v, int overlay, int light, float nx, float ny, float nz) {
        /** Where the side from here to there meets a plane, the two being that far from it. */
        Corner cut(Corner to, float here, float there) {
            float t = here / (here - there);
            return new Corner(x + t * (to.x - x), y + t * (to.y - y), z + t * (to.z - z), color, u + t * (to.u - u), v + t * (to.v - v), overlay, light, nx, ny, nz);
        }

        float from(Vector3f plane) {
            return plane.x * x + plane.y * y + plane.z * z;
        }

        void draw(VertexConsumer out) {
            out.addVertex(x, y, z, color, u, v, overlay, light, nx, ny, nz);
        }
    }

    private final VertexConsumer out;
    private final List<Vector3f> planes;
    private List<Corner> face = new ArrayList<>();

    /** @param planes from {@link #planes} */
    Opening(VertexConsumer out, List<Vector3f> planes) {
        this.out = out;
        this.planes = planes;
    }

    /**
     * @param around the corners of the opening, one after the other, relative to the camera; it has to be convex
     * @param middle a point inside it
     */
    static List<Vector3f> planes(List<Vector3f> around, Vector3f middle) {
        List<Vector3f> planes = new ArrayList<>();
        for (int i = 0; i < around.size(); i++) {
            Vector3f plane = around.get(i).cross(around.get((i + 1) % around.size()), new Vector3f());
            if (plane.lengthSquared() > 1e-12f) {
                plane.normalize();
                planes.add(plane.dot(middle) < 0 ? plane.negate() : plane);
            }
        }
        return planes;
    }

    @Override
    public void addVertex(float x, float y, float z, int color, float u, float v, int overlay, int light, float nx, float ny, float nz) {
        face.add(new Corner(x, y, z, color, u, v, overlay, light, nx, ny, nz));
        if (face.size() < 4) {
            return;
        }
        List<Corner> left = face;
        face = new ArrayList<>();
        for (Vector3f plane : planes) {
            left = behind(left, plane);
        }
        for (int i = 1; i + 1 < left.size(); i += 2) {
            left.get(0).draw(out);
            left.get(i).draw(out);
            left.get(i + 1).draw(out);
            left.get(Math.min(i + 2, left.size() - 1)).draw(out);
        }
    }

    private static List<Corner> behind(List<Corner> face, Vector3f plane) {
        List<Corner> left = new ArrayList<>();
        for (int i = 0; i < face.size(); i++) {
            Corner a = face.get(i);
            Corner b = face.get((i + 1) % face.size());
            float here = a.from(plane);
            float there = b.from(plane);
            if (here >= 0) {
                left.add(a);
            }
            if (here >= 0 != there >= 0) {
                left.add(a.cut(b, here, there));
            }
        }
        return left;
    }

    // whole faces only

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
