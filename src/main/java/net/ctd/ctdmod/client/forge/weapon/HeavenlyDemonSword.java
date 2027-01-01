package net.ctd.ctdmod.client.forge.weapon;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;

import net.minecraft.util.Mth;

/** The swords of the cult of the Heavenly Demon: long, slim and black, in metal carved with flames, then set with rubies. */
final class HeavenlyDemonSword extends SectWeapon {
    private static final int NIGHT = dyed(METAL, 0x55525F), SMOKE = dyed(METAL, 0xA5A1B0), ETCHED = dyed(METAL, 0x8A8696), GOLD = dyed(METAL, 0xB08D4C), RUBY = dyed(GEM, 0xD01424), LIVING_RUBY = dyed(SPIRIT_GEM, 0xD01424);
    private static final float LOW = 0.02f, TIP = 1.19f, GUARD = -0.012f, POMMEL = -0.392f;

    private HeavenlyDemonSword(int steel) {
        this(steel, Map.of());
    }

    private HeavenlyDemonSword(int steel, Map<Integer, Integer> others) {
        super(dyes(steel, others));
    }

    private static Map<Integer, Integer> dyes(int steel, Map<Integer, Integer> others) {
        Map<Integer, Integer> all = new HashMap<>(others);
        all.put(STEEL, dyed(METAL, steel));
        all.put(HAIR, dyed(TRESS, 0x7C1220));
        return all;
    }

    /** Bare black iron. */
    static HeavenlyDemonSword disciple() {
        HeavenlyDemonSword sword = new HeavenlyDemonSword(0x7C7A86);
        sword.blade(LOW, TIP, 0.0130f, straight(0.040f, 0.82f, 0.91f));
        sword.collar(NIGHT, 0.040f, 0.036f);
        Plate guard = Plate.mirrored(GUARD, 0.0250f, 0, 0.026f, 0.040f, 0.020f, 0.082f, 0.034f, 0.088f, 0.010f, 0.060f, -0.014f, 0.028f, -0.022f, 0, -0.040f);
        sword.plate(guard, NIGHT, NIGHT, 0.0045f);
        sword.raised(guard, SMOKE, 0.0034f, line(16, v(0.006, GUARD - 0.026, 0), v(0.030, GUARD - 0.010, 0), v(0.054, GUARD + 0.004, 0), v(0.076, GUARD + 0.022, 0)));
        sword.raised(guard, SMOKE, 0.0028f, line(16, v(0.008, GUARD - 0.004, 0), v(0.030, GUARD + 0.007, 0), v(0.052, GUARD + 0.018, 0)));
        sword.ferrule(NIGHT, SMOKE, -0.066f, -0.042f, 0.0300f);
        sword.wound(dyed(SILK, 0x2A262C), -0.340f, -0.064f, 26, SIDES, FLAT, 0.0024f, k -> 0.0255f);
        sword.ferrule(NIGHT, SMOKE, -0.360f, -0.338f, 0.0300f);
        sword.pommel(0.0360f, NIGHT, SMOKE);
        return sword;
    }

    /** Flames of old gold around a ruby, on a blade with a dark fuller. */
    static HeavenlyDemonSword expert() {
        HeavenlyDemonSword sword = new HeavenlyDemonSword(0x5C5A66);
        sword.blade(LOW, TIP, 0.0140f, straight(0.043f, 0.80f, 0.89f));
        sword.collar(NIGHT, 0.043f, 0.042f);
        sword.tongue(NIGHT, GOLD, 0.185f, 0.031f, 0.15f);
        sword.chased(GOLD, 0.0024f, 0.0020f, line(20, v(0.003, 0.150, 0), v(0.012, 0.110, 0), v(0.006, 0.080, 0), v(0.020, 0.050, 0)));
        Plate guard = Plate.mirrored(GUARD, 0.0270f, 0, 0.034f, 0.034f, 0.026f, 0.066f, 0.044f, 0.104f, 0.060f, 0.108f, 0.026f, 0.088f, 0, 0.058f, -0.016f, 0.030f, -0.030f, 0, -0.054f);
        sword.plate(guard, NIGHT, GOLD, 0.0046f);
        sword.flames(guard, 1);
        sword.jewel(RUBY, GOLD, 0, GUARD - 0.002f, 0.0265f, 0.0130f, 0.0170f);
        sword.ferrule(NIGHT, GOLD, -0.078f, -0.050f, 0.0305f);
        sword.laces(dyed(PAINT, 0x5A0E18), dyed(SILK, 0x29252C), -0.342f, -0.076f);
        sword.ferrule(NIGHT, GOLD, -0.364f, -0.340f, 0.0305f);
        sword.pommel(0.0430f, NIGHT, GOLD);
        sword.tassel(v(0, -0.440, 0), v(0.010, -0.494, 0.004), 0.130f, 34);
        return sword;
    }

