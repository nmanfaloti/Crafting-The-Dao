package net.ctd.ctdmod.client.forge.weapon;

import java.util.Map;

/** The swords of the Namgung: broad, straight and square, made for those who think themselves emperors of the sword. */
final class NamgungSword extends SectWeapon {
    private static final int SILVER = dyed(METAL, 0xC2CAD6), DULL = dyed(METAL, 0x7D8593), GOLD = dyed(METAL, 0xDDB04A), NIGHT = dyed(PAINT, 0x1A2C58), AZURE = dyed(GEM, 0x2E7CE0), LIVING_AZURE = dyed(SPIRIT_GEM, 0x2E7CE0), ETCHED = dyed(METAL, 0x9AA3B2);
    private static final float LOW = 0.02f, TIP = 1.18f, GUARD = -0.012f, POMMEL = -0.392f;

    private NamgungSword() {
        super(Map.of(HAIR, dyed(TRESS, 0x3E7CC4)));
    }

    /** Bare steel, cut square. */
    static NamgungSword disciple() {
        NamgungSword sword = new NamgungSword();
        sword.blade(LOW, TIP, 0.0130f, straight(0.043f, 0.86f, 0.91f));
        sword.collar(DULL, 0.043f, 0.034f);
        Plate guard = Plate.angular(GUARD, 0.0245f, 0, 0.022f, 0.074f, 0.022f, 0.090f, 0.010f, 0.090f, -0.012f, 0.040f, -0.020f, 0.026f, -0.032f, 0, -0.032f);
        sword.plate(guard, DULL, DULL, 0.0042f);
        sword.raised(guard, SILVER, 0.0028f, fret(0.062f, GUARD + 0.003f, 0.0110f, 1));
        sword.ferrule(DULL, DULL, -0.066f, -0.042f, 0.0300f);
        sword.wound(dyed(SILK, 0x2C4778), -0.340f, -0.064f, 26, SIDES, FLAT, 0.0024f, k -> 0.0255f);
        sword.ferrule(DULL, DULL, -0.360f, -0.338f, 0.0300f);
        sword.pommel(0.0340f, DULL, DULL);
        return sword;
    }

    /** Silver frets on night blue, a sapphire. */
    static NamgungSword expert() {
        NamgungSword sword = new NamgungSword();
        sword.blade(LOW, TIP + 0.01f, 0.0138f, straight(0.046f, 0.85f, 0.90f));
        sword.fullers(0.62f);
        sword.collar(DULL, 0.046f, 0.048f);
        Plate guard = Plate.angular(GUARD, 0.0262f, 0, 0.026f, 0.050f, 0.026f, 0.060f, 0.036f, 0.098f, 0.036f, 0.104f, 0.010f, 0.092f, -0.012f, 0.044f, -0.020f, 0.028f, -0.038f, 0, -0.038f);
        sword.plate(guard, NIGHT, SILVER, 0.0044f);
        sword.raised(guard, SILVER, 0.0030f, fret(0.076f, GUARD + 0.013f, 0.0135f, 1));
        sword.raised(guard, SILVER, 0.0026f, fret(0.041f, GUARD + 0.003f, 0.0095f, -1));
        sword.jewel(AZURE, SILVER, 0, GUARD - 0.004f, 0.0262f, 0.0125f, 0.0165f);
        sword.ferrule(DULL, SILVER, -0.070f, -0.044f, 0.0305f);
        sword.laces(dyed(PAINT, 0xB8C2D0), dyed(SILK, 0x1E3262), -0.342f, -0.068f);
        sword.ferrule(DULL, SILVER, -0.364f, -0.340f, 0.0305f);
        sword.pommel(0.0410f, NIGHT, SILVER);
        sword.raised(sword.cap(0.0410f), SILVER, 0.0024f, fret(0.021f, POMMEL - 0.002f, 0.0085f, 1));
        sword.tassel(v(0, -0.424, 0), v(0.010, -0.478, 0.004), 0.140f, 34);
        return sword;
    }

