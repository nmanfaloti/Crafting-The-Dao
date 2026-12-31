package net.ctd.ctdmod.client.forge.weapon;

import java.util.Map;

import net.minecraft.util.Mth;

/** The swords of Wudang: narrow and supple, in pearl grey silver and deep blue, with the two halves of the world in their guard. */
final class WudangSword extends SectWeapon {
    private static final int GREY = dyed(METAL, 0x7E8896), PEARL = dyed(METAL, 0xD6DDE6), BLUE = dyed(PAINT, 0x26416B), INK = dyed(PAINT, 0x1D2430), MIST = dyed(JADE, 0xE6ECE8), JADE_GREEN = dyed(GEM, 0x8FC4A8), LIVING_JADE_GREEN = dyed(SPIRIT_GEM, 0x8FC4A8), ETCHED = dyed(METAL, 0x8E98A6);
    private static final float LOW = 0.02f, TIP = 1.19f, GUARD = -0.012f, POMMEL = -0.394f;

    private WudangSword() {
        super(Map.of(HAIR, dyed(TRESS, 0x35588E)));
    }

    /** Grey iron, a wave on each side. */
    static WudangSword disciple() {
        WudangSword sword = new WudangSword();
        sword.blade(LOW, TIP, 0.0120f, straight(0.035f, 0.78f, 0.88f));
        sword.collar(GREY, 0.035f, 0.034f);
        Plate guard = sword.wave(0.0245f, 0.92f, GREY);
        sword.raised(guard, GREY, 0.0034f, volute(0.066f, GUARD - 0.006f, 0.0090f, 1.2f, -1.1f, 0.012f, GUARD - 0.012f, 0.040f, GUARD + 0.006f));
        sword.ferrule(GREY, GREY, -0.066f, -0.042f, 0.0300f);
        sword.wound(dyed(SILK, 0x3A4A66), -0.340f, -0.064f, 26, SIDES, FLAT, 0.0024f, k -> 0.0255f);
        sword.ferrule(GREY, GREY, -0.360f, -0.338f, 0.0300f);
        sword.pommel(0.0350f, GREY);
        sword.tassel(v(0, -0.424, 0), v(0.010, -0.474, 0.004), 0.120f, 28);
        return sword;
    }

    /** The halves of the world in the guard, clouds of silver on each side. */
    static WudangSword expert() {
        WudangSword sword = new WudangSword();
        sword.blade(LOW, TIP + 0.01f, 0.0125f, straight(0.037f, 0.77f, 0.87f));
        sword.collar(GREY, 0.037f, 0.040f);
        sword.tongue(BLUE, PEARL, 0.165f, 0.028f, 0.25f);
        Plate guard = sword.wave(0.0260f, 1, PEARL);
        sword.clouds(guard, 1);
        sword.taiji(MIST, INK, PEARL, GUARD - 0.001f, 0.0270f, 0.0185f);
        sword.ferrule(GREY, PEARL, -0.070f, -0.044f, 0.0305f);
        sword.laces(dyed(PAINT, 0xAEBCC8), dyed(SILK, 0x2C4672), -0.342f, -0.068f);
        sword.ferrule(GREY, PEARL, -0.364f, -0.340f, 0.0305f);
        sword.pommel(0.0420f, PEARL);
        sword.jewel(JADE_GREEN, PEARL, 0, POMMEL, 0.0240f, 0.0095f, 0.0095f);
        sword.tassel(v(0, -0.430, 0), v(0.010, -0.486, 0.004), 0.150f, 34);
        return sword;
    }

    /** Blue lacquer and pale jade; the wind is etched along the blade. */
    static WudangSword master() {
        WudangSword sword = new WudangSword();
        sword.blade(LOW, TIP + 0.04f, 0.0130f, straight(0.040f, 0.75f, 0.86f));
        for (int i = 0; i < 4; i++) {
            float y = 0.27f + 0.135f * i;
            sword.chased(ETCHED, 0.0012f, 0.0003f, volute(0.0165f, y + 0.020f, 0.0080f, 2.6f, -1.2f, 0.011f, y + 0.120f, 0.013f, y + 0.070f));
        }
        sword.collar(GREY, 0.040f, 0.044f);
        sword.tongue(BLUE, PEARL, 0.225f, 0.031f, 0.30f);
        sword.chased(PEARL, 0.0024f, 0.0020f, volute(0.0110f, 0.076f, 0.0088f, 4.2f, 1.2f, 0.003f, 0.180f, 0.012f, 0.125f));
        sword.jewel(LIVING_JADE_GREEN, PEARL, 0, 0.112f, 0.0155f, 0.0058f, 0.0105f);
        Plate guard = sword.wave(0.0280f, 1.16f, PEARL);
        sword.clouds(guard, 1.16f);
        sword.taiji(MIST, INK, PEARL, GUARD - 0.001f, 0.0290f, 0.0225f);
        sword.ferrule(GREY, PEARL, -0.076f, -0.048f, 0.0315f);
        sword.grip(BLUE, -0.194f, -0.074f, 0.0264f);
        sword.ferrule(GREY, PEARL, -0.216f, -0.192f, 0.0300f);
        sword.grip(BLUE, -0.340f, -0.214f, 0.0264f);
        sword.ferrule(GREY, PEARL, -0.366f, -0.338f, 0.0315f);
        for (int part = 0; part < 2; part++) {
            float y = part == 0 ? -0.134f : -0.277f;
            sword.jewel(LIVING_JADE_GREEN, PEARL, 0, y, 0.0215f, 0.0065f, 0.0140f);
        }
        sword.pommel(0.0480f, PEARL);
        sword.taiji(MIST, INK, PEARL, POMMEL, 0.0235f, 0.0135f);
        sword.hangingRing(dyed(JADE, 0x8FC4A8), -0.456f, 0.0170f, 0.0066f);
        sword.tassel(v(0, -0.470, 0), v(0.010, -0.525, 0.004), 0.175f, 40);
        return sword;
    }

