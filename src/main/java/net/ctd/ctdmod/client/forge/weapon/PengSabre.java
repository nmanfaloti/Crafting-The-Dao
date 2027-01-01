package net.ctd.ctdmod.client.forge.weapon;

import java.util.Map;

import net.minecraft.util.Mth;
import org.joml.Vector3f;

/** The sabres of the Peng: wide and heavy towards the point, brick red and bronze, clawed as if by the tiger, with rings that ring on their back. */
final class PengSabre extends SectWeapon {
    private static final int IRON_GREY = dyed(METAL, 0x6E6864), BRONZE = dyed(METAL, 0xC08A48), DARK_BRONZE = dyed(METAL, 0x7A5630), BRICK = dyed(PAINT, 0x9C2F22), COAL = dyed(PAINT, 0x2A2526), TIGER = dyed(GEM, 0xE88A1C), LIVING_TIGER = dyed(SPIRIT_GEM, 0xE88A1C);
    private static final int GOLD = dyed(METAL, 0xE0AC44), NIGHT = dyed(PAINT, 0x20202A), BLACK_STEEL = dyed(METAL, 0x34343E);
    private static final float LOW = 0.02f, TIP = 1.17f, GUARD = -0.012f, POMMEL = -0.394f;
    /** Where the blade is the widest. */
    private static final float BELLY = 0.76f;

    private final float base, belly, hooks;

    private PengSabre(float base, float belly) {
        this(base, belly, 0, Map.of(HAIR, dyed(TRESS, 0xB23A22), STEEL, dyed(METAL, 0xA8A6AC)));
    }

    private PengSabre(float base, float belly, float hooks, Map<Integer, Integer> matters) {
        super(matters);
        this.base = base;
        this.belly = belly;
        this.hooks = hooks;
        sabre(LOW, TIP, 0.0170f, 0.24f, k -> past(0.66f, k), this::back, this::edge);
    }

    /** It bends away from the edge, and is cut to the point at its end. */
    private float back(float k) {
        float cut = Mth.clamp((k - 0.80f) / 0.20f, 0, 1);
        return -0.45f * base - 0.075f * k * k + 0.030f * cut * cut - hook(k);
    }

    /** Three hooks on the back, turned towards the point. */
    private float hook(float k) {
        float at = (k - 0.52f) / 0.085f;
        float along = at - Mth.floor(at);
        return at < 0 || at >= 3 ? 0 : hooks * along * along;
    }

    private float edge(float k) {
        float swell = Mth.lerp(smooth(k / BELLY), base, belly);
        float cut = Mth.clamp((k - BELLY) / (1 - BELLY), 0, 1);
        return back(k) + hook(k) + swell * (1 - (float) Math.pow(cut, 2.1));
    }

    private float height(float k) {
        return Mth.lerp(k, LOW, TIP);
    }

    /** Grey iron, a red strap. */
    static PengSabre disciple() {
        PengSabre sabre = new PengSabre(0.080f, 0.104f);
        sabre.collar(IRON_GREY, 0.040f, 0.034f, 0.05f * sabre.base, 1.55f);
        Plate guard = sabre.guard(0.0260f, 0.90f, IRON_GREY, IRON_GREY);
        sabre.claws(guard, 0.90f, IRON_GREY);
        sabre.ferrule(IRON_GREY, IRON_GREY, -0.066f, -0.042f, 0.0310f);
        sabre.wound(dyed(SILK, 0x7E2A20), -0.340f, -0.064f, 20, SIDES, FLAT, 0.0032f, k -> 0.0262f);
        sabre.ferrule(IRON_GREY, IRON_GREY, -0.360f, -0.338f, 0.0310f);
        sabre.ringPommel(IRON_GREY, 0.0330f, 0.0088f);
        return sabre;
    }

