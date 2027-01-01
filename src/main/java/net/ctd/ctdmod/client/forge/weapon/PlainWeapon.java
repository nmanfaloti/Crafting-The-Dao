package net.ctd.ctdmod.client.forge.weapon;

import java.util.Map;
import java.util.function.Function;

import net.minecraft.util.Mth;
import org.joml.Vector3f;

/** What the sculpted weapons share: sober matters, and surfaces given as grids of points whose edges stay sharp and curves smooth. */
abstract class PlainWeapon extends Relique {
    /** Their own kind of surface for the shader, with its own matters. */
    private static final int SURFACE = 12;
    static final int STEEL = 0, EDGE = 1, IRON = 2, BRASS = 3, LEATHER = 4, WOOD = 5, CORD = 6, HAIR = 7, LACQUER = 8;
    /** Matters of any colour, to give to {@link #dyed}: varnish, wound silk, loose threads, metal, jade, what shines by itself, cloth or paper, clear stones, wood, and clear stones where Qi moves. */
    static final int PAINT = 9, SILK = 10, TRESS = 11, METAL = 12, JADE = 13, GLOW = 14, CLOTH = 15, GEM = 16, TIMBER = 17, SPIRIT_GEM = 18;
    /** A matter is told with its colour above it. */
    private static final int KINDS = 8;
    private static final int RANK = 0;
    /** Two faces that turn less than this from each other are one curved surface: cosine. */
    private static final float SMOOTH = 0.80f;
    private static final float NOTHING = 1e-14f;

    /** Told to the shader for what comes next: leather and hair get darker below 1, lighter above, up to 2. */
    float tone = 1;

    /** Whether the grain of the matter goes up the weapon, whatever the shape of its piece. */
    boolean level;
    /** What some of the usual matters are replaced with. */
    private final Map<Integer, Integer> instead;

    PlainWeapon() {
        this(Map.of());
    }

    PlainWeapon(Map<Integer, Integer> instead) {
        super(RANK);
        this.instead = instead;
    }

    /** One of the matters of any colour, in this one. The shader is told it on 16 bits. */
    static int dyed(int matter, int rgb) {
        return matter | ((rgb >> 19 & 31) << 11 | (rgb >> 10 & 63) << 5 | rgb >> 3 & 31) << KINDS;
    }

    /** A point at a height and an angle, or along and across. */
    interface Shape {
        Vector3f at(float along, float across);
    }

    static Vector3f[][] grid(int rows, int columns, Shape shape) {
        Vector3f[][] points = new Vector3f[rows + 1][columns + 1];
        for (int i = 0; i <= rows; i++) {
            for (int j = 0; j <= columns; j++) {
                points[i][j] = shape.at((float) i / rows, (float) j / columns);
            }
        }
        return points;
    }

    /** Draws a grid; {@code round} when its last column is its first one. The shader is told places in blocks, along and across. */
    void surface(int matter, Vector3f[][] points, boolean round) {
        surface(matter, points, round, lengths(points));
    }

    /** @param along what the shader is told of each row */
    void surface(int matter, Vector3f[][] points, boolean round, float[] along) {
        int rows = points.length - 1;
        int columns = points[0].length - 1;
        Vector3f[][] normals = new Vector3f[rows][columns];
        for (int i = 0; i < rows; i++) {
            for (int j = 0; j < columns; j++) {
                normals[i][j] = new Vector3f(points[i + 1][j + 1]).sub(points[i][j]).cross(new Vector3f(points[i + 1][j]).sub(points[i][j + 1]));
            }
        }
        float[] across = widths(points);
        int worn = instead.getOrDefault(matter, matter);
        int dye = worn >> KINDS;
        matiere = worn & (1 << KINDS) - 1;
        motifs = matiere < PAINT ? 0 : dye & 255;
        float told = matiere < PAINT ? tone : ((dye >> 8) + 0.5f) / 127.5f;
        for (int i = 0; i < rows; i++) {
            for (int j = 0; j < columns; j++) {
                if (normals[i][j].lengthSquared() < NOTHING) {
                    continue;
                }
                Vector3f[] corners = new Vector3f[4];
                Vector3f[] shades = new Vector3f[4];
                float[] uv = new float[8];
                for (int c = 0; c < 4; c++) {
                    int row = i + (c == 1 || c == 2 ? 1 : 0);
                    int column = j + (c >= 2 ? 1 : 0);
                    corners[c] = points[row][column];
                    shades[c] = shade(normals, i, j, row, column, round);
                    uv[2 * c] = level ? points[row][column].x : across[column];
                    uv[2 * c + 1] = level ? points[row][column].y : along[row];
                }
                quad(SURFACE, told, corners, shades, uv);
            }
        }
        matiere = 0;
        motifs = 0;
    }

