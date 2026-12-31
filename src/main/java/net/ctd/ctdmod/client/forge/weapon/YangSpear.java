package net.ctd.ctdmod.client.forge.weapon;

import java.util.Map;
import java.util.function.Function;

import org.joml.Vector3f;

import net.minecraft.util.Mth;

/** The spears of the Yang: a long leaf over red horsehair, the shaft richer at each rank, up to the lacquer and gold of a general. */
final class YangSpear extends SectWeapon {
    private static final int GREY = dyed(METAL, 0x8A929C), BRIGHT = dyed(METAL, 0xD0D6DE), GOLD = dyed(METAL, 0xDCA94A), RED = dyed(PAINT, 0xA02028), RUBY = dyed(GEM, 0xD0142C), LIVING_RUBY = dyed(SPIRIT_GEM, 0xD0142C), ETCHED = dyed(METAL, 0x8C939E), NIGHT = dyed(PAINT, 0x20222E);
    private static final float BUTT = -1.15f, SHAFT_TOP = 0.50f, LEAF_LOW = 0.655f, TIP = 1.10f, THICK = 0.0295f, THIN = 0.0255f, HAIR_TIE = 0.452f, NECK = 0.017f, BELLY_AT = 0.28f;

    private YangSpear(int hair) {
        super(Map.of(HAIR, dyed(TRESS, hair), CORD, dyed(SILK, 0x7E1820)));
    }

    /** Brown wood, plain steel. */
    static YangSpear disciple() {
        YangSpear spear = new YangSpear(0xB3202A);
        spear.shaft(dyed(TIMBER, 0x7A4A30));
        spear.mounts(GREY, GREY, 0.056f);
        spear.horsehair(HAIR_TIE, THIN, 0.18f, 78);
        return spear;
    }

    /** White wax wood ringed with steel, a ruby under the leaf. */
    static YangSpear expert() {
        YangSpear spear = new YangSpear(0xB3202A);
        spear.shaft(dyed(TIMBER, 0xD8B888));
        spear.mounts(GREY, BRIGHT, 0.062f);
        spear.drawn(ETCHED, k -> 0.0032f * (1 - 0.7f * k), 0.0003f, v(0, 0.70, 0), v(0, 0.84, 0), v(0, 0.98, 0));
        spear.wings(1, GREY, BRIGHT);
        spear.jewel(RUBY, BRIGHT, 0, 0.632f, 0.0300f, 0.0100f, 0.0125f);
        for (float y : new float[] {-0.86f, -0.44f, -0.36f, 0.02f, 0.10f}) {
            spear.band(BRIGHT, y);
        }
        spear.wound(dyed(SILK, 0x8E1C24), -0.352f, 0.012f, 26, 18, 1, 0.0026f, k -> 0.0290f);
        spear.horsehair(HAIR_TIE, THIN, 0.21f, 88);
        return spear;
    }

    /** Red lacquer coiled with gold, the spear of a general. */
    static YangSpear master() {
        YangSpear spear = new YangSpear(0xC21C28);
        spear.shaft(RED);
        spear.mounts(GOLD, GOLD, 0.068f);
        for (int i = 0; i < 4; i++) {
            float y = 0.715f + 0.062f * i;
            float size = 1 - 0.14f * i;
            spear.chased(GOLD, 0.0017f, 0.0004f, volute(0.024f * size, y + 0.016f, 0.0095f * size, 2.4f, -1.2f, 0.006f, y + 0.052f, 0.014f * size, y + 0.036f));
        }
        spear.wings(1.30f, RED, GOLD);
        spear.jewel(LIVING_RUBY, GOLD, 0, 0.632f, 0.0325f, 0.0135f, 0.0180f);
        for (float y : new float[] {-1.00f, -0.92f, -0.44f, -0.36f, 0.02f, 0.10f, 0.34f}) {
            spear.band(GOLD, y);
        }
        spear.wound(dyed(SILK, 0x2A2224), -0.352f, 0.012f, 26, 18, 1, 0.0026f, k -> 0.0290f);
        spear.coil(-0.905f, -0.455f, 3);
        spear.coil(0.115f, 0.325f, 1.5f);
        spear.horsehair(HAIR_TIE, THIN, 0.24f, 100);
        return spear;
    }

    /** The spear of the seven spears: black lacquer, a long pale leaf with a line of ruby, and a crescent on each side of it. */
    static YangSpear leader() {
        YangSpear spear = new YangSpear(0xD01C28);
        spear.shaft(NIGHT);
        spear.mounts(GOLD, GOLD, 0.078f, YangSpear::drawnOut);
        spear.drawn(LIVING_RUBY, k -> 0.0042f * (1 - 0.75f * k), 0.0008f, v(0, 0.72, 0), v(0, 0.84, 0), v(0, 0.99, 0));
        for (int i = 0; i < 4; i++) {
            float y = 0.735f + 0.058f * i;
            float size = 1 - 0.15f * i;
            spear.chased(GOLD, 0.0017f, 0.0004f, line(16, v(0.012 * size, y, 0), v(0.034 * size, y + 0.022, 0), v(0.028 * size, y + 0.040, 0), v(0.044 * size, y + 0.066, 0)));
        }
        spear.crescents();
        spear.wings(1.45f, NIGHT, GOLD);
        spear.jewel(LIVING_RUBY, GOLD, 0, 0.632f, 0.0330f, 0.0150f, 0.0195f);
        for (float y : new float[] {-1.00f, -0.92f, -0.44f, -0.36f, 0.02f, 0.10f, 0.34f, 0.40f}) {
            spear.band(GOLD, y);
        }
        spear.wound(dyed(SILK, 0x8E1C24), -0.352f, 0.012f, 26, 18, 1, 0.0026f, k -> 0.0290f);
        spear.coil(-0.905f, -0.455f, 4);
        spear.coil(0.115f, 0.325f, 2);
        spear.horsehair(HAIR_TIE, THIN, 0.28f, 120);
        return spear;
    }

