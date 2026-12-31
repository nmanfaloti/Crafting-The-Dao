package net.ctd.ctdmod.client.forge.weapon;

import java.util.Map;
import java.util.function.Function;

import org.joml.Vector3f;

import net.minecraft.util.Mth;

/** The swords of the Taoists of the Dragon and Tiger: peach wood that ghosts fear, bronze, cinnabar and the seven stars of the Dipper. */
final class TaoistSword extends SectWeapon {
    private static final int PEACH = dyed(TIMBER, 0xB06A3C), CHARRED = dyed(TIMBER, 0x4A2A20), BRONZE = dyed(METAL, 0x8A6A3C), GOLD = dyed(METAL, 0xE0B244), CINNABAR = dyed(PAINT, 0xB3261E), AMBER = dyed(GEM, 0xF09A18), LIVING_AMBER = dyed(SPIRIT_GEM, 0xF09A18), NIGHT = dyed(PAINT, 0x24345C);
    private static final float LOW = 0.02f, TIP = 1.17f, GUARD = -0.012f, POMMEL = -0.392f;
    /** The Dipper: across the blade, then along it. */
    private static final float[][] STARS = {{-0.013f, 0.300f}, {0.010f, 0.372f}, {-0.006f, 0.440f}, {0.010f, 0.508f}, {-0.009f, 0.570f}, {0.007f, 0.650f}, {-0.004f, 0.735f}};

    private TaoistSword(Map<Integer, Integer> instead) {
        super(instead);
    }

    /** All of peach wood, as those that are carved on the mountain. */
    static TaoistSword disciple() {
        TaoistSword sword = new TaoistSword(Map.of(STEEL, PEACH, EDGE, dyed(TIMBER, 0xC98A56), HAIR, dyed(TRESS, 0xB3261E)));
        sword.blade(LOW, TIP - 0.02f, 0.0150f, straight(0.042f, 0.80f, 0.90f));
        sword.glyphs(CINNABAR, 0.0019f, 3);
        sword.collar(BRONZE, 0.042f, 0.034f);
        Plate guard = sword.guard(0.0250f, 0.92f, PEACH, BRONZE);
        sword.raised(guard, BRONZE, 0.0030f, volute(0.062f, GUARD + 0.006f, 0.0105f, 3.4f, 1.1f, 0.026f, GUARD - 0.010f));
        sword.ferrule(BRONZE, BRONZE, -0.066f, -0.042f, 0.0300f);
        sword.wound(dyed(SILK, 0x9C2A20), -0.340f, -0.064f, 26, SIDES, FLAT, 0.0024f, k -> 0.0255f);
        sword.ferrule(BRONZE, BRONZE, -0.360f, -0.338f, 0.0300f);
        sword.pommel(0.0350f, PEACH, BRONZE);
        sword.tassel(v(0, -0.424, 0), v(0.010, -0.474, 0.004), 0.120f, 28);
        return sword;
    }

    /** Steel with the Dipper set in it, a handle of peach wood. */
    static TaoistSword expert() {
        TaoistSword sword = new TaoistSword(Map.of(HAIR, dyed(TRESS, 0xB3261E)));
        sword.blade(LOW, TIP + 0.01f, 0.0130f, straight(0.040f, 0.80f, 0.89f));
        sword.dipper(0.0050f, BRONZE, GOLD);
        sword.collar(BRONZE, 0.040f, 0.042f);
        sword.tongue(NIGHT, GOLD, 0.180f, 0.030f, 0.20f);
        Plate guard = sword.guard(0.0262f, 1, NIGHT, GOLD);
        sword.raised(guard, GOLD, 0.0034f, volute(0.072f, GUARD + 0.010f, 0.0145f, 3.6f, 1.4f, 0.028f, GUARD - 0.018f, 0.046f, GUARD - 0.008f));
        sword.taiji(dyed(PAINT, 0xEEE4C8), CINNABAR, GOLD, GUARD, 0.0272f, 0.0185f);
        sword.ferrule(BRONZE, GOLD, -0.070f, -0.044f, 0.0305f);
        sword.grip(PEACH, -0.342f, -0.068f, 0.0268f);
        sword.ferrule(BRONZE, GOLD, -0.364f, -0.340f, 0.0305f);
        sword.pommel(0.0420f, NIGHT, GOLD);
        sword.jewel(AMBER, GOLD, 0, POMMEL, 0.0240f, 0.0095f, 0.0095f);
        sword.tassel(v(0, -0.424, 0), v(0.010, -0.482, 0.004), 0.145f, 34);
        return sword;
    }

