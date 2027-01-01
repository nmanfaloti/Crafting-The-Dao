package net.ctd.ctdmod.client.sect;

import java.util.List;
import java.util.OptionalInt;

import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import com.google.gson.JsonArray;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import it.unimi.dsi.fastutil.floats.FloatArrayList;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;

/**
 * The faces of a piece of an outfit, that follow a body. Limbs are cut at their elbow or knee; what hangs under the waist goes with the legs,
 * so that they do not come through it.
 */
final class OutfitPiece {
    /** In the files: the part, its shine, four corners, its place in the picture, and what it floats with, if it does. */
    private static final int CORNERS = 2;
    private static final int PLACE = CORNERS + 12;
    private static final int FLOATS = PLACE + 4;
    /** The shines: as the light of the world shows it, glowing, under ink that moves, or hair, that takes its colour from who wears it. */
    private static final int GLOWS = 1;
    private static final int INKED = 2;
    private static final int HAIR = 3;
    /** The hair of whoever has none of their own to show. */
    private static final int DARK_HAIR = 0xFF2E2833;
    /** Hair is painted in this grey in the files, lighter and darker locks around it. The same number is in {@code export.py}. */
    private static final float HAIR_GREY = 185;
    /** For what is sewn on the body. */
    private static final int FIXED = -1;
    /** From the ground to the neck, in pixels. */
    private static final float NECK = 24;
    /** A shin or a forearm goes on this far in the other half of its limb, a little thinner, to leave no hole when it bends. In pixels. */
    private static final float OVERLAP = 2;
    private static final float THINNER = 0.03f;
    /** Cloth under the waist is made of pieces no longer than this, in pixels, to bend. */
    private static final float SUPPLE = 3;
    /** Where, from the neck, cloth starts to go with the legs, and where it does all the way; the same for the shins. In pixels. */
    private static final float WAIST = 11.5f;
    private static final float HIPS = 14.5f;
    private static final float KNEES = 18.5f;
    private static final float CALVES = 21.5f;
    /** A knee that bends pushes the cloth before it: how far, over how much of the leg around it, from which depth of the body. In pixels. */
    private static final float PUSH = 1.6f;
    private static final float PUSHED = 5;
    private static final float KNEE = 18.5f;
    private static final float BEFORE = -2;
    /** How far from the middle cloth goes with one leg only, in pixels. */
    private static final float ONE_LEG = 2.5f;
    /** A cape hangs behind the legs: from how far it starts to follow them less, how far it does the least, and how much it does then. */
    private static final float BEHIND = 3.5f;
    private static final float FAR_BEHIND = 6;
    private static final float LOOSE = 0.35f;
    /** Followed instead of a joint by what hangs, and by a cape that is lifted in one piece. */
    private static final int HANGS = -1;
    private static final int CAPE = -2;

    private final FloatArrayList points = new FloatArrayList();
    private final FloatArrayList pictures = new FloatArrayList();
    private final FloatArrayList normals = new FloatArrayList();
    /** For each face: its shine. */
    private final IntArrayList shines = new IntArrayList();
    /** For each face: which of {@link #floats} moves it, or {@link #FIXED}. */
    private final IntArrayList moved = new IntArrayList();
    private final List<OutfitFloat> floats;
    @Nullable
    private final OutfitCape cape;
    /** For each point: the joint it follows, {@link #HANGS} or {@link #CAPE}. */
    private final IntArrayList follows = new IntArrayList();
    private final Vector3f low = new Vector3f(Float.MAX_VALUE);
    private final Vector3f high = new Vector3f(-Float.MAX_VALUE);

    OutfitPiece(JsonArray faces, float size, List<OutfitFloat> floats, @Nullable OutfitCape cape) {
        this.floats = floats;
        this.cape = cape;
        for (var each : faces) {
            JsonArray face = each.getAsJsonArray();
            Vector3f[] corners = new Vector3f[4];
            for (int i = 0; i < corners.length; i++) {
                int at = CORNERS + 3 * i;
                corners[i] = new Vector3f(face.get(at).getAsFloat(), NECK - face.get(at + 1).getAsFloat(), face.get(at + 2).getAsFloat());
                low.min(corners[i]);
                high.max(corners[i]);
            }
            float u = face.get(PLACE).getAsFloat() / size;
            float v = face.get(PLACE + 1).getAsFloat() / size;
            float[] picture = {u, v, u + face.get(PLACE + 2).getAsFloat() / size, v + face.get(PLACE + 3).getAsFloat() / size};
            Joint joint = Joint.PARTS[face.get(0).getAsInt()];
            boolean isFloating = face.size() > FLOATS;
            Face sewn = new Face(corners, picture, face.get(1).getAsInt(), isFloating ? face.get(FLOATS).getAsInt() : FIXED);
            if (isFloating) {
                keep(sewn, joint.ordinal(), 0);
            } else if (cape != null && joint == Joint.CHEST && cape.holds(corners)) {
                keep(sewn, CAPE, 0);
            } else {
                add(sewn, joint);
            }
        }
    }

