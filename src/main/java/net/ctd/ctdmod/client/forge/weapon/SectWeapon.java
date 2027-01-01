package net.ctd.ctdmod.client.forge.weapon;

import java.util.Map;
import java.util.function.BinaryOperator;
import java.util.function.Function;

import net.minecraft.util.Mth;
import org.joml.Vector3f;

/** What the weapons of the sects share: pieces of any colour, and what is drawn or grows on a blade. */
abstract class SectWeapon extends PlainWeapon {
    static final int SIDES = 24;
    static final float FLAT = 0.80f;
    /** What is laid on a blade is this much above it. */
    private static final float LAID = 0.0005f;

    /** How far the faces of the blade are from its middle, at a place. */
    private BinaryOperator<Float> skin;

    SectWeapon(Map<Integer, Integer> instead) {
        super(instead);
    }

    /** A blade with two edges, to know where its faces are. */
    private record Blade(float low, float high, Function<Float, Float> halfWidth, float ridge, Function<Float, Float> thinner) {
        float depth(float x, float y) {
            float k = Mth.clamp((y - low) / (high - low), 0, 1);
            float wide = halfWidth.apply(k);
            float out = Mth.clamp(Math.abs(x) / Math.max(wide, 1e-4f), 0, 1);
            float thick = ridge * thinner.apply(k);
            for (int i = 0; i + 1 < BLADE.length; i++) {
                if (out >= BLADE[i + 1][0]) {
                    return thick * Mth.map(out, BLADE[i][0], BLADE[i + 1][0], BLADE[i][1], BLADE[i + 1][1]);
                }
            }
            return thick;
        }
    }

    void blade(float low, float high, float ridge, Function<Float, Float> halfWidth) {
        blade(low, high, ridge, halfWidth, thinned(halfWidth));
    }

    /** @param thinner what is left of the ridge at each height */
    void blade(float low, float high, float ridge, Function<Float, Float> halfWidth, Function<Float, Float> thinner) {
        longueur = high;
        largeur = 2 * halfWidth.apply(0f);
        skin = new Blade(low, high, halfWidth, ridge, thinner)::depth;
        doubleEdged(low, high, 72, halfWidth, ridge, thinner);
    }

    /**
     * A blade with one edge, whose back and edge are told by the same heights.
     *
     * @param back and @param edge how far they are on the side, from 0 at the handle to 1 at the point, @param sharpAt where the sharpened part begins
     */
    void sabre(float low, float high, float ridge, float sharpAt, Function<Float, Float> back, Function<Float, Float> edge) {
        sabre(low, high, ridge, 0.24f, k -> sharpAt, back, edge);
    }

    /** @param ridgeAt where it is the thickest, @param temper where the sharpened part begins, at each height */
    void sabre(float low, float high, float ridge, float ridgeAt, Function<Float, Float> temper, Function<Float, Float> back, Function<Float, Float> edge) {
        int rows = 90;
        float hollow = 0.86f;
        float whole = edge.apply(0f) - back.apply(0f);
        longueur = high;
        largeur = whole;
        singleEdged(ligne(rows, k -> v(back.apply(k), Mth.lerp(k, low, high), 0)), ligne(rows, k -> v(edge.apply(k), Mth.lerp(k, low, high), 0)), ridge, ridgeAt, temper, hollow);
        skin = (x, y) -> {
            float k = Mth.clamp((y - low) / (high - low), 0, 1);
            float wide = Math.max(1e-4f, edge.apply(k) - back.apply(k));
            float at = Mth.clamp((x - back.apply(k)) / wide, 0, 1);
            return ridge * section(at, ridgeAt, temper.apply(k), hollow) * Math.min(1, wide / (0.6f * whole));
        };
    }

    /** How thick a blade with one edge is for a ridge of 1, {@code at} going from its back to its edge. */
    static float section(float at, float ridgeAt, float sharpAt, float hollow) {
        float[] places = {0, 0.07f, ridgeAt, sharpAt, 1};
        float[] thick = {0, 0.72f, 1, hollow * (1 - sharpAt) / (1 - ridgeAt), 0};
        int i = 0;
        while (i < 3 && at > places[i + 1]) {
            i++;
        }
        return Mth.map(at, places[i], places[i + 1], thick[i], thick[i + 1]);
    }

