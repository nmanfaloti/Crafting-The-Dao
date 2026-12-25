package net.ctd.ctdmod.client.forge.weapon;

import net.minecraft.util.Mth;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * What the plain weapons of the lowest rank share: the look of the blocks of the game, without their pixels. Few big pieces with cut corners,
 * each face of a single color, and the light of a block: the shader gives it to each side.
 */
abstract class PlainWeapon extends Relique {
    /** Their own kind of surface for the shader, with its own matters. */
    private static final int SURFACE = 12;
    static final int STEEL = 0, EDGE = 1, IRON = 2, BRASS = 3, LEATHER = 4, WOOD = 5, WOOL = 6;
    private static final int RANK = 0;
    private static final float NOTHING = 1e-14f;
    /** What is a little in the shade, and what is a little more in the light. */
    static final float DARK = 0.80f, LIGHT = 1.14f;

    /** Told to the shader for what comes next: the color gets darker below 1, lighter above, up to 2. */
    float tone = 1;

    PlainWeapon() {
        super(RANK);
    }

    /** Joins lines of points by flat faces. */
    void surface(int matter, Vector3f[][] lines) {
        matiere = matter;
        motifs = 0;
        for (int i = 0; i + 1 < lines.length; i++) {
            for (int j = 0; j + 1 < lines[i].length; j++) {
                Vector3f[] corners = {lines[i][j], lines[i + 1][j], lines[i + 1][j + 1], lines[i][j + 1]};
                Vector3f normal = new Vector3f(corners[2]).sub(corners[0]).cross(new Vector3f(corners[3]).sub(corners[1]));
                if (normal.lengthSquared() > NOTHING) {
                    normal.normalize();
                    quad(SURFACE, tone, corners, new Vector3f[] {normal, normal, normal, normal}, new float[8]);
                }
            }
        }
        matiere = 0;
    }

    /** Along {@code y}, where a piece is this wide and this deep: half sizes, and how much of its corners is cut. */
    record Slice(float y, float wide, float deep, float cut) {
    }

    static Slice slice(float y, float wide, float deep, float cut) {
        return new Slice(y, wide, deep, cut);
    }

    void piece(int matter, Slice... slices) {
        piece(matter, new Matrix4f(), slices);
    }

    /** A solid piece with eight sides, closed at both ends. */
    void piece(int matter, Matrix4f place, Slice... slices) {
        Vector3f[][] lines = new Vector3f[slices.length + 2][];
        for (int i = 0; i < slices.length; i++) {
            lines[i + 1] = outline(place, slices[i], 1);
        }
        lines[0] = outline(place, slices[0], 0);
        lines[slices.length + 1] = outline(place, slices[slices.length - 1], 0);
        surface(matter, lines);
    }

    private static Vector3f[] outline(Matrix4f place, Slice slice, float size) {
        float x = slice.wide * size;
        float z = slice.deep * size;
        float a = x - slice.cut * size;
        float b = z - slice.cut * size;
        float[][] corners = {{x, -b}, {x, b}, {a, z}, {-a, z}, {-x, b}, {-x, -b}, {-a, -z}, {a, -z}, {x, -b}};
        Vector3f[] points = new Vector3f[corners.length];
        for (int i = 0; i < corners.length; i++) {
            points[i] = place.transformPosition(new Vector3f(corners[i][0], slice.y, corners[i][1]));
        }
        return points;
    }

    /** A block with cut corners, from its middle and its half sizes. */
    void block(int matter, float x, float y, float z, float wide, float tall, float deep, float cut) {
        piece(matter, new Matrix4f().translation(x, y, z), slice(-tall, wide - cut, deep - cut, cut / 2), slice(-tall + cut, wide, deep, cut),
                slice(tall - cut, wide, deep, cut), slice(tall, wide - cut, deep - cut, cut / 2));
    }

    /** Turns of a strap around a handle, one light and one dark. */
    void wound(int matter, float low, float high, int turns, float wide, float deep) {
        float tall = (high - low) / turns;
        float cut = wide * 0.45f;
        for (int i = 0; i < turns; i++) {
            float y = low + i * tall;
            tone = i % 2 == 0 ? DARK : LIGHT;
            piece(matter, slice(y, wide * 0.88f, deep * 0.88f, cut), slice(y + 0.25f * tall, wide, deep, cut), slice(y + 0.75f * tall, wide, deep, cut),
                    slice(y + tall, wide * 0.88f, deep * 0.88f, cut));
        }
        tone = 1;
    }

    /** Where a blade is this wide and this thick: half sizes; {@code groove}: what is left of its thickness in the middle. */
    record Section(float y, float wide, float thick, float groove) {
    }

    static Section section(float y, float wide, float thick, float groove) {
        return new Section(y, wide, thick, groove);
    }

    /** Parts of the half width of a blade: from the edge to the flat, and from the flat to the groove. */
    private static final float BEVEL = 0.62f, GROOVE = 0.26f;

    /** A blade with two edges: bright bevels, flats, and a dark groove or a ridge in the middle. One half is a little in the shade. */
    void blade(Section... sections) {
        for (int side = -1; side <= 1; side += 2) {
            for (int face = -1; face <= 1; face += 2) {
                Vector3f[][] lines = new Vector3f[4][sections.length];
                for (int i = 0; i < sections.length; i++) {
                    Section s = sections[i];
                    lines[0][i] = v(side * s.wide, s.y, 0);
                    lines[1][i] = v(side * s.wide * BEVEL, s.y, face * s.thick);
                    lines[2][i] = v(side * s.wide * GROOVE, s.y, face * s.thick);
                    lines[3][i] = v(0, s.y, face * s.thick * s.groove);
                }
                tone = side < 0 ? 1 : 0.90f;
                surface(EDGE, new Vector3f[][] {lines[0], lines[1]});
                surface(STEEL, new Vector3f[][] {lines[1], lines[2]});
                tone = side < 0 ? 0.86f : 0.76f;
                surface(STEEL, new Vector3f[][] {lines[2], lines[3]});
            }
        }
        tone = 1;
    }

    /** A lock of wool that hangs, from its root to its end, square and pointed. */
    void lock(Vector3f root, Vector3f belly, Vector3f end, float wide) {
        Vector3f[] places = {root, belly, end};
        float[] sizes = {0.7f * wide, wide, 0.25f * wide};
        Vector3f[][] lines = new Vector3f[places.length + 1][5];
        for (int i = 0; i <= places.length; i++) {
            Vector3f at = places[Math.min(i, places.length - 1)];
            float size = i == places.length ? 0 : sizes[i];
            for (int j = 0; j < 5; j++) {
                float turn = Mth.HALF_PI * j + Mth.PI / 4;
                lines[i][j] = new Vector3f(at).add(size * Mth.cos(turn), 0, size * Mth.sin(turn));
            }
        }
        surface(WOOL, lines);
    }
}
