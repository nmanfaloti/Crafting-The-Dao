package net.ctd.ctdmod.client.forge.weapon;

import java.util.Map;

import net.minecraft.util.Mth;
import org.joml.Vector3f;

/** The swords of Mount Hua: slim white steel in aged silver, where the plum blossom is carved, then set with stones. */
final class MountHuaSword extends SectWeapon {
    private static final int AGED = dyed(METAL, 0x7C7A88), SILVER = dyed(METAL, 0xD2D6E0), GARNET = dyed(GEM, 0xD0305E), LIVING_GARNET = dyed(SPIRIT_GEM, 0xD0305E), WHITE_JADE = dyed(JADE, 0xDCE8DC), ENGRAVED = dyed(METAL, 0x787684);
    private static final float LOW = 0.02f, TIP = 1.18f, GUARD = -0.012f, POMMEL = -0.392f;

    private static final int INK = dyed(PAINT, 0x26242E), OLD_WOOD = dyed(TIMBER, 0x5A3A38), PLUM = dyed(PAINT, 0xD9577E), ROSE = dyed(PAINT, 0xEFA9BE), PISTIL = dyed(METAL, 0xF2C94C);

    private MountHuaSword() {
        this(Map.of(HAIR, dyed(TRESS, 0xC24468)));
    }

    private MountHuaSword(Map<Integer, Integer> matters) {
        super(matters);
    }

    /** Aged iron, one carved flower. */
    static MountHuaSword disciple() {
        MountHuaSword sword = new MountHuaSword();
        sword.blade(LOW, TIP, 0.0125f, straight(0.037f, 0.80f, 0.90f));
        sword.collar(AGED, 0.037f, 0.034f);
        Plate guard = Plate.mirrored(GUARD, 0.0250f, 0, 0.026f, 0.034f, 0.020f, 0.070f, 0.024f, 0.086f, 0.006f, 0.070f, -0.012f, 0.034f, -0.020f, 0, -0.030f);
        sword.plate(guard, AGED, AGED, 0.0045f);
        sword.raised(guard, AGED, 0.0036f, volute(0.062f, GUARD + 0.006f, 0.0110f, 3.4f, 1.1f, 0.026f, GUARD - 0.010f));
        sword.rosette(SILVER, 0, GUARD, 0.0245f, 0.0200f);
        sword.ferrule(AGED, AGED, -0.066f, -0.042f, 0.0300f);
        sword.wound(dyed(SILK, 0x4B4652), -0.340f, -0.064f, 26, SIDES, FLAT, 0.0024f, k -> 0.0255f);
        sword.ferrule(AGED, AGED, -0.360f, -0.338f, 0.0300f);
        Plate pommel = Plate.mirrored(POMMEL, 0.0220f, 0, 0.036f, 0.026f, 0.032f, 0.040f, 0.008f, 0.032f, -0.018f, 0, -0.028f);
        sword.plate(pommel, AGED, AGED, 0.0042f);
        sword.rosette(AGED, 0, POMMEL, 0.0215f, 0.0170f);
        sword.tassel(v(0, -0.418, 0), v(0.010, -0.470, 0.004), 0.110f, 28);
        return sword;
    }