    /** The great ultimate: a blade half of night and half of day, that a ring of clouds holds. */
    static WudangSword leader() {
        WudangSword sword = new WudangSword();
        float half = 0.045f;
        sword.blade(LOW, TIP + 0.06f, 0.0140f, straight(half, 0.76f, 0.86f));
        sword.yin(half);
        sword.collar(PEARL, half, 0.046f);
        Plate ring = Plate.mirrored(GUARD, 0.0290f, 0, 0.062f, 0.030f, 0.054f, 0.056f, 0.036f, 0.092f, 0.050f, 0.128f, 0.036f, 0.140f, 0.006f, 0.116f, -0.012f, 0.084f, -0.006f, 0.062f, -0.022f, 0.036f, -0.050f, 0, -0.060f);
        sword.plate(ring, BLUE, PEARL, 0.0048f);
        sword.raised(ring, PEARL, 0.0036f, volute(0.108f, GUARD + 0.018f, 0.0150f, 1.4f, -1.5f, 0.064f, GUARD + 0.004f, 0.084f, GUARD + 0.030f));
        sword.raised(ring, PEARL, 0.0028f, volute(0.076f, GUARD + 0.010f, 0.0080f, 1.0f, 1.2f, 0.096f, GUARD - 0.004f));
        sword.taiji(MIST, INK, PEARL, GUARD, 0.0300f, 0.0400f);
        sword.ferrule(GREY, PEARL, -0.092f, -0.064f, 0.0320f);
        sword.laces(dyed(PAINT, 0xDDE4EA), dyed(SILK, 0x26416B), -0.342f, -0.090f);
        sword.ferrule(GREY, PEARL, -0.368f, -0.340f, 0.0320f);
        sword.pommel(0.0520f, PEARL);
        sword.jewel(LIVING_JADE_GREEN, PEARL, 0, POMMEL, 0.0245f, 0.0130f, 0.0130f);
        sword.hangingRing(dyed(JADE, 0x8FC4A8), -0.462f, 0.0220f, 0.0078f);
        sword.tassel(v(0, -0.482, 0), v(0.010, -0.540, 0.004), 0.200f, 46);
        return sword;
    }

    /** One half of the blade is dark up to the middle, where it turns as water does. */
    private void yin(float half) {
        for (int face = -1; face <= 1; face += 2) {
            int front = face;
            surface(INK, grid(90, 6, (k, across) -> {
                float y = Mth.lerp(k, 0.030f, 1.13f);
                float narrow = Mth.lerp(k, 1, 0.76f) * (k > 0.86f ? 1 - (float) Math.pow((k - 0.86f) / 0.14f, 1.7) : 1);
                float middle = 0.010f * Mth.sin(k * 15.7f) * narrow;
                return laid(Mth.lerp(across, middle, 0.70f * half * narrow), y, 0.0002f, front);
            }), false);
        }
    }

    /** A guard that falls to the hand as a wave. */
    private Plate wave(float thick, float size, int band) {
        Plate guard = Plate.mirrored(GUARD, thick, 0, 0.030f * size, 0.034f * size, 0.025f * size, 0.070f * size, 0.017f * size, 0.100f * size, -0.004f * size, 0.107f * size, -0.030f * size, 0.088f * size, -0.034f * size, 0.052f * size, -0.024f * size, 0.024f * size, -0.034f * size, 0, -0.040f * size);
        plate(guard, band == PEARL ? BLUE : GREY, band, 0.0045f);
        return guard;
    }

    private void clouds(Plate guard, float size) {
        raised(guard, PEARL, 0.0036f, volute(0.080f * size, GUARD - 0.012f * size, 0.0135f * size, 1.4f, -1.4f, 0.024f * size, GUARD + 0.012f * size, 0.050f * size, GUARD + 0.010f * size));
        raised(guard, PEARL, 0.0028f, volute(0.046f * size, GUARD - 0.009f * size, 0.0075f * size, 1.0f, 1.1f, 0.066f * size, GUARD - 0.020f * size));
    }

    private void pommel(float wide, int band) {
        Plate pommel = Plate.mirrored(POMMEL, 0.0230f, 0, 0.036f, 0.60f * wide, 0.030f, 0.96f * wide, 0.010f, 0.92f * wide, -0.014f, 0.50f * wide, -0.032f, 0, -0.038f);
        plate(pommel, band == PEARL ? BLUE : GREY, band, 0.0043f);
    }
}