    /** Four corners from the top left, clockwise, and the left, top, right and bottom of its picture. */
    private record Face(Vector3f[] corners, float[] picture, int shine, int floating) {
        /** What is between two shares of it, from its left and from its top. */
        Face part(float left, float top, float right, float bottom) {
            return new Face(new Vector3f[] {at(left, top), at(right, top), at(right, bottom), at(left, bottom)},
                    new float[] {Mth.lerp(left, picture[0], picture[2]), Mth.lerp(top, picture[1], picture[3]), Mth.lerp(right, picture[0], picture[2]), Mth.lerp(bottom, picture[1], picture[3])}, shine, floating);
        }

        private Vector3f at(float x, float y) {
            return new Vector3f(corners[0]).lerp(corners[1], x).lerp(new Vector3f(corners[3]).lerp(corners[2], x), y);
        }

        /** Towards the outside. Heights go down here, so that corners seen clockwise turn the other way: the second diagonal comes first. */
        Vector3f normal() {
            Vector3f normal = new Vector3f(corners[3]).sub(corners[1]).cross(new Vector3f(corners[2]).sub(corners[0]));
            return normal.lengthSquared() > 0 ? normal.normalize() : normal.set(0, -1, 0);
        }

        /** How much lower its bottom is than its top, and its right than its left. */
        float falls() {
            return (corners[3].y + corners[2].y - corners[0].y - corners[1].y) / 2;
        }

        float leans() {
            return (corners[1].y + corners[2].y - corners[0].y - corners[3].y) / 2;
        }

        float wide() {
            return corners[0].distance(corners[1]);
        }

        float tall() {
            return corners[0].distance(corners[3]);
        }

        /** What of it is between two heights, or nothing. */
        Face between(float from, float to) {
            boolean down = Math.abs(falls()) >= Math.abs(leans());
            float change = down ? falls() : leans();
            float start = (down ? corners[0].y + corners[1].y : corners[0].y + corners[3].y) / 2;
            if (Math.abs(change) < Mth.EPSILON) {
                return start >= from && start < to ? this : null;
            }
            float a = Mth.clamp((from - start) / change, 0, 1);
            float b = Mth.clamp((to - start) / change, 0, 1);
            float first = Math.min(a, b);
            float last = Math.max(a, b);
            return last - first < Mth.EPSILON ? null : down ? part(0, first, 1, last) : part(first, 0, last, 1);
        }
    }

    private void add(Face face, Joint joint) {
        if (joint == Joint.CHEST) {
            hang(face);
        } else if (joint.end() == joint) {
            keep(face, joint.ordinal(), 0);
        } else {
            Joint end = joint.end();
            Face upper = face.between(-Float.MAX_VALUE, end.y);
            Face lower = face.between(end.y - OVERLAP, Float.MAX_VALUE);
            if (upper != null) {
                keep(upper, joint.ordinal(), 0);
            }
            // what stops before the elbow belongs to the arm alone
            if (lower != null && face.between(end.y, Float.MAX_VALUE) != null) {
                keep(lower, end.ordinal(), upper == null ? 0 : THINNER);
            }
        }
    }

    private void hang(Face face) {
        float lowest = Math.max(Math.max(face.corners[0].y, face.corners[1].y), Math.max(face.corners[2].y, face.corners[3].y));
        if (lowest <= WAIST) {
            keep(face, Joint.CHEST.ordinal(), 0);
            return;
        }
        int across = Mth.ceil(face.wide() / SUPPLE);
        int down = Mth.ceil(face.tall() / SUPPLE);
        for (int i = 0; i < across; i++) {
            for (int j = 0; j < down; j++) {
                keep(face.part((float) i / across, (float) j / down, (i + 1f) / across, (j + 1f) / down), HANGS, 0);
            }
        }
    }

    private void keep(Face face, int joint, float inside) {
        Vector3f normal = face.normal();
        float[] p = face.picture;
        float[][] at = {{p[0], p[1]}, {p[2], p[1]}, {p[2], p[3]}, {p[0], p[3]}};
        for (int i = 0; i < 4; i++) {
            Vector3f corner = face.corners[i];
            points.add((corner.x - normal.x * inside) / 16);
            points.add((corner.y - normal.y * inside) / 16);
            points.add((corner.z - normal.z * inside) / 16);
            pictures.add(at[i][0]);
            pictures.add(at[i][1]);
            follows.add(joint);
        }
        normals.add(normal.x);
        normals.add(normal.y);
        normals.add(normal.z);
        shines.add(face.shine);
        moved.add(face.floating);
    }

    int faces() {
        return shines.size();
    }

    /** The middle of the piece on a body at rest, in blocks. */
    Vector3f middle() {
        return new Vector3f(low).add(high).div(2 * 16);
    }

    /** Its longest side, in blocks. */
    float longest() {
        Vector3f size = new Vector3f(high).sub(low);
        return Math.max(size.x, Math.max(size.y, size.z)) / 16;
    }