    /** Bronze and brick lacquer, three rings. */
    static PengSabre expert() {
        PengSabre sabre = new PengSabre(0.084f, 0.116f);
        sabre.rings(3, BRONZE);
        sabre.collar(DARK_BRONZE, 0.042f, 0.044f, 0.05f * sabre.base, 1.55f);
        Plate guard = sabre.guard(0.0275f, 1, BRICK, BRONZE);
        sabre.claws(guard, 1, BRONZE);
        sabre.jewel(TIGER, BRONZE, 0, GUARD, 0.0275f, 0.0125f, 0.0165f);
        sabre.ferrule(DARK_BRONZE, BRONZE, -0.070f, -0.044f, 0.0310f);
        sabre.laces(dyed(PAINT, 0x8A2A1E), dyed(SILK, 0x322B2A), -0.342f, -0.068f);
        sabre.ferrule(DARK_BRONZE, BRONZE, -0.364f, -0.340f, 0.0310f);
        sabre.ringPommel(BRONZE, 0.0360f, 0.0096f);
        sabre.tassel(v(0, -0.448, 0), v(0.012, -0.500, 0.004), 0.140f, 34);
        return sabre;
    }

    /** Seven rings, black lacquer clawed with bronze. */
    static PengSabre master() {
        PengSabre sabre = new PengSabre(0.092f, 0.132f);
        sabre.rings(7, BRONZE);
        sabre.collar(BRONZE, 0.046f, 0.050f, 0.05f * sabre.base, 1.55f);
        sabre.jewel(LIVING_TIGER, BRONZE, 0.005f, 0.042f, 0.0285f, 0.0085f, 0.0110f);
        Plate guard = sabre.guard(0.0300f, 1.20f, COAL, BRONZE);
        sabre.claws(guard, 1.20f, BRONZE);
        sabre.jewel(LIVING_TIGER, BRONZE, 0, GUARD, 0.0300f, 0.0165f, 0.0215f);
        sabre.ferrule(DARK_BRONZE, BRONZE, -0.080f, -0.050f, 0.0325f);
        sabre.laces(dyed(PAINT, 0xC2461E), dyed(SILK, 0x241F20), -0.342f, -0.078f);
        sabre.ferrule(DARK_BRONZE, BRONZE, -0.368f, -0.340f, 0.0325f);
        sabre.ringPommel(BRONZE, 0.0400f, 0.0110f);
        sabre.bead(LIVING_TIGER, v(0, -0.420, 0), 0.0315f, 0.0315f, 0.0095f);
        sabre.tassel(v(0, -0.460, 0), v(0.012, -0.515, 0.004), 0.170f, 40);
        return sabre;
    }

    /** Black steel striped with gold as the flank of a tiger, three hooks on its back, the mark of the king on its guard. */
    static PengSabre leader() {
        PengSabre sabre = new PengSabre(0.100f, 0.158f, 0.026f, Map.of(HAIR, dyed(TRESS, 0xB23A22), STEEL, dyed(METAL, 0xC4C8D2), EDGE, dyed(METAL, 0xF4F8FC)));
        sabre.blackened();
        sabre.stripes();
        sabre.collar(GOLD, 0.050f, 0.056f, 0.05f * sabre.base, 1.55f);
        sabre.jewel(LIVING_TIGER, GOLD, 0.005f, 0.046f, 0.0290f, 0.0090f, 0.0125f);
        sabre.king(sabre.guard(0.0320f, 1.30f, NIGHT, GOLD));
        sabre.ferrule(NIGHT, GOLD, -0.088f, -0.056f, 0.0335f);
        sabre.laces(dyed(PAINT, 0xC2461E), dyed(SILK, 0x20202A), -0.342f, -0.086f);
        sabre.ferrule(NIGHT, GOLD, -0.368f, -0.340f, 0.0335f);
        sabre.ringPommel(GOLD, 0.0430f, 0.0120f);
        sabre.bead(LIVING_TIGER, v(0, -0.420, 0), 0.0340f, 0.0340f, 0.0100f);
        sabre.tassel(v(0, -0.463, 0), v(0.012, -0.520, 0.004), 0.190f, 44);
        return sabre;
    }

    /** The mark the tiger wears on its brow, that says king, between its stripes. */
    private void king(Plate guard) {
        float[] wide = {0.024f, 0.018f, 0.028f};
        for (int i = 0; i < wide.length; i++) {
            float y = GUARD + 0.022f - 0.022f * i;
            raised(guard, GOLD, 0.0046f, line(12, v(-wide[i], y, 0), v(0, y, 0), v(wide[i], y, 0)));
        }
        raised(guard, GOLD, 0.0046f, line(12, v(0, GUARD + 0.024, 0), v(0, GUARD, 0), v(0, GUARD - 0.024, 0)));
        for (int i = 0; i < 3; i++) {
            float x = 0.052f + 0.022f * i;
            raised(guard, GOLD, 0.0048f, line(18, v(x, GUARD - 0.026 + 0.004 * i, 0), v(x + 0.010, GUARD + 0.006, 0), v(x + 0.003, GUARD + 0.034, 0)));
        }
    }

