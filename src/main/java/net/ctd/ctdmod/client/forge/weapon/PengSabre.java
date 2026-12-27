package net.ctd.ctdmod.client.forge.weapon;

import java.util.Map;

import net.minecraft.util.Mth;
import org.joml.Vector3f;

/** The sabres of the Peng: wide and heavy towards the point, brick red and bronze, clawed as if by the tiger, with rings that ring on their back. */
final class PengSabre extends SectWeapon {
    private static final int IRON_GREY = dyed(METAL, 0x6E6864), BRONZE = dyed(METAL, 0xC08A48), DARK_BRONZE = dyed(METAL, 0x7A5630), BRICK = dyed(PAINT, 0x9C2F22), COAL = dyed(PAINT, 0x2A2526), TIGER = dyed(GEM, 0xE88A1C), LIVING_TIGER = dyed(SPIRIT_GEM, 0xE88A1C);
    private static final float LOW = 0.02f, TIP = 1.17f, GUARD = -0.012f, POMMEL = -0.394f;
    /** Where the blade is the widest. */
    private static final float BELLY = 0.76f;

    private final float base, belly;

    private PengSabre(float base, float belly) {
        super(Map.of(HAIR, dyed(TRESS, 0xB23A22), STEEL, dyed(METAL, 0xA8A6AC)));
        this.base = base;
        this.belly = belly;
        sabre(LOW, TIP, 0.0170f, 0.66f, this::back, this::edge);
    }

    /** It bends away from the edge, and is cut to the point at its end. */
    private float back(float k) {
        float cut = Mth.clamp((k - 0.80f) / 0.20f, 0, 1);
        return -0.45f * base - 0.075f * k * k + 0.030f * cut * cut;
    }

    private float edge(float k) {
        float swell = Mth.lerp(smooth(k / BELLY), base, belly);
        float cut = Mth.clamp((k - BELLY) / (1 - BELLY), 0, 1);
        return back(k) + swell * (1 - (float) Math.pow(cut, 2.1));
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
