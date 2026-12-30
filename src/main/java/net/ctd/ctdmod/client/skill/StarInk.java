package net.ctd.ctdmod.client.skill;

import org.joml.Matrix4f;
import org.joml.Vector3f;

import com.mojang.blaze3d.vertex.VertexConsumer;

import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;

/** Flat shapes with a sharp edge, as cut in paper: what light cannot draw, such as black. Each comes a little before what is under it. */
public final class StarInk {
    /** From one layer to the next, as a share of the way to the eye. */
    private static final float LAYER = 0.0015f;
    private static final int PARTS = 20;

    private final Matrix4f frame;
    private final Vector3f eye;
    private final VertexConsumer out;

    /** A number along a line, 0 at its first point, 1 at its last. */
    public interface Along {
        float at(float progress);
    }

    /** @param frame from the shapes to the camera */
    public StarInk(Matrix4f frame, MultiBufferSource buffers) {
        this.frame = frame;
        eye = new Matrix4f(frame).invert().transformPosition(new Vector3f());
        out = buffers.getBuffer(RenderType.debugQuads());
    }

    private void corner(Vector3f at, int layer, int rgb, float strength) {
        Vector3f p = frame.transformPosition(new Vector3f(at).lerp(eye, layer * LAYER));
        out.addVertex(p.x, p.y, p.z).setColor(Math.round(Mth.clamp(strength, 0, 1) * 255) << 24 | rgb);
    }

    private void quad(Vector3f a, Vector3f b, Vector3f c, Vector3f d, int layer, int rgb, float strength) {
        if (strength > 0.01f) {
            corner(a, layer, rgb, strength);
            corner(b, layer, rgb, strength);
            corner(c, layer, rgb, strength);
            corner(d, layer, rgb, strength);
        }
    }

    /** A strip through points, turned to the viewer. */
    public void ribbon(Vector3f[] points, Along half, int layer, int rgb, Along strength) {
        int last = points.length - 1;
        Vector3f side = null;
        for (int i = 0; i <= last; i++) {
            float k = (float) i / last;
            Vector3f now = new Vector3f(points[Math.min(last, i + 1)]).sub(points[Math.max(0, i - 1)]).cross(new Vector3f(eye).sub(points[i]));
            if (now.lengthSquared() < 1e-10f) {
                now.set(1, 0, 0);
            }
            now.normalize(Math.max(1e-4f, half.at(k)));
            if (side != null) {
                quad(new Vector3f(points[i - 1]).sub(side), new Vector3f(points[i - 1]).add(side), new Vector3f(points[i]).add(now), new Vector3f(points[i]).sub(now), layer, rgb,
                        strength.at(k));
            }
            side = now;
        }
    }

    /** The same with an edge of another colour. */
    public void ribbon(Vector3f[] points, Along half, float edge, int layer, int rgb, int rim, Along strength) {
        ribbon(points, k -> half.at(k) + edge, layer, rim, strength);
        ribbon(points, half, layer + 1, rgb, strength);
    }

    /** Two directions across the view from there. */
    public Vector3f[] facing(Vector3f at) {
        Vector3f way = new Vector3f(eye).sub(at).normalize();
        Vector3f right = new Vector3f(0, 1, 0).cross(way);
        if (right.lengthSquared() < 1e-4f) {
            right.set(1, 0, 0);
        }
        right.normalize();
        return new Vector3f[] {right, new Vector3f(way).cross(right)};
    }

    private static Vector3f on(Vector3f at, Vector3f[] plane, float angle, float radius) {
        return new Vector3f(at).fma(radius * Mth.cos(angle), plane[0]).fma(radius * Mth.sin(angle), plane[1]);
    }

    public void disc(Vector3f at, Vector3f[] plane, float radius, int layer, int rgb, float strength) {
        for (int i = 0; i < PARTS; i += 2) {
            quad(at, on(at, plane, Mth.TWO_PI * i / PARTS, radius), on(at, plane, Mth.TWO_PI * (i + 1) / PARTS, radius), on(at, plane, Mth.TWO_PI * (i + 2) / PARTS, radius), layer, rgb, strength);
        }
    }

    public void ring(Vector3f at, Vector3f[] plane, float radius, float half, int layer, int rgb, float strength) {
        int parts = 2 * PARTS;
        for (int i = 0; i < parts; i++) {
            float from = Mth.TWO_PI * i / parts;
            float to = Mth.TWO_PI * (i + 1) / parts;
            quad(on(at, plane, from, radius - half), on(at, plane, from, radius + half), on(at, plane, to, radius + half), on(at, plane, to, radius - half), layer, rgb, strength);
        }
    }

    /**
     * A star; every other ray is shorter if there are more than four.
     *
     * @param edge how much is added all around
     */
    public void star(Vector3f at, Vector3f[] plane, int rays, float radius, float edge, float turn, int layer, int rgb, float strength) {
        float inner = radius * (rays > 4 ? 0.26f : 0.2f) + edge;
        for (int i = 0; i < rays; i++) {
            float ray = turn + Mth.TWO_PI * i / rays;
            float half = Mth.PI / rays;
            float far = radius * (rays > 4 && i % 2 == 1 ? 0.55f : 1) + 2.5f * edge;
            quad(at, on(at, plane, ray - half, inner), on(at, plane, ray, far), on(at, plane, ray + half, inner), layer, rgb, strength);
        }
    }

    /** The sides of a box, from one corner to the other. */
    public void box(Vector3f from, Vector3f to, int layer, int rgb, float strength) {
        for (int face = 0; face < 6; face++) {
            int axis = face / 2;
            float there = (face % 2 == 0 ? from : to).get(axis);
            Vector3f[] corners = new Vector3f[4];
            for (int i = 0; i < 4; i++) {
                Vector3f corner = new Vector3f();
                corner.setComponent(axis, there);
                corner.setComponent((axis + 1) % 3, (i == 1 || i == 2 ? to : from).get((axis + 1) % 3));
                corner.setComponent((axis + 2) % 3, (i >= 2 ? to : from).get((axis + 2) % 3));
                corners[i] = corner;
            }
            quad(corners[0], corners[1], corners[2], corners[3], layer, rgb, strength);
        }
    }
}