    /** Narrows slowly up to {@code point}, then draws in to its tip. */
    static Function<Float, Float> straight(float wide, float narrowed, float point) {
        return k -> wide * Mth.lerp(Math.min(1, k / point), 1, narrowed) * (1 - (float) Math.pow(Mth.clamp((k - point) / (1 - point), 0, 1), 1.7));
    }

    static float smooth(float k) {
        float t = Mth.clamp(k, 0, 1);
        return t * t * (3 - 2 * t);
    }

    // ------------------------------------------------------------------ on the blade

    /** A line on both faces of the blade, through places. */
    void drawn(int matter, Function<Float, Float> half, float relief, Vector3f... places) {
        Vector3f[] line = line(8 * (places.length - 1), places);
        for (int face = -1; face <= 1; face += 2) {
            int front = face;
            surface(matter, grid(line.length - 1, 2, (k, across) -> {
                int i = Math.round(k * (line.length - 1));
                Vector3f ahead = vers(line[Math.max(0, i - 1)], line[Math.min(line.length - 1, i + 1)]);
                float aside = (2 * across - 1) * half.apply(k);
                return laid(line[i].x - ahead.y * aside, line[i].y + ahead.x * aside, across == 0.5f ? relief : 0, front);
            }), false);
        }
    }

    Vector3f laid(float x, float y, float relief, int front) {
        return v(x, y, front * (skin.apply(x, y) + LAID + relief));
    }

    /** A flower of five petals, flat on both faces of the blade. */
    void flower(int petals, int heart, float x, float y, float radius, float turn) {
        stamp(petals, x, y, 0.0012f, angle -> radius * (0.62f + 0.38f * Mth.abs(Mth.cos(2.5f * (angle + turn)))));
        stamp(heart, x, y, 0.0020f, angle -> 0.24f * radius);
    }

    /** Any shape around a place, on both faces of the blade. */
    void stamp(int matter, float x, float y, float relief, Function<Float, Float> radius) {
        for (int face = -1; face <= 1; face += 2) {
            int front = face;
            surface(matter, grid(4, 40, (k, across) -> {
                float angle = Mth.TWO_PI * across;
                float far = k * radius.apply(angle);
                return laid(x + far * Mth.cos(angle), y + far * Mth.sin(angle), relief * (k < 0.9f ? 1 : 0), front);
            }), true);
        }
    }

    // ------------------------------------------------------------------ pieces

    /** Holds a blade {@code half} wide tight in its guard. */
    void collar(int matter, float half, float tall) {
        collar(matter, half, tall, 0, 1);
    }

    /** @param aside where its middle is, @param deep how many times thicker than the usual one it is */
    void collar(int matter, float half, float tall, float aside, float deep) {
        float[] heights = {-0.006f, tall, tall + 0.005f, tall + 0.005f};
        float[] sizes = {1.04f, 1, 0.96f, 0.80f};
        float[][] rim = {{1, 0}, {0.72f, 0.0125f}, {0, 0.0185f}, {-0.72f, 0.0125f}, {-1, 0}, {-0.72f, -0.0125f}, {0, -0.0185f}, {0.72f, -0.0125f}, {1, 0}};
        surface(matter, grid(3, 8, (k, across) -> {
            int row = Math.round(3 * k);
            float[] at = rim[Math.round(8 * across)];
            return v(aside + at[0] * (half + 0.006f) * sizes[row], heights[row] + (row > 0 ? 0.018f * (1 - Math.abs(at[0])) : 0), deep * at[1] * sizes[row]);
        }), true);
    }