    /** Normal of a face at one of its corners: with its neighbours, as far as they go on with it. */
    private static Vector3f shade(Vector3f[][] normals, int face, int side, int row, int column, boolean round) {
        int columns = normals[0].length;
        Vector3f own = new Vector3f(normals[face][side]).normalize();
        Vector3f sum = new Vector3f();
        for (int i = Math.max(0, row - 1); i <= Math.min(normals.length - 1, row); i++) {
            for (int k = column - 1; k <= column; k++) {
                if (!round && (k < 0 || k >= columns)) {
                    continue;
                }
                Vector3f other = normals[i][Math.floorMod(k, columns)];
                if (other.lengthSquared() >= NOTHING && new Vector3f(other).normalize().dot(own) > SMOOTH) {
                    sum.add(other);
                }
            }
        }
        return sum.lengthSquared() < NOTHING ? own : sum.normalize();
    }

    private static float[] lengths(Vector3f[][] points) {
        int middle = points[0].length / 2;
        float[] along = new float[points.length];
        for (int i = 1; i < points.length; i++) {
            along[i] = along[i - 1] + points[i][middle].distance(points[i - 1][middle]);
        }
        return along;
    }

    private static float[] widths(Vector3f[][] points) {
        Vector3f[] row = points[points.length / 2];
        float[] across = new float[row.length];
        for (int j = 1; j < row.length; j++) {
            across[j] = across[j - 1] + row[j].distance(row[j - 1]);
        }
        return across;
    }

    // ------------------------------------------------------------------ usual pieces

    /** Turned on a lathe around the handle; {@code shape} is made of heights and radii, {@code flat} tells its depth for a width of 1. */
    void turned(int matter, int sides, float flat, float... shape) {
        surface(matter, grid(shape.length / 2 - 1, sides, (along, across) -> {
            int row = Math.round(along * (shape.length / 2 - 1));
            float angle = Mth.TWO_PI * across;
            float radius = shape[2 * row + 1];
            return v(radius * Mth.cos(angle), shape[2 * row], flat * radius * Mth.sin(angle));
        }), true);
    }

    /** Cord or strap wound tight around a handle: {@code radius} at each height, {@code relief} of its turns. */
    void wound(int matter, float low, float high, int turns, int sides, float flat, float relief, Function<Float, Float> radius) {
        int steps = 4;
        int rows = turns * steps;
        float[] along = new float[rows + 1];
        for (int i = 0; i <= rows; i++) {
            along[i] = (float) i / steps;
        }
        surface(matter, grid(rows, sides, (k, across) -> {
            float angle = Mth.TWO_PI * across;
            float r = radius.apply(k) + relief * Mth.abs(Mth.sin(Mth.PI * k * turns));
            return v(r * Mth.cos(angle), Mth.lerp(k, low, high), flat * r * Mth.sin(angle));
        }), true, along);
    }