    /** Two blades as young moons that leave the socket and turn to the point, each held by a bar of gold. */
    private void crescents() {
        for (int side = -1; side <= 1; side += 2) {
            Vector3f[] moon = line(24, v(side * 0.070, 0.560, 0), v(side * 0.108, 0.610, 0), v(side * 0.128, 0.690, 0), v(side * 0.122, 0.775, 0), v(side * 0.092, 0.850, 0));
            round(STEEL, moon, at -> v(0, 0, 1), k -> 0.0170f * Mth.sin(Mth.PI * (0.06f + 0.92f * k)), k -> 0.0090f * Mth.sin(Mth.PI * (0.06f + 0.92f * k)), 4);
            round(GOLD, line(10, v(side * 0.018, 0.655, 0), v(side * 0.064, 0.662, 0), v(side * 0.112, 0.640, 0)), at -> v(0, 0, 1), k -> 0.0085f, k -> 0.0095f, 10);
            bead(GOLD, v(side * 0.116, 0.640, 0), 0.0150f, 0.0150f, 0.0135f);
        }
    }

    private static float radius(float y) {
        return Mth.lerp((y - BUTT) / (SHAFT_TOP - BUTT), THICK, THIN);
    }

    private void shaft(int matter) {
        surface(matter, grid(40, 18, (k, across) -> {
            float y = Mth.lerp(k, BUTT, SHAFT_TOP);
            return v(radius(y) * Mth.cos(Mth.TWO_PI * across), y, radius(y) * Mth.sin(Mth.TWO_PI * across));
        }), true);
    }

    /** From the belly on, the leaf gets thinner all the way to its point. */
    private static float drawnOut(float k) {
        return k < BELLY_AT ? 1 : leaf(k, 1);
    }

    /** Half the width of the leaf at each height. */
    private static float leaf(float along, float belly) {
        if (along < BELLY_AT) {
            return Mth.lerp(smooth(along / BELLY_AT), NECK, belly);
        }
        return belly * (1 - (float) Math.pow((along - BELLY_AT) / (1 - BELLY_AT), 1.4));
    }

    private void mounts(int metal, int ring, float belly) {
        mounts(metal, ring, belly, thinned(k -> leaf(k, belly)));
    }

    /** What stands on the ground, the leaf and its socket. */
    private void mounts(int metal, int ring, float belly, Function<Float, Float> thinner) {
        turned(metal, 18, 1, -1.045f, 0.0285f, -1.045f, 0.0335f, -1.050f, 0.0355f, -1.062f, 0.0355f, -1.067f, 0.0330f, -1.160f, 0.0325f, -1.168f, 0.0360f, -1.180f, 0.0360f, -1.188f, 0.0320f, -1.225f, 0.0190f, -1.243f, 0.0090f, -1.248f, 0);
        turned(metal, 18, 1, 0.462f, 0.025f, 0.462f, 0.0325f, 0.485f, 0.0315f, 0.560f, 0.0275f, 0.622f, 0.0205f, 0.690f, 0.0155f, 0.735f, 0.0060f, 0.750f, 0);
        turned(ring, 18, 1, 0.462f, 0.026f, 0.464f, 0.0340f, 0.470f, 0.0358f, 0.478f, 0.0358f, 0.484f, 0.0330f, 0.484f, 0.028f);
        turned(ring, 18, 1, 0.548f, 0.024f, 0.550f, 0.0305f, 0.556f, 0.0318f, 0.562f, 0.0305f, 0.564f, 0.024f);
        blade(LEAF_LOW, TIP, 0.0185f, k -> leaf(k, belly), thinner);
        largeur = 2 * belly;
    }

    /** A small carved plate under the leaf, that catches the blade of the other. */
    private void wings(float size, int hollow, int band) {
        Plate wings = Plate.mirrored(0.632f, 0.0270f, 0, 0.030f * size, 0.022f * size, 0.022f * size, 0.044f * size, 0.040f * size, 0.066f * size, 0.034f * size, 0.056f * size, 0.008f * size, 0.034f * size, -0.012f * size, 0.018f * size, -0.030f * size, 0, -0.036f * size);
        plate(wings, hollow, band, 0.0040f);
        raised(wings, band, 0.0028f, line(16, v(0.018 * size, 0.632 - 0.012 * size, 0), v(0.034 * size, 0.632 + 0.006 * size, 0), v(0.054 * size, 0.632 + 0.028 * size, 0)));
    }

    private void band(int matter, float y) {
        float at = radius(y);
        turned(matter, 18, 1, y - 0.009f, at - 0.004f, y - 0.009f, at + 0.0035f, y - 0.004f, at + 0.0055f, y + 0.004f, at + 0.0055f, y + 0.009f, at + 0.0035f, y + 0.009f, at - 0.004f);
    }

    /** A thread of gold that climbs the lacquer. */
    private void coil(float low, float high, float turns) {
        for (int start = 0; start < 2; start++) {
            float from = Mth.PI * start;
            round(GOLD, ligne(Math.round(40 * turns), k -> {
                float y = Mth.lerp(k, low, high);
                float angle = from + Mth.TWO_PI * turns * k;
                return v(radius(y) * Mth.cos(angle), y, radius(y) * Mth.sin(angle));
            }), at -> v(at.x, 0, at.z), k -> 0.0034f, k -> 0.0024f, 8);
        }
    }
}
