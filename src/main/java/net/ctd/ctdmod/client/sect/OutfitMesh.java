package net.ctd.ctdmod.client.sect;

import java.util.List;

import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import it.unimi.dsi.fastutil.floats.FloatArrayList;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import net.minecraft.client.renderer.LightTexture;

/**
 * Faces that follow a body, ready to be drawn many times: each point that several faces share is moved once for all of them, and all that does not
 * depend on the pose is found beforehand. Only for the render thread.
 */
final class OutfitMesh {
    /** The shines: as the light of the world shows it, glowing, under ink that moves, or hair, that takes its colour from who wears it. */
    static final int GLOWS = 1;
    static final int INKED = 2;
    static final int HAIR = 3;
    /** Followed instead of a joint by what hangs, and by a cape that is lifted in one piece. */
    static final int HANGS = -1;
    static final int CAPE = -2;
    /** For what is sewn on the body. */
    static final int FIXED = -1;

    private static final int CLOTH = OutfitCloth.FOLLOWS.length;
    /** Points closer than a share of a pixel are the same. */
    private static final float SAME = 4096;

    /** Where points have gone, and which way faces look, for the mesh that is being drawn. They grow with the biggest one. */
    private static float[] moved = new float[0];
    private static float[] turned = new float[0];

    /** A joint, or the cape, and what floats with it: all that goes the same way. */
    private record Way(int joint, int floating) {
    }

    private record Spot(int way, int x, int y, int z) {
        static Spot of(int way, Vector3f at) {
            return new Spot(way, Math.round(at.x * SAME), Math.round(at.y * SAME), Math.round(at.z * SAME));
        }
    }

    private final Object2IntOpenHashMap<Way> ways = new Object2IntOpenHashMap<>();
    private final Object2IntOpenHashMap<Spot> spots = new Object2IntOpenHashMap<>();
    private final Object2IntOpenHashMap<Spot> sides = new Object2IntOpenHashMap<>();
    /** For each point, in blocks, and for each way a face looks: where it is on a body at rest, and the number of its way, or {@link #HANGS}. */
    private final FloatArrayList points = new FloatArrayList();
    private final IntArrayList pointWays = new IntArrayList();
    private final FloatArrayList normals = new FloatArrayList();
    private final IntArrayList normalWays = new IntArrayList();
    /** For each point, of use if it hangs: see {@link OutfitCloth}. */
    private final FloatArrayList shares = new FloatArrayList();
    private final FloatArrayList pushes = new FloatArrayList();
    /** For each face: its four points, its normal, its shine, and the left, top, right and bottom of its picture. */
    private final IntArrayList corners = new IntArrayList();
    private final IntArrayList looks = new IntArrayList();
    private final IntArrayList shines = new IntArrayList();
    private final FloatArrayList pictures = new FloatArrayList();

    /** @param at four corners from the top left, clockwise, in pixels */
    void add(Vector3f[] at, Vector3f normal, float[] picture, int shine, int joint, int floating) {
        int way = HANGS;
        if (joint != HANGS) {
            Way own = new Way(joint, floating);
            way = ways.computeIfAbsent(own, any -> ways.size());
        }
        for (Vector3f corner : at) {
            corners.add(point(way, corner));
        }
        looks.add(normal(way, normal));
        shines.add(shine);
        for (float side : picture) {
            pictures.add(side);
        }
    }

    private int point(int way, Vector3f at) {
        Spot spot = Spot.of(way, at);
        if (!spots.containsKey(spot)) {
            spots.put(spot, pointWays.size());
            pointWays.add(way);
            points.add(at.x / 16);
            points.add(at.y / 16);
            points.add(at.z / 16);
            shares.addElements(shares.size(), OutfitCloth.shares(at));
            pushes.addElements(pushes.size(), OutfitCloth.pushes(at));
        }
        return spots.getInt(spot);
    }