    /** Peach wood that lightning struck, between two edges of steel. */
    static TaoistSword master() {
        TaoistSword sword = new TaoistSword(Map.of(STEEL, CHARRED, HAIR, dyed(TRESS, 0xD9A52E)));
        sword.blade(LOW, TIP + 0.04f, 0.0155f, straight(0.046f, 0.80f, 0.88f));
        sword.dipper(0.0062f, GOLD, LIVING_AMBER);
        sword.collar(BRONZE, 0.046f, 0.046f);
        sword.tongue(CINNABAR, GOLD, 0.240f, 0.035f, 0.25f);
        sword.chased(GOLD, 0.0024f, 0.0020f, broken(v(0.004, 0.195, 0), v(0.013, 0.155, 0), v(0.007, 0.145, 0), v(0.018, 0.100, 0), v(0.011, 0.092, 0), v(0.022, 0.056, 0)));
        sword.jewel(LIVING_AMBER, GOLD, 0, 0.088f, 0.0170f, 0.0062f, 0.0115f);
        Plate guard = sword.guard(0.0285f, 1.17f, NIGHT, GOLD);
        sword.raised(guard, GOLD, 0.0038f, volute(0.086f, GUARD + 0.013f, 0.0170f, 3.6f, 1.5f, 0.034f, GUARD - 0.022f, 0.056f, GUARD - 0.010f));
        sword.raised(guard, GOLD, 0.0028f, volute(0.048f, GUARD + 0.015f, 0.0085f, 5.0f, -1.1f, 0.070f, GUARD - 0.006f));
        sword.taiji(dyed(PAINT, 0xEEE4C8), CINNABAR, GOLD, GUARD, 0.0295f, 0.0225f);
        sword.ferrule(BRONZE, GOLD, -0.078f, -0.050f, 0.0318f);
        sword.laces(dyed(PAINT, 0x7A1C16), dyed(SILK, 0xC8952C), -0.342f, -0.076f);
        sword.ferrule(BRONZE, GOLD, -0.368f, -0.340f, 0.0318f);
        sword.pommel(0.0490f, NIGHT, GOLD);
        sword.jewel(LIVING_AMBER, GOLD, 0, POMMEL, 0.0245f, 0.0125f, 0.0125f);
        sword.hangingRing(GOLD, -0.452f, 0.0170f, 0.0060f);
        sword.tassel(v(0, -0.468, 0), v(0.010, -0.525, 0.004), 0.170f, 40);
        return sword;
    }

    /** A piece of the night sky for a blade: the river of heaven runs along it, and the seven stars shine there. */
    static TaoistSword leader() {
        TaoistSword sword = new TaoistSword(Map.of(STEEL, dyed(METAL, 0x35428C), EDGE, dyed(METAL, 0xE6E4F6), HAIR, dyed(TRESS, 0x4A3FA0)));
        sword.blade(LOW, TIP + 0.06f, 0.0150f, straight(0.049f, 0.80f, 0.87f));
        sword.river();
        sword.dipper(0.0092f, GOLD, LIVING_AMBER);
        sword.collar(GOLD, 0.049f, 0.048f);
        Plate rays = Plate.angular(GUARD, 0.0290f, 0, 0.078f, 0.018f, 0.034f, 0.062f, 0.062f, 0.050f, 0.024f, 0.146f, 0.010f, 0.052f, -0.014f, 0.066f, -0.050f, 0.018f, -0.032f, 0, -0.066f);
        sword.plate(rays, NIGHT, GOLD, 0.0048f);
        sword.raised(rays, GOLD, 0.0030f, line(12, v(0.034, GUARD + 0.008, 0), v(0.080, GUARD + 0.009, 0), v(0.122, GUARD + 0.009, 0)));
        sword.jewel(LIVING_AMBER, GOLD, 0, GUARD, 0.0295f, 0.0205f, 0.0205f);
        sword.ferrule(BRONZE, GOLD, -0.096f, -0.068f, 0.0318f);
        sword.laces(NIGHT, dyed(SILK, 0xC8952C), -0.342f, -0.094f);
        sword.ferrule(BRONZE, GOLD, -0.368f, -0.340f, 0.0318f);
        sword.pommel(0.0520f, NIGHT, GOLD);
        sword.taiji(dyed(PAINT, 0xEEE4C8), NIGHT, GOLD, POMMEL, 0.0240f, 0.0175f);
        sword.hangingRing(GOLD, -0.456f, 0.0190f, 0.0066f);
        sword.tassel(v(0, -0.474, 0), v(0.010, -0.532, 0.004), 0.195f, 46);
        return sword;
    }