    /** Silver clouds around a garnet. */
    static MountHuaSword expert() {
        MountHuaSword sword = new MountHuaSword();
        sword.blade(LOW, TIP, 0.0130f, straight(0.039f, 0.78f, 0.89f));
        sword.collar(AGED, 0.039f, 0.040f);
        sword.tongue(AGED, SILVER, 0.170f, 0.030f, 0.25f);
        sword.chased(SILVER, 0.0024f, 0.0020f, volute(0.0095f, 0.075f, 0.0080f, 4.2f, 1.1f, 0.003f, 0.128f, 0.012f, 0.100f));
        Plate guard = Plate.mirrored(GUARD, 0.0265f, 0, 0.030f, 0.030f, 0.026f, 0.062f, 0.042f, 0.094f, 0.034f, 0.101f, 0.008f, 0.078f, -0.010f, 0.045f, -0.020f, 0.022f, -0.036f, 0, -0.042f);
        sword.plate(guard, AGED, SILVER, 0.0046f);
        sword.raised(guard, SILVER, 0.0040f, volute(0.074f, GUARD + 0.016f, 0.0165f, 3.6f, 1.4f, 0.026f, GUARD - 0.020f, 0.044f, GUARD - 0.006f));
        sword.raised(guard, SILVER, 0.0030f, volute(0.040f, GUARD + 0.018f, 0.0085f, 5.0f, -1.1f, 0.060f, GUARD - 0.004f));
        sword.rosette(SILVER, 0, GUARD, 0.0265f, 0.0270f);
        sword.jewel(GARNET, SILVER, 0, GUARD, 0.0300f, 0.0098f, 0.0098f);
        sword.ferrule(AGED, SILVER, -0.070f, -0.044f, 0.0305f);
        sword.laces(dyed(PAINT, 0x2A2730), dyed(SILK, 0x5E5468), -0.342f, -0.068f);
        sword.ferrule(AGED, SILVER, -0.364f, -0.340f, 0.0305f);
        sword.pommel(0.0470f, SILVER);
        sword.jewel(GARNET, SILVER, 0, POMMEL - 0.004f, 0.0245f, 0.0085f, 0.0085f);
        sword.tassel(v(0, -0.434, 0), v(0.010, -0.490, 0.004), 0.140f, 34);
        return sword;
    }

    /** White jade in silver, and the branch of the mountain engraved along the blade. */
    static MountHuaSword master() {
        MountHuaSword sword = new MountHuaSword();
        sword.blade(LOW, TIP + 0.03f, 0.0140f, straight(0.042f, 0.76f, 0.88f));
        sword.branch(ENGRAVED, ENGRAVED, SILVER, 1);
        sword.collar(AGED, 0.042f, 0.044f);
        sword.tongue(AGED, SILVER, 0.235f, 0.033f, 0.30f);
        sword.chased(SILVER, 0.0026f, 0.0020f, volute(0.0120f, 0.078f, 0.0095f, 4.2f, 1.2f, 0.004f, 0.190f, 0.013f, 0.130f));
        sword.jewel(LIVING_GARNET, SILVER, 0, 0.120f, 0.0160f, 0.0060f, 0.0105f);
        Plate guard = Plate.mirrored(GUARD, 0.0285f, 0, 0.040f, 0.028f, 0.032f, 0.055f, 0.050f, 0.085f, 0.058f, 0.112f, 0.040f, 0.118f, 0.014f, 0.098f, -0.004f, 0.066f, -0.012f, 0.036f, -0.030f, 0.018f, -0.044f, 0, -0.050f);
        sword.plate(guard, AGED, SILVER, 0.0050f);
        sword.raised(guard, SILVER, 0.0044f, volute(0.088f, GUARD + 0.028f, 0.0200f, 3.7f, 1.6f, 0.020f, GUARD - 0.030f, 0.046f, GUARD - 0.010f));
        sword.raised(guard, SILVER, 0.0034f, volute(0.048f, GUARD + 0.027f, 0.0110f, 5.0f, -1.2f, 0.076f, GUARD - 0.002f));
        sword.raised(guard, SILVER, 0.0028f, volute(0.101f, GUARD + 0.007f, 0.0060f, 2.2f, -1.0f, 0.070f, GUARD - 0.006f));
        sword.rosette(SILVER, 0, GUARD, 0.0285f, 0.0330f);
        sword.jewel(LIVING_GARNET, SILVER, 0, GUARD, 0.0330f, 0.0125f, 0.0125f);
        sword.ferrule(AGED, SILVER, -0.076f, -0.046f, 0.0315f);
        sword.turned(WHITE_JADE, SIDES, FLAT, -0.194f, 0.0262f, -0.170f, 0.0282f, -0.130f, 0.0290f, -0.095f, 0.0280f, -0.074f, 0.0266f);
        sword.ferrule(AGED, SILVER, -0.216f, -0.192f, 0.0300f);
        sword.turned(WHITE_JADE, SIDES, FLAT, -0.340f, 0.0262f, -0.315f, 0.0280f, -0.275f, 0.0288f, -0.238f, 0.0280f, -0.214f, 0.0262f);
        sword.ferrule(AGED, SILVER, -0.366f, -0.338f, 0.0315f);
        sword.pommel(0.0530f, SILVER);
        sword.rosette(SILVER, 0, POMMEL - 0.004f, 0.0245f, 0.0230f);
        sword.jewel(LIVING_GARNET, SILVER, 0, POMMEL - 0.004f, 0.0275f, 0.0080f, 0.0080f);
        sword.bead(WHITE_JADE, v(0.002, -0.458, 0), 0.0135f, 0.0135f, 0.0135f);
        sword.tassel(v(0, -0.434, 0), v(0.010, -0.505, 0.004), 0.170f, 40);
        return sword;
    }