    /** All of it but what has ink over it. */
    void draw(PoseStack stack, VertexConsumer out, OutfitPose body, int light, int overlay, int color) {
        draw(stack, out, body, light, overlay, color, OptionalInt.empty());
    }

    /** @param hair its colour, if who wears this has some */
    void draw(PoseStack stack, VertexConsumer out, OutfitPose body, int light, int overlay, int color, OptionalInt hair) {
        draw(stack, out, body, light, overlay, color, overGrey(hair.orElse(DARK_HAIR)), false);
    }

    /** What has ink over it, if anything. To call last: another buffer is opened, and that of the rest may close. */
    void drawInked(PoseStack stack, MultiBufferSource buffers, ResourceLocation texture, OutfitPose body, int light, int overlay) {
        if (shines.contains(INKED)) {
            draw(stack, buffers.getBuffer(MovingInk.over(texture)), body, light, overlay, -1, -1, true);
        }
    }

    /** What gives this colour once it has gone over the grey of the files. Light hair comes out a little darker, but of the same hue. */
    private static int overGrey(int colour) {
        int red = FastColor.ARGB32.red(colour);
        int green = FastColor.ARGB32.green(colour);
        int blue = FastColor.ARGB32.blue(colour);
        float more = 255 / Math.max(HAIR_GREY, Math.max(red, Math.max(green, blue)));
        return FastColor.ARGB32.color(Math.round(red * more), Math.round(green * more), Math.round(blue * more));
    }

    private void draw(PoseStack stack, VertexConsumer out, OutfitPose body, int light, int overlay, int color, int hair, boolean inked) {
        PoseStack.Pose place = stack.last();
        Vector3f point = new Vector3f();
        Vector3f normal = new Vector3f();
        Matrix4f blend = new Matrix4f();
        Matrix4f[] moves = floats.stream().map(body::of).toArray(Matrix4f[]::new);
        Matrix4f lifted = cape == null ? null : cape.move(body);
        for (int face = 0; face < faces(); face++) {
            if (shines.getInt(face) == INKED != inked) {
                continue;
            }
            int shown = shines.getInt(face) == GLOWS ? LightTexture.FULL_BRIGHT : light;
            Matrix4f floating = moved.getInt(face) == FIXED ? null : moves[moved.getInt(face)];
            for (int i = 4 * face; i < 4 * face + 4; i++) {
                point.set(points.getFloat(3 * i), points.getFloat(3 * i + 1), points.getFloat(3 * i + 2));
                int tint = inked ? MovingInk.place(point) : shines.getInt(face) == HAIR ? hair : color;
                int joint = follows.getInt(i);
                Matrix4f move = joint == CAPE ? lifted : joint == HANGS ? hanging(body, point, blend) : body.of(Joint.ALL[joint]);
                normal.set(normals.getFloat(3 * face), normals.getFloat(3 * face + 1), normals.getFloat(3 * face + 2));
                if (floating != null) {
                    floating.transformPosition(point);
                    floating.transformDirection(normal);
                }
                move.transformPosition(point);
                move.transformDirection(normal).normalize();
                out.addVertex(place, point.x, point.y, point.z).setColor(tint).setUv(pictures.getFloat(2 * i), pictures.getFloat(2 * i + 1)).setOverlay(overlay).setLight(shown)
                        .setNormal(place, normal.x, normal.y, normal.z);
            }
        }
    }

    /** Between the chest and the legs, from one leg to the other. Moves the point where a knee pushes it. */
    private static Matrix4f hanging(OutfitPose body, Vector3f point, Matrix4f blend) {
        float legs = smooth(point.y * 16, WAIST, HIPS) * Mth.lerp(smooth(point.z * 16, BEHIND, FAR_BEHIND), 1, LOOSE);
        if (legs == 0) {
            return body.of(Joint.CHEST);
        }
        float shins = smooth(point.y * 16, KNEES, CALVES);
        float left = smooth(point.x * 16, -ONE_LEG, ONE_LEG);
        point.z -= Mth.lerp(left, body.bent(Joint.LEG_R), body.bent(Joint.LEG_L)) * PUSH / 16 * smooth(point.z * 16, 0, BEFORE) * (1 - smooth(Math.abs(point.y * 16 - KNEE), 0, PUSHED));
        blend.zero();
        add(blend, body.of(Joint.CHEST), 1 - legs);
        add(blend, body.of(Joint.LEG_R), legs * (1 - left) * (1 - shins));
        add(blend, body.of(Joint.SHIN_R), legs * (1 - left) * shins);
        add(blend, body.of(Joint.LEG_L), legs * left * (1 - shins));
        add(blend, body.of(Joint.SHIN_L), legs * left * shins);
        return blend;
    }

    private static void add(Matrix4f to, Matrix4f move, float share) {
        if (share > 0) {
            to.fma4x3(move, share);
        }
    }

    private static float smooth(float value, float from, float to) {
        return (float) Mth.smoothstep(Mth.clamp((value - from) / (to - from), 0, 1));
    }
}