    /** A sheet of metal: the grid is its outside, its rim goes down to what it covers. */
    void sheet(int matter, Vector3f[][] outside, float thick) {
        int rows = outside.length;
        int columns = outside[0].length;
        Vector3f[][] whole = new Vector3f[rows + 2][columns + 2];
        for (int i = 0; i < rows + 2; i++) {
            for (int j = 0; j < columns + 2; j++) {
                int row = Mth.clamp(i - 1, 0, rows - 1);
                int column = Mth.clamp(j - 1, 0, columns - 1);
                whole[i][j] = new Vector3f(outside[row][column]);
                if (row != i - 1 || column != j - 1) {
                    Vector3f down = new Vector3f(outside[Math.min(rows - 1, row + 1)][column]).sub(outside[Math.max(0, row - 1)][column])
                            .cross(new Vector3f(outside[row][Math.min(columns - 1, column + 1)]).sub(outside[row][Math.max(0, column - 1)]));
                    whole[i][j].add(down.normalize().mul(thick));
                }
            }
        }
        surface(matter, whole, false);
    }

    /** A smooth line through places. */
    static Vector3f[] line(int steps, Vector3f... places) {
        int last = places.length - 1;
        return ligne(steps, u -> {
            int i = Math.min(last - 1, (int) (u * last));
            float t = u * last - i;
            Vector3f from = places[i];
            Vector3f to = places[i + 1];
            Vector3f before = i > 0 ? places[i - 1] : new Vector3f(from).mul(2).sub(to);
            Vector3f after = i + 2 <= last ? places[i + 2] : new Vector3f(to).mul(2).sub(from);
            return v(Mth.catmullrom(t, before.x, from.x, to.x, after.x), Mth.catmullrom(t, before.y, from.y, to.y, after.y), Mth.catmullrom(t, before.z, from.z, to.z, after.z));
        });
    }

    /**
     * What surrounds a line: at each of its places, an ellipse or a part of it.
     *
     * @param away where the middle of the part looks at each place, @param wide and @param deep half sizes, @param open half angle of the part
     */
    static Vector3f[][] around(Vector3f[] line, Function<Vector3f, Vector3f> away, Function<Float, Float> wide, Function<Float, Float> deep, int sides, float open) {
        int last = line.length - 1;
        boolean closed = line[0].distance(line[last]) < 1e-5f;
        Vector3f[][] points = new Vector3f[last + 1][sides + 1];
        for (int i = 0; i <= last; i++) {
            Vector3f ahead = new Vector3f(line[i < last ? i + 1 : closed ? 1 : last]).sub(line[i > 0 ? i - 1 : closed ? last - 1 : 0]).normalize();
            Vector3f up = away.apply(line[i]);
            up = new Vector3f(up).sub(new Vector3f(ahead).mul(up.dot(ahead))).normalize();
            Vector3f side = new Vector3f(ahead).cross(up);
            float k = (float) i / last;
            for (int j = 0; j <= sides; j++) {
                float angle = open * (2f * j / sides - 1);
                points[i][j] = new Vector3f(line[i]).add(new Vector3f(side).mul(wide.apply(k) * Mth.sin(angle))).add(new Vector3f(up).mul(deep.apply(k) * Mth.cos(angle)));
            }
        }
        return points;
    }

    /** A full round piece along a line, its ends closed when its sizes come to nothing. */
    void round(int matter, Vector3f[] line, Function<Vector3f, Vector3f> away, Function<Float, Float> wide, Function<Float, Float> deep, int sides) {
        surface(matter, around(line, away, wide, deep, sides, Mth.PI), true);
    }

    /** A thin thread or bar of one size. */
    void thread(int matter, float radius, int sides, Vector3f... line) {
        round(matter, line, at -> v(0.31, 0.17, 0.93), k -> radius, k -> radius, sides);
    }

    /** Any egg. */
    void bead(int matter, Vector3f at, float wide, float tall, float deep) {
        surface(matter, grid(12, 18, (k, across) -> {
            float lean = Mth.PI * k;
            float angle = Mth.TWO_PI * across;
            return v(at.x + wide * Mth.sin(lean) * Mth.cos(angle), at.y - tall * Mth.cos(lean), at.z + deep * Mth.sin(lean) * Mth.sin(angle));
        }), true);
    }

