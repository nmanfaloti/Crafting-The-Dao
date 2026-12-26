package net.ctd.ctdmod.client.render.formation.fusion;

import it.unimi.dsi.fastutil.floats.FloatArrayList;
import it.unimi.dsi.fastutil.floats.FloatList;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.ints.IntList;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import org.joml.Vector3f;

/**
 * Makes a {@link LotusModel}: petals that bend along their length and across it, each a little different, with their
 * smooth shade in the colours of their corners.
 */
final class LotusGrower {
    /** Where the light comes from. */
    private static final Vector3f SUN = new Vector3f(-0.35f, 0.8f, 0.5f).normalize();

    /** The parts of the picture, in pixels of it. */
    private enum Skin {
        OUTER(0, 0, 256, 512),
        INNER(256, 0, 512, 512),
        LEAF(512, 0, 768, 512),
        STEM(776, 8, 824, 504),
        THREADS(832, 0, 1024, 192),
        PAD(0, 512, 512, 1024),
        SEEDS(512, 512, 768, 768);

        private static final float SIZE = 1024;
        private final float u0;
        private final float v0;
        private final float u1;
        private final float v1;

        Skin(int u0, int v0, int u1, int v1) {
            this.u0 = u0 / SIZE;
            this.v0 = v0 / SIZE;
            this.u1 = u1 / SIZE;
            this.v1 = v1 / SIZE;
        }
    }

    /** A surface, for places from 0 to 1 along it and across it. */
    private interface Surface {
        Vector3f at(float across, float along);
    }

    /** The colour of a surface, for the light it gets. */
    private interface Shade {
        int at(float across, float along, float light);
    }

    /**
     * Petals on a ring.
     *
     * @param radius of the ring
     * @param base   how much they go up at their base, in degrees
     * @param tip    the same at their tip
     * @param light  that they get
     * @param warmth of the light from the heart that shines through them
     */
    private record Ring(Skin skin, float height, int count, float turn, float radius, float length, float width,
            float base, float tip, float light, float warmth) {
    }

    // How a petal bends
    private static final float HOLLOW = 0.17f;
    private static final float TIP_START = 0.78f;
    private static final float TIP_CURL = 26;
    // How much petals differ from each other
    private static final float TURN_CHANGE = 0.07f;
    private static final float LENGTH_CHANGE = 0.09f;
    private static final float RISE_CHANGE = 7;
    private static final float LIGHT_CHANGE = 0.07f;
    /** Steps along a petal, to follow its bend. */
    private static final int STEPS = 24;
    /** Distance between two places that tell which way a surface looks. */
    private static final float TINY = 0.02f;
    private static final int SIDES = 12;
    private static final float STEM_BEND = 0.05f;
    /** Place and size of each leaf on the water, and how many and how large they are at each stage. */
    private static final float[][] PADS =
            {{2.5f, 1.9f, 0.85f}, {-2.45f, 1.75f, 0.95f}, {-2, -2.25f, 1.1f}, {2.3f, -2.1f, 1}, {0.2f, -2.95f, 0.8f}};
    private static final int[] PAD_COUNTS = {0, 2, 3, 4, 5};
    private static final float[] PAD_SIZES = {0.5f, 0.55f, 0.75f, 0.9f, 1};
    private static final float[] PAD_SPREADS = {0.75f, 0.75f, 0.75f, 1, 1};
    private static final float PAD_HEIGHT = 0.07f;

    private static final int QUAD_CORNERS = 4;

    private final FloatList corners = new FloatArrayList();
    private final IntList colors = new IntArrayList();
    private final int along;
    private final int across;
    private int petals;

    private LotusGrower(boolean isFar) {
        along = isFar ? 4 : 8;
        across = isFar ? 2 : 4;
    }

    static LotusModel grow(int stage, boolean isFar) {
        LotusGrower lotus = new LotusGrower(isFar);
        lotus.pads(stage);
        float heart = switch (stage) {
            case 1 -> lotus.pearl();
            case 2 -> lotus.shoot();
            case 3 -> lotus.bud();
            case 4 -> lotus.halfOpen();
            default -> lotus.bloom();
        };
        return new LotusModel(lotus.corners.toFloatArray(), lotus.colors.toIntArray(), heart);
    }

    // STAGES, which return the height of the heart

    private float pearl() {
        ring(new Ring(Skin.LEAF, 0.02f, 3, 0.55f, 0.1f, 1.15f, 0.55f, 28, 88, 1, 0));
        return 0.75f;
    }