    /** White steel in ink and silver: the branch is in flower on the blade, and real wood grows around its foot. */
    static MountHuaSword leader() {
        MountHuaSword sword = new MountHuaSword(Map.of(HAIR, dyed(TRESS, 0xD9577E), STEEL, dyed(METAL, 0xE6E4EE), EDGE, dyed(METAL, 0xF6EEF4)));
        sword.blade(LOW, TIP + 0.07f, 0.0150f, straight(0.046f, 0.76f, 0.86f));
        sword.branch(INK, PLUM, PISTIL, 1.45f);
        sword.collar(AGED, 0.046f, 0.046f);
        sword.tongue(INK, SILVER, 0.215f, 0.035f, 0.30f);
        sword.jewel(LIVING_GARNET, SILVER, 0, 0.112f, 0.0170f, 0.0070f, 0.0125f);
        Plate guard = new Plate(v(0, GUARD, 0), ligne(80, k -> petal(0.066f, 0.030f, k)), 0.0300f);
        sword.plate(guard, INK, SILVER, 0.0052f);
        for (int side = -1; side <= 1; side += 2) {
            sword.bough(side);
        }
        sword.rosette(SILVER, 0, GUARD, 0.0300f, 0.0400f);
        sword.jewel(LIVING_GARNET, SILVER, 0, GUARD, 0.0350f, 0.0145f, 0.0145f);
        sword.ferrule(AGED, SILVER, -0.092f, -0.062f, 0.0320f);
        sword.turned(WHITE_JADE, SIDES, FLAT, -0.200f, 0.0265f, -0.180f, 0.0284f, -0.145f, 0.0292f, -0.110f, 0.0282f, -0.090f, 0.0268f);
        sword.ferrule(INK, SILVER, -0.224f, -0.198f, 0.0304f);
        sword.turned(WHITE_JADE, SIDES, FLAT, -0.340f, 0.0265f, -0.318f, 0.0282f, -0.281f, 0.0290f, -0.244f, 0.0282f, -0.222f, 0.0265f);
        sword.ferrule(AGED, SILVER, -0.366f, -0.338f, 0.0320f);
        Plate pommel = new Plate(v(0, POMMEL - 0.006f, 0), ligne(60, k -> petal(0.043f, 0.020f, k).add(0, POMMEL - 0.006f - GUARD, 0)), 0.0250f);
        sword.plate(pommel, INK, SILVER, 0.0044f);
        sword.rosette(SILVER, 0, POMMEL - 0.006f, 0.0250f, 0.0250f);
        sword.jewel(LIVING_GARNET, SILVER, 0, POMMEL - 0.006f, 0.0285f, 0.0088f, 0.0088f);
        sword.bead(WHITE_JADE, v(0.002, -0.460, 0), 0.0140f, 0.0140f, 0.0140f);
        sword.tassel(v(0, -0.438, 0), v(0.012, -0.510, 0.004), 0.200f, 44);
        return sword;
    }