    /** A smooth handle under flat laces that go around it both ways and cross on its flats. */
    void laces(int under, int lace, float low, float high) {
        float radius = 0.0262f;
        int crossings = 8;
        float half = 0.0118f;
        turned(under, SIDES, FLAT, low, radius, high, radius);
        int rows = 22 * crossings;
        float[] along = new float[rows + 1];
        java.util.Arrays.fill(along, 0.5f);                                          // in the middle of a turn, all along: a flat lace, not a round cord
        for (int way = -1; way <= 1; way += 2) {
            for (int start = 0; start < 2; start++) {
                float from = Mth.PI * start;
                int turn = way;
                surface(lace, grid(rows, 4, (k, across) -> {
                    float angle = from + turn * Mth.PI * k * crossings;
                    float y = Mth.clamp(Mth.lerp(k, low, high) + half * (2 * across - 1), low, high);
                    float over = 0.0040f + turn * 0.0013f * Mth.cos(2 * angle) - 0.0038f * (float) Math.pow(Math.abs(2 * across - 1), 3);
                    return v((radius + over) * Mth.cos(angle), y, (FLAT * radius + over) * Mth.sin(angle));
                }), false, along);
            }
        }
    }

    // ------------------------------------------------------------------ carved plates

    /** A thick plate in the plane of the blade, a little domed, to be carved: a guard or a pommel. Every place of its outline is seen from its centre. */
    record Plate(Vector3f centre, Vector3f[] outline, float thick) {
        /** @param half its right half from the top to the bottom, as x and y from the centre */
        static Plate mirrored(float y, float thick, float... half) {
            int places = half.length / 2;
            Vector3f[] whole = new Vector3f[2 * places - 1];
            for (int i = 0; i < places; i++) {
                whole[i] = v(half[2 * i], y + half[2 * i + 1], 0);
                whole[whole.length - 1 - i] = v(-half[2 * i], y + half[2 * i + 1], 0);
            }
            return new Plate(v(0, y, 0), line(6 * (whole.length - 1), whole), thick);
        }

        /** The same with straight sides and corners. */
        static Plate angular(float y, float thick, float... half) {
            Vector3f[] whole = new Vector3f[half.length - 1];
            for (int i = 0; i < half.length / 2; i++) {
                whole[i] = v(half[2 * i], y + half[2 * i + 1], 0);
                whole[whole.length - 1 - i] = v(-half[2 * i], y + half[2 * i + 1], 0);
            }
            return new Plate(v(0, y, 0), broken(whole), thick);
        }

        private float dome(float k) {
            return thick * (1 - 0.32f * k * k);
        }

        /** Height of its face at a place. */
        float face(float x, float y) {
            float dx = x - centre.x;
            float dy = y - centre.y;
            for (int i = 0; i + 1 < outline.length; i++) {
                float ax = outline[i].x - centre.x;
                float ay = outline[i].y - centre.y;
                float ex = outline[i + 1].x - outline[i].x;
                float ey = outline[i + 1].y - outline[i].y;
                float cross = dx * ey - dy * ex;
                if (Math.abs(cross) < 1e-9f) {
                    continue;
                }
                float far = (ax * ey - ay * ex) / cross;
                float along = Math.abs(ex) > Math.abs(ey) ? (far * dx - ax) / ex : (far * dy - ay) / ey;
                if (far > 0 && along >= -0.001f && along <= 1.001f) {
                    return dome(Math.min(1, 1 / far));
                }
            }
            return thick;
        }
    }

    /** The plate itself, dark in its hollows, and the band around it. */
    void plate(Plate plate, int hollow, int band, float bandHalf) {
        int columns = plate.outline.length - 1;
        level = true;
        for (int face = -1; face <= 1; face += 2) {
            int front = face;
            surface(hollow, grid(10, columns, (k, across) -> {
                Vector3f at = new Vector3f(plate.centre).lerp(plate.outline[Math.round(across * columns)], k);
                return at.add(0, 0, front * plate.dome(k));
            }), true);
        }
        level = false;
        round(band, plate.outline, at -> v(0, 0, 1), k -> bandHalf, k -> 0.84f * plate.thick, 14);
    }

    /** What a chisel left raised on both faces of a plate, thinner at its ends; and the same on its other half. */
    void raised(Plate plate, int matter, float half, Vector3f... line) {
        for (int mirror = -1; mirror <= 1; mirror += 2) {
            for (int face = -1; face <= 1; face += 2) {
                int side = mirror;
                int front = face;
                Vector3f[] laid = ligne(line.length - 1, k -> {
                    Vector3f at = line[Math.round(k * (line.length - 1))];
                    return v(side * at.x, at.y, front * plate.face(at.x, at.y));
                });
                Function<Float, Float> size = k -> half * (0.30f + 0.70f * Mth.sqrt(Math.max(0, Mth.sin(Mth.PI * (0.04f + 0.92f * k)))));
                round(matter, laid, at -> v(0, 0, front), size, k -> 0.85f * size.apply(k), 10);
            }
        }
    }