    /** The black of the steel, from its back to a waved line before its edge. */
    private void blackened() {
        // the first columns are where the blade bends, for the black to follow it
        float[] bends = {0, 0.035f, 0.07f, 0.125f, 0.18f, 0.24f};
        int columns = bends.length + 5;
        for (int face = -1; face <= 1; face += 2) {
            int front = face;
            surface(BLACK_STEEL, grid(90, columns, (k, across) -> {
                int column = Math.round(across * columns);
                float end = past(0.56f + 0.035f * Mth.sin(34 * k) + 0.012f * Mth.sin(81 * k), k);
                return on(column < bends.length ? bends[column] : Mth.lerp((column - bends.length + 1f) / (columns - bends.length + 1), bends[bends.length - 1], end), k, 0.0002f, front);
            }), false);
        }
    }

    /** One long then one short, from the back, bent towards the point. */
    private void stripes() {
        int count = 12;
        for (int i = 0; i < count; i++) {
            float from = 0.12f + 0.76f * i / (count - 1);
            float reach = 0.50f * (i % 2 == 0 ? 1 : 0.62f) * (1 - 0.25f * from);
            for (int face = -1; face <= 1; face += 2) {
                int front = face;
                surface(GOLD, grid(48, 4, (along, across) -> {
                    float half = 0.0054f * (float) Math.pow(1 - along, 0.75) * (0.75f + 0.45f * Mth.sin(Mth.PI * along));
                    return on(reach * along, from + 0.055f * along * along - 0.02f * along + (2 * across - 1) * half, 0.0006f, front);
                }), false);
            }
        }
    }

    /** A place of the blade, from its back at 0 to its edge at 1. */
    private Vector3f on(float at, float k, float relief, int front) {
        return laid(back(k) + at * (edge(k) - back(k)), height(k), relief, front);
    }

    /** The same place across the blade as if there were no hooks on its back. */
    private float past(float at, float k) {
        float hook = hook(k);
        return hook == 0 ? at : Mth.lerp(at, hook / (edge(k) - back(k)), 1);
    }

    private Plate guard(float thick, float size, int hollow, int band) {
        Plate guard = Plate.mirrored(GUARD, thick, 0, 0.032f * size, 0.040f * size, 0.034f * size, 0.074f * size, 0.040f * size, 0.092f * size, 0.022f * size, 0.094f * size, -0.004f * size, 0.080f * size, -0.024f * size, 0.044f * size, -0.030f * size, 0, -0.038f * size);
        plate(guard, hollow, band, 0.0054f);
        return guard;
    }

    /** Three strokes of a claw on each side of the guard. */
    private void claws(Plate guard, float size, int matter) {
        for (int i = 0; i < 3; i++) {
            float x = (0.030f + 0.020f * i) * size;
            raised(guard, matter, 0.0042f * size, line(18, v(x, GUARD - 0.020f * size, 0), v(x + 0.009f * size, GUARD + 0.004f * size, 0), v(x + 0.004f * size, GUARD + 0.026f * size, 0)));
        }
    }

    /** They go through the back of the blade and lean on it, so that they are seen as rings from its side. */
    private void rings(int count, int matter) {
        for (int i = 0; i < count; i++) {
            float k = 0.22f + 0.085f * i;
            float x = back(k) - 0.007f;
            float y = height(k);
            float radius = 0.0225f;
            Vector3f[] ring = ligne(28, turn -> v(x + radius * Mth.cos(Mth.TWO_PI * turn), y + 0.80f * radius * Mth.sin(Mth.TWO_PI * turn), 0.60f * radius * Mth.sin(Mth.TWO_PI * turn)));
            round(matter, ring, at -> v(0, -0.60, 0.80), turn -> 0.0042f, turn -> 0.0042f, 10);
        }
    }

    private void ringPommel(int matter, float radius, float thick) {
        turned(matter, SIDES, FLAT, -0.358f, 0.022f, -0.358f, 0.0320f, -0.366f, 0.0330f, -0.376f, 0.0240f, -0.388f, 0.0120f);
        hangingRing(matter, POMMEL - 0.026f, radius, thick);
    }
}