    /** Outline of a flower of five petals around the guard, one of them up the blade. */
    private static Vector3f petal(float far, float notch, float k) {
        float angle = Mth.HALF_PI + Mth.TWO_PI * k;
        float radius = far - notch * (float) Math.pow(1 - Mth.abs(Mth.cos(2.5f * (angle - Mth.HALF_PI))), 1.6);
        return v(radius * Mth.cos(angle), GUARD + radius * Mth.sin(angle), 0);
    }

    /** Old wood that leaves the guard on a side and climbs along the blade without touching its edge. */
    private void bough(int side) {
        Vector3f[] wood = line(40, v(side * 0.040, GUARD, 0), v(side * 0.082, GUARD - 0.012, 0.004), v(side * 0.112, 0.022, -0.004), v(side * 0.090, 0.066, 0.004), v(side * 0.070, 0.104, -0.002), v(side * 0.076, 0.150 + 0.02 * side, 0));
        round(OLD_WOOD, wood, at -> v(0, 0, 1), k -> 0.0100f * (1 - 0.72f * k), k -> 0.0095f * (1 - 0.72f * k), 10);
        round(OLD_WOOD, line(12, v(side * 0.110, 0.018, 0), v(side * 0.134, 0.034, 0.003), v(side * 0.140, 0.058, 0)), at -> v(0, 0, 1), k -> 0.0052f * (1 - 0.6f * k), k -> 0.0052f * (1 - 0.6f * k), 8);
        blossom(PLUM, side * 0.110f, 0.018f, 0.0190f);
        blossom(ROSE, side * 0.140f, 0.062f, 0.0150f);
        blossom(PLUM, side * 0.077f, 0.152f + 0.02f * side, 0.0165f);
    }

    /** A flower in volume, seen from both sides. */
    private void blossom(int petals, float x, float y, float radius) {
        rosette(petals, x, y, 0.0085f, radius);
        for (int front = -1; front <= 1; front += 2) {
            bead(PISTIL, v(x, y, front * 0.0125), 0.24f * radius, 0.24f * radius, 0.20f * radius);
        }
    }

    /** Thin and nearly of the colour of the steel on the blade of a master. */
    private void branch(int wood, int petals, int hearts, float size) {
        drawn(wood, k -> size * 0.0026f * (1 - 0.75f * k), 0.0002f, v(0, 0.23, 0), v(0.009, 0.34, 0), v(-0.008, 0.46, 0), v(0.007, 0.58, 0), v(-0.003, 0.70, 0), v(0.002, 0.80, 0));
        drawn(wood, k -> size * 0.0015f * (1 - 0.6f * k), 0.0002f, v(0.009, 0.345, 0), v(0.020, 0.39, 0), v(0.021, 0.43, 0));
        drawn(wood, k -> size * 0.0015f * (1 - 0.6f * k), 0.0002f, v(-0.008, 0.465, 0), v(-0.019, 0.51, 0), v(-0.019, 0.55, 0));
        float[][] flowers = {{0.009f, 0.340f, 0.0100f}, {0.021f, 0.435f, 0.0080f}, {-0.008f, 0.460f, 0.0100f}, {-0.019f, 0.555f, 0.0076f}, {0.007f, 0.580f, 0.0090f}, {-0.003f, 0.700f, 0.0076f}, {0.002f, 0.800f, 0.0060f}};
        for (int i = 0; i < flowers.length; i++) {
            flower(petals, hearts, flowers[i][0], flowers[i][1], size * flowers[i][2], i);
        }
    }

    private void pommel(float wide, int metal) {
        Plate pommel = Plate.mirrored(POMMEL - 0.004f, 0.0240f, 0, 0.036f, 0.5f * wide, 0.036f, 0.80f * wide, 0.022f, wide, 0.002f, 0.84f * wide, -0.018f, 0.46f * wide, -0.024f, 0.20f * wide, -0.036f, 0, -0.042f);
        plate(pommel, AGED, metal, 0.0044f);
        raised(pommel, metal, 0.0032f, volute(0.68f * wide, POMMEL - 0.002f, 0.0100f, 4.4f, 1.2f, 0.12f * wide, POMMEL - 0.032f));
    }
}