    /** A line with corners. */
    static Vector3f[] broken(Vector3f... places) {
        int parts = 5;
        return ligne(parts * (places.length - 1), k -> {
            float at = k * (places.length - 1);
            int i = Math.min(places.length - 2, (int) at);
            return new Vector3f(places[i]).lerp(places[i + 1], at - i);
        });
    }

    /** A square spiral, as on the bronzes: {@code way} tells on which side it opens. */
    static Vector3f[] fret(float x, float y, float size, int way) {
        float w = way * size;
        return broken(v(x - w, y - size, 0), v(x + w, y - size, 0), v(x + w, y + size, 0), v(x - 0.5f * w, y + size, 0), v(x - 0.5f * w, y - 0.15f * size, 0), v(x + 0.35f * w, y - 0.15f * size, 0), v(x + 0.35f * w, y + 0.35f * size, 0));
    }

    /** The two halves of the world in a ring, on both faces. */
    void taiji(int light, int dark, int band, float y, float z, float radius) {
        for (int face = -1; face <= 1; face += 2) {
            int front = face;
            Function<Float, Float> middle = up -> {
                float from = Math.abs(up) - radius / 2;
                return Math.signum(up) * Mth.sqrt(Math.max(0, radius * radius / 4 - from * from));
            };
            for (int side = -1; side <= 1; side += 2) {
                int way = side;
                surface(side > 0 ? dark : light, grid(28, 6, (k, across) -> {
                    float up = -radius * Mth.cos(Mth.PI * k);
                    float x = Mth.lerp(across, middle.apply(up), way * Mth.sqrt(Math.max(0, radius * radius - up * up)));
                    return v(x, y + up, front * (z + 0.0030f * (1 - (x * x + up * up) / (radius * radius))));
                }), false);
                bead(side > 0 ? dark : light, v(0, y - way * radius / 2, front * (z + 0.0026f)), 0.17f * radius, 0.17f * radius, 0.0016f);
            }
            round(band, ligne(40, k -> v(1.04f * radius * Mth.cos(Mth.TWO_PI * k), y + 1.04f * radius * Mth.sin(Mth.TWO_PI * k), front * z)), at -> v(0, 0, 1), k -> 0.0032f, k -> 0.0042f, 8);
        }
    }

    /** A flat ring of stone or bronze that hangs under a pommel. */
    void hangingRing(int matter, float y, float radius, float thick) {
        round(matter, ligne(32, k -> v(radius * Mth.sin(Mth.TWO_PI * k), y + radius * Mth.cos(Mth.TWO_PI * k), 0)), at -> v(0, 0, 1), k -> thick, k -> 0.55f * thick, 12);
    }

    /** Smooth lacquer or stone between two heights of the handle, a little fuller in its middle. */
    void grip(int matter, float low, float high, float radius) {
        surface(matter, grid(10, SIDES, (k, across) -> {
            float far = radius + 0.0022f * Mth.sin(Mth.PI * k);
            float angle = Mth.TWO_PI * across;
            return v(far * Mth.cos(angle), Mth.lerp(k, low, high), FLAT * far * Mth.sin(angle));
        }), true);
    }

    /** A tail that rolls up around a place. */
    static Vector3f[] volute(float x, float y, float radius, float from, float turns, float... tail) {
        int rolled = 30;
        Vector3f[] roll = ligne(rolled, k -> {
            float angle = from + Mth.TWO_PI * turns * k;
            float far = radius * (1 - 0.80f * k);
            return v(x + far * Mth.cos(angle), y + far * Mth.sin(angle), 0);
        });
        Vector3f[] places = new Vector3f[tail.length / 2 + 1];
        for (int i = 0; i < places.length - 1; i++) {
            places[i] = v(tail[2 * i], tail[2 * i + 1], 0);
        }
        places[places.length - 1] = roll[0];
        Vector3f[] led = places.length > 1 ? line(10 * (places.length - 1), places) : new Vector3f[] {roll[0]};
        Vector3f[] whole = java.util.Arrays.copyOf(led, led.length + rolled);
        System.arraycopy(roll, 1, whole, led.length, rolled);
        return whole;
    }