    /** A stone in its setting, on a face that looks towards {@code front} along z. */
    void stone(int stone, int setting, Vector3f at, int front, float wide, float tall) {
        bead(stone, at, wide, tall, 0.62f * Math.min(wide, tall));
        Vector3f[] ring = ligne(36, k -> v(at.x + 1.06f * wide * Mth.cos(Mth.TWO_PI * k), at.y + 1.06f * tall * Mth.sin(Mth.TWO_PI * k), at.z));
        round(setting, ring, any -> v(0, 0, 1), k -> 0.0030f, k -> 0.0042f, 8);
        for (int i = 0; i < 4; i++) {
            float angle = Mth.HALF_PI * (i + 0.5f);
            bead(setting, v(at.x + 1.02f * wide * Mth.cos(angle), at.y + 1.02f * tall * Mth.sin(angle), at.z + front * 0.0032f), 0.0030f, 0.0030f, 0.0030f);
        }
    }

    /** Head of a rivet, looking away from what it holds. */
    void rivetHead(int matter, Vector3f at, Vector3f away, float radius) {
        Vector3f side = new Vector3f(away).cross(Math.abs(away.y) > 0.9f ? v(1, 0, 0) : v(0, 1, 0)).normalize();
        Vector3f up = new Vector3f(side).cross(away).normalize();
        surface(matter, grid(3, 10, (k, across) -> {
            float lean = Mth.HALF_PI * k;
            float angle = Mth.TWO_PI * across;
            return new Vector3f(at).add(new Vector3f(side).mul(radius * Mth.cos(lean) * Mth.cos(angle))).add(new Vector3f(up).mul(radius * Mth.cos(lean) * Mth.sin(angle)))
                    .add(new Vector3f(away).mul(0.7f * radius * Mth.sin(lean)));
        }), true);
    }

    /** Half of a blade section, from an edge to the ridge: part of the half width, then thickness for a ridge of 1. The flats are a little hollow. */
    static final float[][] BLADE = {{1, 0}, {0.80f, 0.46f}, {0.42f, 0.60f}, {0, 1}};

    /** A blade with two edges and a sharp ridge in the middle of each side, along {@code y}. */
    void doubleEdged(float low, float high, int rows, Function<Float, Float> halfWidth, float ridge) {
        doubleEdged(low, high, rows, halfWidth, ridge, thinned(halfWidth));
    }

    /** As thick as at its base, until it is narrower than most of it. */
    static Function<Float, Float> thinned(Function<Float, Float> halfWidth) {
        return k -> Math.min(1, halfWidth.apply(k) / (0.6f * halfWidth.apply(0f)));
    }

    /** @param thinner what is left of the ridge at each height */
    void doubleEdged(float low, float high, int rows, Function<Float, Float> halfWidth, float ridge, Function<Float, Float> thinner) {
        for (int part = 0; part + 1 < BLADE.length; part++) {
            for (int side = 0; side < 4; side++) {
                int right = side % 2 * 2 - 1;
                int front = side / 2 * 2 - 1;
                int at = part;
                surface(part == 0 ? EDGE : STEEL, grid(rows, 1, (k, across) -> {
                    float[] point = BLADE[at + Math.round(across)];
                    float wide = halfWidth.apply(k);
                    float thick = ridge * thinner.apply(k);
                    return v(right * point[0] * wide, Mth.lerp(k, low, high), front * point[1] * thick);
                }), false);
            }
        }
    }

    /**
     * A blade with one edge, from its back to its edge, both told by as many places from the handle to the point.
     *
     * @param ridge half of its thickness, @param ridgeAt where it is the thickest, from the back at 0 to the edge at 1
     * @param sharpAt where the sharpened part begins, at each height, @param hollow what is left of the thickness there
     */
    void singleEdged(Vector3f[] back, Vector3f[] edge, float ridge, float ridgeAt, Function<Float, Float> sharpAt, float hollow) {
        int rows = back.length - 1;
        float whole = back[0].distance(edge[0]);
        for (int part = 0; part < 4; part++) {
            for (int front = -1; front <= 1; front += 2) {
                int at = part;
                int side = front;
                surface(part == 3 ? EDGE : STEEL, grid(rows, 1, (k, across) -> {
                    int row = Math.round(k * rows);
                    float sharp = sharpAt.apply(k);
                    float[] places = {0, 0.07f, ridgeAt, sharp, 1};
                    float[] thick = {0, 0.72f, 1, hollow * (1 - sharp) / (1 - ridgeAt), 0};
                    int point = at + Math.round(across);
                    float thinner = Math.min(1, back[row].distance(edge[row]) / (0.6f * whole));
                    return new Vector3f(back[row]).lerp(edge[row], places[point]).add(0, 0, side * ridge * thick[point] * thinner);
                }), false);
            }
        }
    }