    private float shoot() {
        stem(1.25f, 0.13f);
        ring(new Ring(Skin.INNER, 1.2f, 4, 0.4f, 0.03f, 0.75f, 0.46f, 50, 118, 1, 0));
        ring(new Ring(Skin.LEAF, 1.18f, 4, 0, 0.04f, 0.62f, 0.5f, 38, 108, 1, 0));
        ring(new Ring(Skin.LEAF, 0.02f, 3, 0.8f, 0.05f, 0.8f, 0.36f, 30, 70, 1, 0));
        return 1.6f;
    }

    private float bud() {
        float y = 1.55f;
        stem(y, 0.16f);
        ring(new Ring(Skin.OUTER, y, 6, 0.5f, 0.06f, 1.95f, 1.1f, 42, 118, 0.94f, 0));
        ring(new Ring(Skin.OUTER, y, 6, 0, 0.09f, 1.8f, 1.15f, 30, 118, 1, 0));
        ring(new Ring(Skin.LEAF, y - 0.05f, 5, 0.2f, 0.08f, 0.85f, 0.66f, 18, 78, 1, 0));
        return y + 0.9f;
    }

    private float halfOpen() {
        float y = 1.6f;
        stem(y, 0.17f);
        seeds(y + 0.12f, 0.34f, 0.4f);
        ring(new Ring(Skin.INNER, y + 0.05f, 6, 0.2f, 0.22f, 1.5f, 0.95f, 58, 104, 1, 0.16f));
        ring(new Ring(Skin.OUTER, y, 8, 0, 0.22f, 2.1f, 1.2f, 34, 88, 1, 0.1f));
        ring(new Ring(Skin.OUTER, y - 0.04f, 8, Mth.PI / 8, 0.2f, 2.15f, 1.15f, 16, 62, 0.94f, 0.04f));
        ring(new Ring(Skin.LEAF, y - 0.08f, 5, 0.2f, 0.1f, 0.9f, 0.66f, -5, 40, 1, 0));
        return y + 1;
    }

    private float bloom() {
        float y = 1.7f;
        stem(y, 0.17f);
        seeds(y + 0.2f, 0.52f, 0.5f);
        ring(new Ring(Skin.LEAF, y - 0.14f, 6, 0.2f, 0.1f, 1.2f, 0.8f, -30, -6, 1, 0));
        ring(new Ring(Skin.OUTER, y - 0.02f, 10, Mth.PI / 10, 0.3f, 2.75f, 1.25f, -8, 30, 0.93f, 0.03f));
        ring(new Ring(Skin.OUTER, y + 0.04f, 10, 0, 0.32f, 2.5f, 1.25f, 14, 58, 1, 0.08f));
        ring(new Ring(Skin.INNER, y + 0.1f, 8, 0.2f, 0.38f, 1.9f, 1.05f, 38, 80, 1, 0.16f));
        ring(new Ring(Skin.INNER, y + 0.14f, 6, 0, 0.42f, 1.25f, 0.78f, 58, 94, 1, 0.26f));
        return y + 1.45f;
    }

    // PARTS

    private void ring(Ring ring) {
        for (int i = 0; i < ring.count; i++) {
            petals++;
            float turn = ring.turn + Mth.TWO_PI * i / ring.count + TURN_CHANGE * change(1);
            float rise = RISE_CHANGE * change(2);
            petal(ring, turn, ring.length * (1 + LENGTH_CHANGE * change(3)), rise,
                    ring.light * (1 - LIGHT_CHANGE * Math.abs(change(4))));
        }
    }

    /** From -1 to 1, always the same for the same petal. */
    private float change(int what) {
        return 2 * Mth.frac(Mth.sin(petals * 12.99f + what * 78.23f) * 437.58f) - 1;
    }

    private void petal(Ring ring, float turn, float length, float rise, float light) {
        Vector3f out = new Vector3f(Mth.cos(turn), 0, Mth.sin(turn));
        Vector3f side = new Vector3f(-out.z, 0, out.x);
        Surface surface = (u, v) -> {
            float angle = ring.base + rise;
            Vector3f place = new Vector3f(out).mul(ring.radius).add(0, ring.height, 0);
            for (int i = 0; i < STEPS; i++) {
                angle = angleAt(ring, rise, v * (i + 0.5f) / STEPS);
                place.add(along(out, angle).mul(v * length / STEPS));
            }
            float s = 2 * u - 1;
            // Its sides are higher than its middle, most of all where it is the widest
            float hollow = HOLLOW * ring.width * s * s * (0.6f + 0.4f * Mth.sin(Mth.PI * v));
            return place.add(new Vector3f(side).mul(s * ring.width / 2)).add(along(out, angle + 90).mul(hollow));
        };
        surface(surface, ring.skin, across, along, (u, v, sun) -> {
            float shade = light * sun * Mth.lerp(Math.min(1, 2.5f * v), 0.8f, 1);
            float warm = ring.warmth * (1 - v) * (1 - v);
            return color(shade + warm, shade + 0.55f * warm, shade - 0.35f * warm);
        });
    }