    /** The black blade of the elders, with a line of ruby in its fuller. */
    static HeavenlyDemonSword master() {
        HeavenlyDemonSword sword = new HeavenlyDemonSword(0x3E3C46);
        sword.blade(LOW, TIP + 0.05f, 0.0155f, straight(0.047f, 0.78f, 0.87f));
        for (int side = -1; side <= 1; side += 2) {
            sword.drawn(GOLD, k -> 0.0011f, 0.0003f, v(side * 0.0085, 0.24, 0), v(side * 0.0080, 0.50, 0), v(side * 0.0060, 0.74, 0), v(0, 0.92, 0));
        }
        sword.etched();
        sword.drawn(LIVING_RUBY, k -> 0.0034f * (1 - 0.8f * k), 0.0010f, v(0, 0.26, 0), v(0, 0.44, 0), v(0, 0.62, 0), v(0, 0.80, 0));
        sword.collar(NIGHT, 0.047f, 0.046f);
        sword.tongue(NIGHT, GOLD, 0.255f, 0.036f, 0.20f);
        sword.chased(GOLD, 0.0026f, 0.0020f, line(24, v(0.003, 0.215, 0), v(0.014, 0.165, 0), v(0.006, 0.125, 0), v(0.020, 0.085, 0), v(0.014, 0.050, 0)));
        sword.jewel(LIVING_RUBY, GOLD, 0, 0.088f, 0.0175f, 0.0065f, 0.0130f);
        Plate guard = Plate.mirrored(GUARD, 0.0295f, 0, 0.046f, 0.030f, 0.034f, 0.060f, 0.050f, 0.122f, 0.086f, 0.126f, 0.040f, 0.108f, 0.012f, 0.074f, -0.010f, 0.046f, -0.020f, 0.034f, -0.046f, 0, -0.068f);
        sword.plate(guard, NIGHT, GOLD, 0.0050f);
        sword.flames(guard, 1.18f);
        sword.raised(guard, GOLD, 0.0030f, line(16, v(0.004, GUARD - 0.056, 0), v(0.020, GUARD - 0.040, 0), v(0.032, GUARD - 0.016, 0)));
        sword.jewel(LIVING_RUBY, GOLD, 0, GUARD - 0.004f, 0.0290f, 0.0165f, 0.0220f);
        sword.ferrule(NIGHT, GOLD, -0.092f, -0.060f, 0.0320f);
        sword.laces(dyed(PAINT, 0x6E101C), dyed(SILK, 0x222026), -0.342f, -0.090f);
        sword.ferrule(NIGHT, GOLD, -0.368f, -0.340f, 0.0320f);
        sword.pommel(0.0500f, NIGHT, GOLD);
        sword.jewel(LIVING_RUBY, GOLD, 0, POMMEL - 0.004f, 0.0245f, 0.0110f, 0.0145f);
        sword.tassel(v(0, -0.440, 0), v(0.010, -0.500, 0.004), 0.165f, 40);
        return sword;
    }