    /** Imperial gold, wings above the guard, sapphires. */
    static NamgungSword master() {
        NamgungSword sword = new NamgungSword();
        sword.blade(LOW, TIP + 0.04f, 0.0150f, straight(0.050f, 0.84f, 0.89f));
        sword.fullers(0.78f);
        for (int i = 0; i < 5; i++) {
            sword.chased(ETCHED, 0.0011f, 0.0003f, fret(0.0265f, 0.290f + 0.090f * i, 0.0068f, i % 2 * 2 - 1));
        }
        sword.collar(GOLD, 0.050f, 0.050f);
        sword.tongue(NIGHT, GOLD, 0.235f, 0.036f, 0.10f);
        sword.chased(GOLD, 0.0022f, 0.0020f, broken(v(0.004, 0.190, 0), v(0.004, 0.150, 0), v(0.013, 0.135, 0), v(0.013, 0.085, 0), v(0.022, 0.075, 0)));
        sword.jewel(LIVING_AZURE, GOLD, 0, 0.100f, 0.0165f, 0.0062f, 0.0125f);
        Plate guard = Plate.angular(GUARD, 0.0285f, 0, 0.034f, 0.054f, 0.034f, 0.066f, 0.056f, 0.088f, 0.062f, 0.122f, 0.062f, 0.112f, 0.034f, 0.118f, 0.026f, 0.106f, 0.004f, 0.086f, -0.014f, 0.048f, -0.022f, 0.032f, -0.046f, 0, -0.052f);
        sword.plate(guard, NIGHT, GOLD, 0.0046f);
        for (int i = 0; i < 3; i++) {
            sword.raised(guard, GOLD, 0.0029f, broken(v(0.026 + 0.006 * i, GUARD - 0.012 + 0.012 * i, 0), v(0.064 + 0.004 * i, GUARD + 0.002 + 0.013 * i, 0), v(0.090 + 0.006 * i, GUARD + 0.012 + 0.019 * i, 0)));
        }
        sword.jewel(LIVING_AZURE, GOLD, 0, GUARD - 0.004f, 0.0285f, 0.0155f, 0.0210f);
        sword.ferrule(DULL, GOLD, -0.080f, -0.052f, 0.0320f);
        sword.grip(NIGHT, -0.196f, -0.078f, 0.0268f);
        sword.ferrule(DULL, GOLD, -0.218f, -0.194f, 0.0305f);
        sword.grip(NIGHT, -0.342f, -0.216f, 0.0268f);
        sword.ferrule(DULL, GOLD, -0.368f, -0.340f, 0.0320f);
        sword.pommel(0.0480f, NIGHT, GOLD);
        sword.jewel(LIVING_AZURE, GOLD, 0, POMMEL, 0.0240f, 0.0110f, 0.0140f);
        sword.tassel(v(0, -0.424, 0), v(0.010, -0.484, 0.004), 0.170f, 40);
        return sword;
    }

    /** The sword of the emperor: broad and straight, a vein of azure up to its point, a crown for a guard. */
    static NamgungSword leader() {
        NamgungSword sword = new NamgungSword();
        sword.blade(LOW, TIP + 0.08f, 0.0165f, straight(0.060f, 0.88f, 0.89f));
        sword.drawn(NIGHT, k -> 0.0125f * (1 - 0.35f * k), 0.0002f, v(0, 0.06, 0), v(0, 0.50, 0), v(0, 0.98, 0));
        sword.drawn(LIVING_AZURE, k -> 0.0056f * (1 - 0.45f * k), 0.0012f, v(0, 0.14, 0), v(0, 0.52, 0), v(0, 0.95, 0));
        for (int side = -1; side <= 1; side += 2) {
            sword.drawn(GOLD, k -> 0.0014f, 0.0008f, v(side * 0.0140, 0.10, 0), v(side * 0.0120, 0.52, 0), v(side * 0.0085, 0.98, 0));
        }
        for (int i = 0; i < 6; i++) {
            sword.chased(ETCHED, 0.0012f, 0.0003f, fret(0.0310f, 0.250f + 0.095f * i, 0.0076f, i % 2 * 2 - 1));
        }
        sword.collar(GOLD, 0.060f, 0.052f);
        Plate crown = Plate.angular(GUARD, 0.0300f, 0, 0.060f, 0.030f, 0.040f, 0.058f, 0.040f, 0.072f, 0.104f, 0.090f, 0.050f, 0.112f, 0.092f, 0.120f, 0.044f, 0.152f, 0.064f, 0.142f, 0.010f, 0.108f, -0.016f, 0.056f, -0.024f, 0.036f, -0.050f, 0, -0.058f);
        sword.plate(crown, NIGHT, GOLD, 0.0050f);
        sword.raised(crown, GOLD, 0.0032f, broken(v(0.034, GUARD - 0.012, 0), v(0.070, GUARD + 0.002, 0), v(0.074, GUARD + 0.070, 0)));
        sword.raised(crown, GOLD, 0.0030f, broken(v(0.086, GUARD + 0.002, 0), v(0.108, GUARD + 0.012, 0), v(0.110, GUARD + 0.062, 0)));
        sword.jewel(LIVING_AZURE, GOLD, 0, GUARD + 0.002f, 0.0300f, 0.0190f, 0.0275f);
        sword.ferrule(DULL, GOLD, -0.090f, -0.062f, 0.0330f);
        sword.grip(NIGHT, -0.206f, -0.088f, 0.0276f);
        sword.ferrule(DULL, GOLD, -0.228f, -0.204f, 0.0315f);
        sword.grip(NIGHT, -0.342f, -0.226f, 0.0276f);
        sword.ferrule(DULL, GOLD, -0.368f, -0.340f, 0.0330f);
        sword.pommel(0.0540f, NIGHT, GOLD);
        sword.jewel(LIVING_AZURE, GOLD, 0, POMMEL, 0.0245f, 0.0130f, 0.0165f);
        sword.tassel(v(0, -0.426, 0), v(0.010, -0.488, 0.004), 0.200f, 46);
        return sword;
    }

    /** Two straight grooves up to a height. */
    private void fullers(float high) {
        for (int side = -1; side <= 1; side += 2) {
            drawn(DULL, k -> 0.0014f, 0.0002f, v(side * 0.012, 0.09, 0), v(side * 0.012, 0.5 * high, 0), v(side * 0.011, high, 0));
        }
    }

    private Plate cap(float wide) {
        return Plate.angular(POMMEL, 0.0235f, 0, 0.034f, 0.70f * wide, 0.034f, wide, 0.016f, wide, -0.014f, 0.66f * wide, -0.034f, 0, -0.034f);
    }

    private void pommel(float wide, int hollow, int band) {
        plate(cap(wide), hollow, band, 0.0043f);
    }
}