    /** A stone in its setting on both faces, at a height {@code z}. */
    void jewel(int stone, int setting, float x, float y, float z, float wide, float tall) {
        stone(stone, setting, v(x, y, z), 1, wide, tall);
        stone(stone, setting, v(x, y, -z), -1, wide, tall);
    }

    /** Five petals carved around a place, on both faces. */
    void rosette(int matter, float x, float y, float z, float radius) {
        for (int front = -1; front <= 1; front += 2) {
            for (int i = 0; i < 5; i++) {
                float angle = Mth.HALF_PI + Mth.TWO_PI * i / 5;
                bead(matter, v(x + 0.60f * radius * Mth.cos(angle), y + 0.60f * radius * Mth.sin(angle), front * z), 0.42f * radius, 0.42f * radius, 0.20f * radius);
            }
        }
    }

    /** A ring of grains around the handle. */
    void grains(int matter, float y, float radius, int count, float size) {
        for (int i = 0; i < count; i++) {
            float angle = Mth.TWO_PI * i / count;
            bead(matter, v(radius * Mth.cos(angle), y, FLAT * radius * Mth.sin(angle)), size, size, size);
        }
    }

    /** A ring of the handle between two thin bands, with grains in its groove. */
    void ferrule(int hollow, int band, float low, float high, float radius) {
        float rim = 0.0045f;
        turned(band, SIDES, FLAT, low, radius - 0.008f, low, radius + 0.0015f, low + rim, radius + 0.0015f, low + rim, radius - 0.003f);
        turned(hollow, SIDES, FLAT, low + rim, radius - 0.0015f, high - rim, radius - 0.0015f);
        turned(band, SIDES, FLAT, high - rim, radius - 0.003f, high - rim, radius + 0.0015f, high, radius + 0.0015f, high, radius - 0.008f);
        grains(band, (low + high) / 2, radius - 0.0012f, 18, Math.min(0.0042f, 0.32f * (high - low)));
    }

    /** The metal that goes up the blade from the guard, in a point. */
    void tongue(int hollow, int band, float high, float wide, float swell) {
        Function<Float, Float> half = k -> wide * (1 - k) * (1 + swell * Mth.sin(Mth.PI * k)) + wide * 0.10f * Mth.sin(Mth.TWO_PI * k) * (1 - k);
        for (int face = -1; face <= 1; face += 2) {
            int front = face;
            surface(hollow, grid(30, 8, (k, across) -> laid((2 * across - 1) * half.apply(k), Mth.lerp(k, 0.030f, high), 0.0018f, front)), false);
            for (int side = -1; side <= 1; side += 2) {
                int way = side;
                round(band, ligne(30, k -> laid(way * half.apply(k), Mth.lerp(k, 0.030f, high), 0.0010f, front)), at -> v(0, 0, front), k -> 0.0030f, k -> 0.0028f, 8);
            }
        }
    }

    /** A line carved in the tongue or the blade, a little raised, and its mirror. */
    void chased(int matter, float half, float above, Vector3f... line) {
        engraved(matter, half, above, line);
        engraved(matter, half, above, ligne(line.length - 1, k -> {
            Vector3f at = line[Math.round(k * (line.length - 1))];
            return v(-at.x, at.y, 0);
        }));
    }

    /** The same without its mirror. */
    void engraved(int matter, float half, float above, Vector3f... line) {
        for (int face = -1; face <= 1; face += 2) {
            int front = face;
            round(matter, ligne(line.length - 1, k -> {
                Vector3f at = line[Math.round(k * (line.length - 1))];
                return laid(at.x, at.y, above, front);
            }), at -> v(0, 0, front), k -> half * (0.3f + 0.7f * Mth.sin(Mth.PI * (0.1f + 0.85f * k))), k -> 0.6f * half, 8);
        }
    }
}