    /** The sword of the Heavenly Demon: its black blade burns up to the point, and its guard opens as two wings of fire. */
    static HeavenlyDemonSword leader() {
        HeavenlyDemonSword sword = new HeavenlyDemonSword(0x2B2932, Map.of(EDGE, dyed(METAL, 0xB4303C)));
        Function<Float, Float> straight = straight(0.052f, 0.80f, 0.86f);
        sword.blade(LOW, TIP + 0.09f, 0.0160f, k -> straight.apply(k) * (1 + 0.15f * Mth.sin(34 * k) * Mth.clamp(6 * (k - 0.08f), 0, 1) * Mth.clamp(5 * (0.98f - k), 0, 1)));
        sword.etched();
        sword.drawn(LIVING_RUBY, k -> 0.0062f * (1 - 0.8f * k) * (1 + 0.35f * Mth.sin(40 * k)), 0.0010f, v(0, 0.20, 0), v(0.002, 0.42, 0), v(-0.002, 0.66, 0), v(0, 0.98, 0));
        sword.collar(NIGHT, 0.052f, 0.050f);
        Plate wings = Plate.mirrored(GUARD, 0.0310f, 0, 0.052f, 0.030f, 0.038f, 0.062f, 0.056f, 0.098f, 0.108f, 0.166f, 0.158f, 0.148f, 0.092f, 0.164f, 0.070f, 0.134f, 0.032f, 0.138f, 0.010f, 0.092f, -0.012f, 0.050f, -0.024f, 0.036f, -0.054f, 0, -0.084f);
        sword.plate(wings, NIGHT, GOLD, 0.0052f);
        sword.flames(wings, 1.35f);
        sword.raised(wings, GOLD, 0.0036f, line(24, v(0.034, GUARD + 0.012, 0), v(0.070, GUARD + 0.034, 0), v(0.104, GUARD + 0.084, 0), v(0.142, GUARD + 0.120, 0)));
        sword.jewel(LIVING_RUBY, GOLD, 0, GUARD - 0.004f, 0.0305f, 0.0200f, 0.0290f);
        sword.ferrule(NIGHT, GOLD, -0.106f, -0.074f, 0.0325f);
        sword.laces(dyed(PAINT, 0x1C1A20), dyed(SILK, 0x8E1420), -0.342f, -0.104f);
        sword.ferrule(NIGHT, GOLD, -0.368f, -0.340f, 0.0325f);
        sword.pommel(0.0560f, NIGHT, GOLD);
        sword.jewel(LIVING_RUBY, GOLD, 0, POMMEL - 0.004f, 0.0245f, 0.0135f, 0.0180f);
        sword.tassel(v(0, -0.444, 0), v(0.010, -0.505, 0.004), 0.200f, 48);
        return sword;
    }

    /** Fine flames all along the dark flats of the blade, thinner towards the point. */
    private void etched() {
        for (int i = 0; i < 13; i++) {
            float y = 0.275f + 0.050f * i;
            float size = 1 - 0.022f * i;
            chased(ETCHED, 0.0011f, 0.0003f, line(16, v(0.012 * size, y, 0), v(0.021 * size, y + 0.018, 0), v(0.017 * size, y + 0.036, 0), v(0.031 * size, y + 0.066, 0)));
            chased(ETCHED, 0.0009f, 0.0003f, line(12, v(0.021 * size, y + 0.018, 0), v(0.029 * size, y + 0.024, 0), v(0.031 * size, y + 0.040, 0)));
        }
    }

    /** Tongues of fire that go from the stone to the points of the guard. */
    private void flames(Plate guard, float size) {
        raised(guard, GOLD, 0.0042f, line(24, v(0.018 * size, GUARD - 0.022 * size, 0), v(0.044 * size, GUARD - 0.006 * size, 0), v(0.066 * size, GUARD + 0.016 * size, 0), v(0.078 * size, GUARD + 0.022 * size, 0), v(0.096 * size, GUARD + 0.050 * size, 0)));
        raised(guard, GOLD, 0.0034f, line(20, v(0.060 * size, GUARD - 0.006 * size, 0), v(0.080 * size, GUARD + 0.006 * size, 0), v(0.092 * size, GUARD + 0.020 * size, 0), v(0.099 * size, GUARD + 0.034 * size, 0)));
        raised(guard, GOLD, 0.0034f, line(20, v(0.020 * size, GUARD + 0.004 * size, 0), v(0.036 * size, GUARD + 0.010 * size, 0), v(0.048 * size, GUARD + 0.024 * size, 0), v(0.066 * size, GUARD + 0.034 * size, 0)));
    }

    /** A pointed cap. */
    private void pommel(float wide, int hollow, int metal) {
        Plate pommel = Plate.mirrored(POMMEL - 0.004f, 0.0235f, 0, 0.036f, 0.62f * wide, 0.034f, wide, 0.010f, 0.72f * wide, -0.014f, 0.34f * wide, -0.026f, 0, -0.050f);
        plate(pommel, hollow, metal, 0.0044f);
        raised(pommel, metal, 0.0030f, line(16, v(0.10 * wide, POMMEL - 0.044, 0), v(0.44 * wide, POMMEL - 0.020, 0), v(0.52 * wide, POMMEL, 0), v(0.80 * wide, POMMEL + 0.012, 0)));
    }
}