    private int normal(int way, Vector3f normal) {
        Spot side = Spot.of(way, normal);
        if (!sides.containsKey(side)) {
            sides.put(side, normalWays.size());
            normalWays.add(way);
            normals.add(normal.x);
            normals.add(normal.y);
            normals.add(normal.z);
        }
        return sides.getInt(side);
    }

    /** Nothing more is to be added: what only served to build it goes. */
    OutfitMesh done() {
        spots.clear();
        spots.trim();
        sides.clear();
        sides.trim();
        points.trim();
        pointWays.trim();
        normals.trim();
        normalWays.trim();
        shares.trim();
        pushes.trim();
        corners.trim();
        looks.trim();
        shines.trim();
        pictures.trim();
        return this;
    }

    boolean has(int shine) {
        return shines.contains(shine);
    }

    int faces() {
        return shines.size();
    }

    /** Whether all that its points follow goes in the shader of {@link OutfitBuffer}. */
    boolean canBeKept() {
        return ways.size() + CLOTH <= OutfitBuffer.MOST && drawnWithoutInk() > 0;
    }

    private int drawnWithoutInk() {
        int count = 0;
        for (int i = 0; i < shines.size(); i++) {
            count += shines.getInt(i) == INKED ? 0 : 1;
        }
        return count;
    }

    /** All but what has ink over it, for the graphics card: on a body at rest. */
    void write(VertexConsumer out) {
        for (int face = 0; face < shines.size(); face++) {
            if (shines.getInt(face) == INKED) {
                continue;
            }
            int look = looks.getInt(face);
            for (int i = 0; i < 4; i++) {
                int point = corners.getInt(4 * face + i);
                out.addVertex(points.getFloat(3 * point), points.getFloat(3 * point + 1), points.getFloat(3 * point + 2))
                        .setUv(pictures.getFloat(4 * face + (i == 1 || i == 2 ? 2 : 0)), pictures.getFloat(4 * face + (i > 1 ? 3 : 1)))
                        .setUv1(pointWays.getInt(point), shines.getInt(face)).setNormal(normals.getFloat(3 * look), normals.getFloat(3 * look + 1), normals.getFloat(3 * look + 2));
            }
        }
    }

    /** Where all that its points follow goes, from the camera: first what cloth does, then each way, by its number. */
    Matrix4f[] moves(PoseStack.Pose place, OutfitPose body, List<OutfitFloat> floats, OutfitCape cape) {
        Matrix4f[] moves = new Matrix4f[CLOTH + ways.size()];
        for (int i = 0; i < CLOTH; i++) {
            moves[i] = new Matrix4f(place.pose()).mul(body.of(OutfitCloth.FOLLOWS[i]));
        }
        ways.forEach((way, number) -> {
            Matrix4f move = new Matrix4f(place.pose()).mul(way.joint == CAPE ? cape.move(body) : body.of(Joint.ALL[way.joint]));
            moves[CLOTH + number] = way.floating == FIXED ? move : move.mul(body.of(floats.get(way.floating)));
        });
        return moves;
    }

    /** @param inked whether to draw what has ink over it, or all the rest */
    void draw(PoseStack.Pose place, VertexConsumer out, OutfitPose body, List<OutfitFloat> floats, OutfitCape cape, int light, int overlay, int color, int hair, boolean inked) {
        Matrix4f[] moves = moves(place, body, floats, cape);
        movePoints(moves, body.bent(Joint.LEG_R), body.bent(Joint.LEG_L));
        turnNormals(moves);

        int[] corner = corners.elements();
        float[] picture = pictures.elements();
        float[] share = shares.elements();
        float[] at = moved;
        float[] to = turned;
        for (int face = 0; face < shines.size(); face++) {
            int shine = shines.getInt(face);
            if (shine == INKED != inked) {
                continue;
            }
            int shown = shine == GLOWS ? LightTexture.FULL_BRIGHT : light;
            int tint = shine == HAIR ? hair : color;
            int look = looks.getInt(face);
            boolean hangs = normalWays.getInt(look) == HANGS;
            int n = look * 3 * CLOTH;
            float x = to[n];
            float y = to[n + 1];
            float z = to[n + 2];
            for (int i = 0; i < 4; i++) {
                int point = corner[4 * face + i];
                if (hangs) {
                    x = 0;
                    y = 0;
                    z = 0;
                    for (int k = 0; k < CLOTH; k++) {
                        float part = share[CLOTH * point + k];
                        if (part != 0) {
                            x += part * to[n + 3 * k];
                            y += part * to[n + 3 * k + 1];
                            z += part * to[n + 3 * k + 2];
                        }
                    }
                    float one = 1 / (float) Math.sqrt(x * x + y * y + z * z);
                    x *= one;
                    y *= one;
                    z *= one;
                }
                float u = picture[4 * face + (i == 1 || i == 2 ? 2 : 0)];
                float v = picture[4 * face + (i > 1 ? 3 : 1)];
                out.addVertex(at[3 * point], at[3 * point + 1], at[3 * point + 2], inked ? ink(point) : tint, u, v, overlay, shown, x, y, z);
            }
        }
    }

