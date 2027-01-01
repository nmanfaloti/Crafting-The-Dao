package net.ctd.ctdmod.client.sect;

import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.OptionalInt;

import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

import com.google.gson.JsonArray;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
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
    /** The hair of whoever has none of their own to show. */
    private static final int DARK_HAIR = 0xFF2E2833;
    /** Hair is painted in this grey in the files, lighter and darker locks around it. The same number is in {@code export.py}. */
    private static final float HAIR_GREY = 185;
    /** From the ground to the neck, in pixels. */
    private static final float NECK = 24;
    /** A shin or a forearm goes on this far in the other half of its limb, a little thinner, to leave no hole when it bends. In pixels. */
    private static final float OVERLAP = 2;
    private static final float THINNER = 0.03f;
    /** Cloth under the waist is made of pieces no longer than this, in pixels, to bend. */
    private static final float SUPPLE = 3;
    /** From this far, in blocks, nobody sees how cloth bends between its ends. */
    private static final float FAR = 32;

    /** Cut to bend at the elbows, at the knees and under the waist, and with as few faces as there are in the file, for a body that stands. */
    private final OutfitMesh supple = new OutfitMesh();
    private final OutfitMesh plain = new OutfitMesh();
    /** Those that the graphics card has. */
    private final Map<OutfitMesh, OutfitBuffer> kept = new IdentityHashMap<>();
    private final List<OutfitFloat> floats;
    @Nullable
    private final OutfitCape cape;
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
            Face sewn = new Face(corners, picture, face.get(1).getAsInt(), isFloating ? face.get(FLOATS).getAsInt() : OutfitMesh.FIXED);
            if (isFloating) {
                keepWhole(sewn, joint.ordinal());
            } else if (cape != null && joint == Joint.CHEST && cape.holds(corners)) {
                keepWhole(sewn, OutfitMesh.CAPE);
            } else {
                add(sewn, joint);
            }
        }
        supple.done();
        plain.done();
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
            keepWhole(face, joint.ordinal());
        } else {
            keep(plain, face, joint.ordinal(), 0);
            Joint end = joint.end();
            Face upper = face.between(-Float.MAX_VALUE, end.y);
            Face lower = face.between(end.y - OVERLAP, Float.MAX_VALUE);
            if (upper != null) {
                keep(supple, upper, joint.ordinal(), 0);
            }
            // what stops before the elbow belongs to the arm alone
            if (lower != null && face.between(end.y, Float.MAX_VALUE) != null) {
                keep(supple, lower, end.ordinal(), upper == null ? 0 : THINNER);
            }
        }
    }

    private void hang(Face face) {
        float lowest = Math.max(Math.max(face.corners[0].y, face.corners[1].y), Math.max(face.corners[2].y, face.corners[3].y));
        if (lowest <= OutfitCloth.WAIST) {
            keepWhole(face, Joint.CHEST.ordinal());
            return;
        }
        keep(plain, face, OutfitMesh.HANGS, 0);
        int across = Mth.ceil(face.wide() / SUPPLE);
        int down = Mth.ceil(face.tall() / SUPPLE);
        for (int i = 0; i < across; i++) {
            for (int j = 0; j < down; j++) {
                keep(supple, face.part((float) i / across, (float) j / down, (i + 1f) / across, (j + 1f) / down), OutfitMesh.HANGS, 0);
            }
        }
    }

    private void keepWhole(Face face, int joint) {
        keep(supple, face, joint, 0);
        keep(plain, face, joint, 0);
    }

    private static void keep(OutfitMesh mesh, Face face, int joint, float inside) {
        Vector3f normal = face.normal();
        Vector3f[] corners = new Vector3f[4];
        for (int i = 0; i < corners.length; i++) {
            corners[i] = new Vector3f(normal).mul(-inside).add(face.corners[i]);
        }
        mesh.add(corners, normal, face.picture, face.shine, joint, face.floating);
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

    /** All of it but what has ink over it, with the others that the graphics card keeps, if it can: otherwise nothing is done. See {@link OutfitQueue#takes}. */
    boolean queue(PoseStack stack, ResourceLocation texture, OutfitPose body, int light, int overlay, int color, OptionalInt hair) {
        OutfitMesh mesh = mesh(stack, body);
        if (!mesh.canBeKept()) {
            return false;
        }
        OutfitQueue.add(new OutfitBuffer.Drawing(kept.computeIfAbsent(mesh, OutfitBuffer::new), texture, OutfitBuffer.rows(mesh.moves(stack.last(), body, floats, cape)),
                body.bent(Joint.LEG_R), body.bent(Joint.LEG_L), light, overlay, color, overGrey(hair.orElse(DARK_HAIR))));
        return true;
    }

    /** All of it but what has ink over it, the fastest way there is. */
    void draw(PoseStack stack, MultiBufferSource buffers, RenderType type, ResourceLocation texture, OutfitPose body, int light, int overlay) {
        if (!OutfitQueue.takes(buffers) || !queue(stack, texture, body, light, overlay, -1, OptionalInt.empty())) {
            draw(stack, buffers.getBuffer(type), body, light, overlay, -1);
        }
    }

    /** Frees the graphics card of it. */
    void forget() {
        kept.values().forEach(OutfitBuffer::close);
        kept.clear();
    }

    /** What has ink over it, if anything. To call last: another buffer is opened, and that of the rest may close. */
    void drawInked(PoseStack stack, MultiBufferSource buffers, ResourceLocation texture, OutfitPose body, int light, int overlay) {
        if (plain.has(OutfitMesh.INKED)) {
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

    /** The lightest one that shows this pose well. */
    private OutfitMesh mesh(PoseStack stack, OutfitPose body) {
        return body.hasStraightLimbs() && (body.isStanding() || stack.last().pose().getTranslation(new Vector3f()).length() > FAR) ? plain : supple;
    }

    private void draw(PoseStack stack, VertexConsumer out, OutfitPose body, int light, int overlay, int color, int hair, boolean inked) {
        mesh(stack, body).draw(stack.last(), out, body, floats, cape, light, overlay, color, hair, inked);
    }
}