    /** A pale band that winds between the stars, with dust on both sides of it. */
    private void river() {
        int pale = dyed(METAL, 0x7F86DC);
        int dust = dyed(METAL, 0xD8DCFF);
        Function<Float, Float> aside = y -> 0.016f * Mth.sin(9 * y);
        Vector3f[] middle = new Vector3f[10];
        for (int i = 0; i < middle.length; i++) {
            float y = 0.10f + 0.105f * i;
            middle[i] = v(aside.apply(y), y, 0);
        }
        drawn(pale, k -> 0.0085f * Mth.sin(Mth.PI * (0.10f + 0.86f * k)), 0.0002f, middle);
        for (int i = 0; i < 34; i++) {
            float y = 0.10f + 0.028f * i;
            float far = aside.apply(y) + 0.013f * Mth.sin(i * 2.4f);
            float size = 0.0013f + 0.0008f * Mth.abs(Mth.sin(i * 1.7f));
            stamp(dust, Mth.clamp(far, -0.030f, 0.030f), y, 0.0010f, angle -> size);
        }
    }

    private Plate guard(float thick, float size, int hollow, int band) {
        Plate guard = Plate.mirrored(GUARD, thick, 0, 0.030f * size, 0.040f * size, 0.026f * size, 0.072f * size, 0.032f * size, 0.098f * size, 0.018f * size, 0.096f * size, -0.006f * size, 0.066f * size, -0.016f * size, 0.034f * size, -0.028f * size, 0, -0.040f * size);
        plate(guard, hollow, band, 0.0045f);
        return guard;
    }

    private void pommel(float wide, int hollow, int band) {
        plate(Plate.mirrored(POMMEL, 0.0235f, 0, 0.036f, 0.66f * wide, 0.028f, wide, 0.002f, 0.70f * wide, -0.024f, 0, -0.036f), hollow, band, 0.0043f);
    }

    /** Seven stars and the line that joins them. */
    private void dipper(float size, int line, int star) {
        for (int i = 0; i < STARS.length; i++) {
            if (i > 0) {
                drawn(line, k -> 0.0011f, 0.0003f, v(STARS[i - 1][0], STARS[i - 1][1], 0), v(STARS[i][0], STARS[i][1], 0));
            }
            float still = size;
            stamp(GOLD, STARS[i][0], STARS[i][1], 0.0012f, angle -> 1.35f * still);
            stamp(star, STARS[i][0], STARS[i][1], 0.0026f, angle -> still);
        }
    }

    /** Signs of a talisman painted along the blade. */
    private void glyphs(int ink, float half, int signs) {
        for (int i = 0; i < signs; i++) {
            float y = 0.20f + 0.19f * i;
            drawn(ink, k -> half * (1 - 0.4f * k), 0.0002f, v(0, y + 0.080, 0), v(0.002, y + 0.030, 0), v(-0.002, y - 0.050, 0));
            drawn(ink, k -> half * (1 - 0.4f * k), 0.0002f, v(-0.016, y + 0.052, 0), v(0, y + 0.058, 0), v(0.016, y + 0.050, 0));
            drawn(ink, k -> half * (1 - 0.4f * k), 0.0002f, v(-0.018, y + 0.018, 0), v(0.010, y + 0.026, 0), v(0.016, y + 0.008, 0), v(-0.008, y - 0.004, 0), v(-0.017, y - 0.024, 0), v(0.012, y - 0.026, 0));
        }
    }
}