    private int ink(int point) {
        return MovingInk.place(new Vector3f(points.getFloat(3 * point), points.getFloat(3 * point + 1), points.getFloat(3 * point + 2)));
    }

    private void movePoints(Matrix4f[] moves, float right, float left) {
        int count = pointWays.size();
        if (moved.length < 3 * count) {
            moved = new float[3 * count];
        }
        float[] from = points.elements();
        float[] share = shares.elements();
        float[] push = pushes.elements();
        for (int i = 0; i < count; i++) {
            float px = from[3 * i];
            float py = from[3 * i + 1];
            float pz = from[3 * i + 2];
            int way = pointWays.getInt(i);
            float x = 0;
            float y = 0;
            float z = 0;
            if (way == HANGS) {
                pz -= right * push[2 * i] + left * push[2 * i + 1];
                for (int k = 0; k < CLOTH; k++) {
                    float part = share[CLOTH * i + k];
                    if (part != 0) {
                        Matrix4f m = moves[k];
                        x += part * (m.m00() * px + m.m10() * py + m.m20() * pz + m.m30());
                        y += part * (m.m01() * px + m.m11() * py + m.m21() * pz + m.m31());
                        z += part * (m.m02() * px + m.m12() * py + m.m22() * pz + m.m32());
                    }
                }
            } else {
                Matrix4f m = moves[CLOTH + way];
                x = m.m00() * px + m.m10() * py + m.m20() * pz + m.m30();
                y = m.m01() * px + m.m11() * py + m.m21() * pz + m.m31();
                z = m.m02() * px + m.m12() * py + m.m22() * pz + m.m32();
            }
            moved[3 * i] = x;
            moved[3 * i + 1] = y;
            moved[3 * i + 2] = z;
        }
    }

    /** A normal that hangs is turned by each thing the cloth follows, and mixed at each corner; the others only once. */
    private void turnNormals(Matrix4f[] moves) {
        int count = normalWays.size();
        if (turned.length < 3 * CLOTH * count) {
            turned = new float[3 * CLOTH * count];
        }
        Matrix3f[] turns = new Matrix3f[moves.length];
        // the scale of the place is not for normals, but it is the same on all sides: length is put right after
        for (int i = 0; i < moves.length; i++) {
            turns[i] = new Matrix3f(moves[i]);
        }
        Vector3f normal = new Vector3f();
        for (int i = 0; i < count; i++) {
            int way = normalWays.getInt(i);
            for (int k = 0; k < (way == HANGS ? CLOTH : 1); k++) {
                normal.set(normals.getFloat(3 * i), normals.getFloat(3 * i + 1), normals.getFloat(3 * i + 2)).mul(turns[way == HANGS ? k : CLOTH + way]).normalize();
                turned[3 * (CLOTH * i + k)] = normal.x;
                turned[3 * (CLOTH * i + k) + 1] = normal.y;
                turned[3 * (CLOTH * i + k) + 2] = normal.z;
            }
        }
    }
}