    /** Cord wound around any line, which goes through its turns. */
    void bound(Vector3f[] line, Function<Vector3f, Vector3f> away, float wide, float deep, int turns, float relief) {
        float[] along = new float[line.length];
        for (int i = 0; i < along.length; i++) {
            along[i] = (float) turns * i / (along.length - 1);
        }
        Function<Float, Float> turn = k -> relief * Mth.abs(Mth.sin(Mth.PI * k * turns));
        surface(CORD, around(line, away, k -> wide + turn.apply(k), k -> deep + turn.apply(k), 16, Mth.PI), true, along);
    }

    /** Red threads held by a bead under a tie. */
    void tassel(Vector3f tie, Vector3f knot, float length, int threads) {
        thread(HAIR, 0.0042f, 6, line(8, tie, new Vector3f(tie).lerp(knot, 0.45f).add(0.004f, 0, 0), knot));
        Function<Float, Float> bead = k -> 0.0125f * Mth.sqrt(Math.max(0, 1 - (2 * k - 1) * (2 * k - 1)));
        round(HAIR, line(8, new Vector3f(knot).add(0, 0.012f, 0), new Vector3f(knot).add(0, -0.016f, 0)), at -> v(0, 0, 1), bead, bead, 10);
        for (int i = 0; i < threads; i++) {
            float angle = i * 2.4f;
            Vector3f out = v(Mth.cos(angle), 0, Mth.sin(angle)).mul(Mth.sqrt((i + 0.5f) / threads));
            float hangs = length * (1 + 0.13f * alea(i));
            Vector3f top = new Vector3f(knot).add(0, -0.010f, 0);
            round(HAIR, line(5, new Vector3f(top).add(new Vector3f(out).mul(0.005f)), new Vector3f(top).add(new Vector3f(out).mul(0.013f)).add(0, -0.4f * hangs, 0),
                    new Vector3f(top).add(new Vector3f(out).mul(0.016f)).add(0, -hangs, 0)), at -> v(0.1, 0, 1), k -> 0.0032f * (1 - 0.5f * k), k -> 0.0032f * (1 - 0.5f * k), 4);
        }
    }

    /** A bush of horsehair tied around a shaft of the given radius. */
    void horsehair(float tie, float shaft, float length, int hairs) {
        wound(CORD, tie - 0.014f, tie + 0.012f, 3, 18, 1, 0.003f, k -> shaft + 0.0080f);
        for (int i = 0; i < hairs; i++) {
            float angle = i * 2.39996f;
            float inside = (float) (i % 3) / 2;                                    // three layers, the outer one shorter
            float hangs = length * (1 - 0.16f * inside) * (0.90f + 0.16f * alea(i));
            float swell = shaft + 0.0145f + 0.026f * inside + 0.006f * alea(i + 50);
            float drift = angle + 0.35f * (alea(i + 90) - 0.5f);
            Vector3f root = v((shaft + 0.0035f) * Mth.cos(angle), tie, (shaft + 0.0035f) * Mth.sin(angle));
            Vector3f belly = v(swell * Mth.cos(angle), tie - 0.40 * hangs, swell * Mth.sin(angle));
            Vector3f end = v(0.82 * swell * Mth.cos(drift), tie - hangs, 0.82 * swell * Mth.sin(drift));
            tone = 0.65f + 0.7f * alea(i + 130);
            round(HAIR, line(9, root, belly, end), at -> v(at.x, 0, at.z), k -> 0.0078f * (1 - 0.86f * k * k), k -> 0.0042f * (1 - 0.8f * k), 4);
        }
        tone = 1;
    }
}