    private static float angleAt(Ring ring, float rise, float v) {
        float curl = Math.max(0, (v - TIP_START) / (1 - TIP_START));
        return Mth.lerp(v, ring.base, ring.tip) + rise * (1 - v / 2) + TIP_CURL * curl * curl;
    }

    private static Vector3f along(Vector3f out, float degrees) {
        float angle = degrees * Mth.DEG_TO_RAD;
        return new Vector3f(out).mul(Mth.cos(angle)).add(0, Mth.sin(angle), 0);
    }

    private void stem(float height, float width) {
        surface((u, v) -> around(u, width / 2 * (1.15f - 0.3f * Mth.sin(Mth.PI * v)), height * v)
                .add(STEM_BEND * Mth.sin(Mth.PI * v), 0, 0), Skin.STEM, SIDES, along, LotusGrower::plain);
    }

    private void pads(int stage) {
        for (int i = 0; i < PAD_COUNTS[stage - 1]; i++) {
            float size = PADS[i][2] * PAD_SIZES[stage - 1];
            float turn = 2.1f * i;
            Vector3f middle = new Vector3f(PADS[i][0], 0, PADS[i][1]).mul(PAD_SPREADS[stage - 1])
                    .add(0, PAD_HEIGHT, 0);
            Vector3f right = new Vector3f(Mth.cos(turn), 0, Mth.sin(turn)).mul(size);
            Vector3f down = new Vector3f(-right.z, 0, right.x);
            surface((u, v) -> {
                float x = 2 * u - 1;
                float z = 1 - 2 * v;
                float far = x * x + z * z; // Its edge is a little higher
                return new Vector3f(right).mul(x).add(new Vector3f(down).mul(z)).add(middle)
                        .add(0, 0.05f * size * far, 0);
            }, Skin.PAD, across, across, LotusGrower::plain);
        }
    }

    /** The golden heart, with two rows of threads around it. */
    private void seeds(float bottom, float radius, float height) {
        for (int row = 0; row < 2; row++) {
            float wide = radius * (1.12f + 0.2f * row);
            float tall = height * (1.4f - 0.2f * row);
            float turn = 0.5f * row / SIDES;
            for (int i = 0; i < SIDES; i++) {
                float from = (float) i / SIDES + turn;
                surface((u, v) -> around(from + u / SIDES, Mth.lerp(v, radius * 0.8f, wide), bottom + tall * v),
                        Skin.THREADS, 1, 1, LotusGrower::bright);
            }
        }
        surface((u, v) -> new Vector3f((2 * u - 1) * radius, bottom + height * 0.8f, (1 - 2 * v) * radius),
                Skin.SEEDS, 1, 1, LotusGrower::bright);
    }

    private static Vector3f around(float turn, float radius, float height) {
        return new Vector3f(radius * Mth.cos(turn * Mth.TWO_PI), height, radius * Mth.sin(turn * Mth.TWO_PI));
    }

    // SURFACES

    private static int plain(float across, float along, float light) {
        return color(light, light, light);
    }

    private static int bright(float across, float along, float light) {
        return FastColor.ARGB32.opaque(0xFFFFFF);
    }

    private static int color(float red, float green, float blue) {
        return FastColor.ARGB32.colorFromFloat(1, Mth.clamp(red, 0, 1), Mth.clamp(green, 0, 1),
                Mth.clamp(blue, 0, 1));
    }

    /** Cuts a surface in quads. The bottom of the picture is at its base. */
    private void surface(Surface surface, Skin skin, int columns, int rows, Shade shade) {
        for (int row = 0; row < rows; row++) {
            for (int column = 0; column < columns; column++) {
                for (int i = 0; i < QUAD_CORNERS; i++) {
                    float u = (float) (column + (i == 1 || i == 2 ? 1 : 0)) / columns;
                    float v = (float) (row + (i < 2 ? 0 : 1)) / rows;
                    Vector3f place = surface.at(u, v);
                    corners.addAll(FloatList.of(place.x, place.y, place.z, Mth.lerp(u, skin.u0, skin.u1),
                            Mth.lerp(v, skin.v1, skin.v0)));
                    colors.add(shade.at(u, v, lightAt(surface, u, v)));
                }
            }
        }
    }

    /** From the way the surface looks there. Light also goes a little through it. */
    private static float lightAt(Surface surface, float u, float v) {
        Vector3f wide = surface.at(u + TINY, v).sub(surface.at(u - TINY, v));
        Vector3f tall = surface.at(u, v + TINY).sub(surface.at(u, v - TINY));
        float facing = wide.cross(tall).normalize().dot(SUN);
        return 0.66f + 0.34f * Mth.sqrt(facing * facing + 0.04f) / 1.02f;
    }
}
